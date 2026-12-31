import ctypes
import ctypes.wintypes
import json
import os
import re
import socket
import subprocess
import sys
import threading
import time
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlparse

APP_DIR = Path(__file__).resolve().parent
UI_FILE = APP_DIR / "ui" / "index.html"
DATA_DIR = Path(os.environ.get("APPDATA", str(Path.home()))) / "AnchorPC"
DATA_FILE = DATA_DIR / "anchor_pc_data.json"
HOSTS_PATH = Path(r"C:\Windows\System32\drivers\etc\hosts")
HOSTS_START = "# >>> ANCHOR_PC_BLOCK_START >>>"
HOSTS_END = "# <<< ANCHOR_PC_BLOCK_END <<<"

BROWSER_EXES = {
    "chrome.exe", "msedge.exe", "brave.exe", "firefox.exe",
    "opera.exe", "operagx.exe", "vivaldi.exe", "arc.exe",
    "zen.exe", "duckduckgo.exe", "waterfox.exe", "librewolf.exe",
}

DEFAULT_BLOCKED_KEYWORDS = [
    "pornhub", "xvideos", "xnxx", "xhamster", "redtube", "onlyfans",
    "chaturbate", "brazzers", "nhentai", "rule34", "hentai",
    "bokep", "porn", "xxx", "jav", "missav", "spankbang", "eporner",
    "xnxx.com", "pornhub.com", "xvideos.com", "simontok",
]

DEFAULT_PLAYSTORE_KEYWORDS = [
    "michat", "tantan", "badoo", "omegle", "ometv", "azar",
    "bigo", "bigo live", "litmatch", "chamet", "mango live",
    "sugarbook", "tinder", "bumble", "grindr",
]

DEFAULT_HOSTS_DOMAINS = [
    "pornhub.com", "www.pornhub.com", "rt.pornhub.com",
    "xvideos.com", "www.xvideos.com", "xnxx.com", "www.xnxx.com",
    "xhamster.com", "www.xhamster.com", "redtube.com", "www.redtube.com",
    "onlyfans.com", "www.onlyfans.com", "chaturbate.com", "www.chaturbate.com",
    "brazzers.com", "www.brazzers.com", "nhentai.net", "rule34.xxx",
    "spankbang.com", "www.spankbang.com", "eporner.com", "www.eporner.com",
    "missav.com", "www.missav.com", "omegle.com", "www.omegle.com",
]

DEFAULT_SELF_NOTES = [
    "Tarik napas pelan. Dorongan ini cuma lewat sebentar, tapi rasa bangga bertahan lama.",
    "Ingat alasan kenapa kamu mulai hari ini. Orang-orang yang kamu sayang bangga padamu.",
    "Jangan tukar kemajuan berminggu-minggu demi 5 menit yang bikin menyesal.",
    "Kamu lebih kuat dari kebiasaan lamamu. Berdiri sebentar, minum air putih.",
    "Bosan bukan berarti harus menyerah. Bosan adalah tanda otakmu sedang sembuh.",
]


def now_ms() -> int:
    return int(time.time() * 1000)


def today_key() -> str:
    return time.strftime("%Y-%m-%d")


def default_data() -> dict:
    return {
        "version": 1,
        "exportedAt": now_ms(),
        "settings": {
            "userName": "Kawan",
            "streakStartMillis": now_ms(),
            "lockoutUntilMillis": 0,
            "lockoutMode": "NONE",
            "lockoutDurationMinutes": 10,
            "selfNotes": list(DEFAULT_SELF_NOTES),
            "estimatedHoursSavedPerDay": 1.5,
            "estimatedMoneySavedPerDay": 0,
            "blockedKeywords": list(DEFAULT_BLOCKED_KEYWORDS),
            "blockedPlayStoreKeywords": list(DEFAULT_PLAYSTORE_KEYWORDS),
            "blockIncognito": True,
            "pcWatcherEnabled": True,
            "autoCloseTabEnabled": True,
            "dzikirCooldownEnabled": True,
            "dzikirSoundEnabled": True,
            "accountabilityName": "",
            "accountabilityPhone": "",
            "focusDurationMinutes": 25,
            "focusBreakMinutes": 5,
            "maxHabitRestDaysPerWeek": 2,
        },
        "triggerJournal": [],
        "timeCapsules": [],
        "memoryVault": [],
        "dailyFocus": [],
        "backlog": [],
        "habits": [],
        "brainDump": [],
        "competitions": [],
        "xpLogs": [],
        "energyCheckIns": [],
        "weeklyCheckpoints": [],
        "dzikirLogs": [],
        "pcRuntime": {
            "lastBlockReason": "",
            "lastBlockAt": 0,
            "pendingSosDzikir": False,
        },
    }


data_lock = threading.Lock()
state_data = default_data()


def load_data() -> None:
    global state_data
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    if DATA_FILE.exists():
        try:
            loaded = json.loads(DATA_FILE.read_text(encoding="utf-8"))
            base = default_data()
            for k, v in base.items():
                if k not in loaded:
                    loaded[k] = v
            for k, v in base["settings"].items():
                if k not in loaded["settings"]:
                    loaded["settings"][k] = v
            loaded["pcRuntime"] = base["pcRuntime"]
            state_data = loaded
            return
        except Exception:
            pass
    save_data()


def save_data() -> None:
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    tmp = DATA_FILE.with_suffix(".tmp")
    tmp.write_text(json.dumps(state_data, ensure_ascii=False, indent=2), encoding="utf-8")
    os.replace(tmp, DATA_FILE)


# ---------------- Win32 Helpers ----------------
user32 = ctypes.windll.user32
kernel32 = ctypes.windll.kernel32
PROCESS_QUERY_LIMITED_INFORMATION = 0x1000
VK_CONTROL = 0x11
VK_W = 0x57
KEYEVENTF_KEYUP = 0x0002
HWND_TOPMOST = -1
HWND_NOTOPMOST = -2
SW_RESTORE = 9
SW_MAXIMIZE = 3
SWP_NOMOVE = 0x0002
SWP_NOSIZE = 0x0001
SWP_SHOWWINDOW = 0x0040


def get_foreground_window_info():
    hwnd = user32.GetForegroundWindow()
    if not hwnd:
        return 0, "", ""
    length = user32.GetWindowTextLengthW(hwnd)
    buf = ctypes.create_unicode_buffer(length + 1)
    user32.GetWindowTextW(hwnd, buf, length + 1)
    title = buf.value or ""

    pid = ctypes.wintypes.DWORD()
    user32.GetWindowThreadProcessId(hwnd, ctypes.byref(pid))
    exe_name = ""
    if pid.value:
        hproc = kernel32.OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, False, pid.value)
        if hproc:
            try:
                size = ctypes.wintypes.DWORD(512)
                path_buf = ctypes.create_unicode_buffer(512)
                if kernel32.QueryFullProcessImageNameW(hproc, 0, path_buf, ctypes.byref(size)):
                    exe_name = os.path.basename(path_buf.value).lower()
            finally:
                kernel32.CloseHandle(hproc)
    return hwnd, title, exe_name


def send_ctrl_w() -> None:
    user32.keybd_event(VK_CONTROL, 0, 0, 0)
    time.sleep(0.03)
    user32.keybd_event(VK_W, 0, 0, 0)
    time.sleep(0.03)
    user32.keybd_event(VK_W, 0, KEYEVENTF_KEYUP, 0)
    time.sleep(0.02)
    user32.keybd_event(VK_CONTROL, 0, KEYEVENTF_KEYUP, 0)


def find_anchor_window():
    found = []
    WNDENUMPROC = ctypes.WINFUNCTYPE(ctypes.c_bool, ctypes.wintypes.HWND, ctypes.wintypes.LPARAM)

    def cb(hwnd, _lparam):
        if user32.IsWindowVisible(hwnd):
            ln = user32.GetWindowTextLengthW(hwnd)
            if ln > 0:
                buf = ctypes.create_unicode_buffer(ln + 1)
                user32.GetWindowTextW(hwnd, buf, ln + 1)
                t = buf.value
                if "Anchor PC" in t and "Visual Studio" not in t and "Cursor" not in t:
                    found.append(hwnd)
        return True

    user32.EnumWindows(WNDENUMPROC(cb), 0)
    return found[0] if found else None


def bring_anchor_to_front(topmost: bool = False, maximize: bool = False) -> bool:
    hwnd = find_anchor_window()
    if not hwnd:
        return False
    if maximize:
        user32.ShowWindow(hwnd, SW_MAXIMIZE)
    else:
        user32.ShowWindow(hwnd, SW_RESTORE)
    flag = HWND_TOPMOST if topmost else HWND_NOTOPMOST
    user32.SetWindowPos(hwnd, flag, 0, 0, 0, 0, SWP_NOMOVE | SWP_NOSIZE | SWP_SHOWWINDOW)
    user32.SetForegroundWindow(hwnd)
    return True


def is_admin() -> bool:
    try:
        return bool(ctypes.windll.shell32.IsUserAnAdmin())
    except Exception:
        return False


def is_hosts_block_active() -> bool:
    try:
        return HOSTS_START in HOSTS_PATH.read_text(encoding="utf-8", errors="ignore")
    except Exception:
        return False


def apply_hosts_block(extra_keywords=None):
    if not is_admin():
        return False, "Jalankan Start_Anchor_PC.bat dengan klik kanan → Run as administrator untuk mengaktifkan blokir hosts."
    try:
        raw = HOSTS_PATH.read_text(encoding="utf-8", errors="ignore")
        cleaned = re.sub(
            re.escape(HOSTS_START) + r".*?" + re.escape(HOSTS_END) + r"\s*",
            "",
            raw,
            flags=re.DOTALL,
        )
        domains = list(DEFAULT_HOSTS_DOMAINS)
        for kw in (extra_keywords or []):
            kw = kw.strip().lower()
            if "." in kw and " " not in kw and len(kw) >= 4:
                if kw not in domains:
                    domains.append(kw)
                if not kw.startswith("www.") and f"www.{kw}" not in domains:
                    domains.append(f"www.{kw}")
        lines = [HOSTS_START] + [f"0.0.0.0 {d}" for d in sorted(set(domains))] + [HOSTS_END, ""]
        updated = cleaned.rstrip() + "\n\n" + "\n".join(lines)
        HOSTS_PATH.write_text(updated, encoding="utf-8")
        subprocess.run(["ipconfig", "/flushdns"], capture_output=True, creationflags=0x08000000)
        return True, f"Blokir hosts aktif ({len(set(domains))} domain) & DNS cache dibersihkan."
    except Exception as exc:
        return False, f"Gagal mengubah hosts: {exc}"


def remove_hosts_block():
    if not is_admin():
        return False, "Butuh Run as administrator untuk menghapus blokir hosts."
    try:
        raw = HOSTS_PATH.read_text(encoding="utf-8", errors="ignore")
        cleaned = re.sub(
            re.escape(HOSTS_START) + r".*?" + re.escape(HOSTS_END) + r"\s*",
            "",
            raw,
            flags=re.DOTALL,
        )
        HOSTS_PATH.write_text(cleaned.rstrip() + "\n", encoding="utf-8")
        subprocess.run(["ipconfig", "/flushdns"], capture_output=True, creationflags=0x08000000)
        return True, "Blokir hosts dihapus."
    except Exception as exc:
        return False, f"Gagal menghapus hosts: {exc}"


def match_keyword(text_lower: str, keywords: list[str]):
    for raw in keywords:
        kw = str(raw).strip().lower()
        if len(kw) < 2:
            continue
        if "." in kw or len(kw) >= 5:
            if kw in text_lower:
                return kw
        else:
            if re.search(rf"(?<![a-z0-9]){re.escape(kw)}(?![a-z0-9])", text_lower):
                return kw
    return None


def browser_watcher_loop(stop_event: threading.Event):
    last_trigger = 0.0
    while not stop_event.is_set():
        time.sleep(0.45)
        try:
            with data_lock:
                settings = dict(state_data["settings"])
                locked = settings.get("lockoutUntilMillis", 0) > now_ms()
                watcher_on = settings.get("pcWatcherEnabled", True)
                auto_close = settings.get("autoCloseTabEnabled", True)
                block_incog = settings.get("blockIncognito", True)
                all_kw = list(dict.fromkeys(
                    (settings.get("blockedKeywords") or []) + (settings.get("blockedPlayStoreKeywords") or [])
                ))

            if not watcher_on and not locked:
                continue

            hwnd, title, exe = get_foreground_window_info()
            if not title or "Anchor PC" in title:
                continue

            # Keep Anchor PC topmost if SOS Lockout is active!
            if locked:
                bring_anchor_to_front(topmost=True, maximize=True)
                continue

            if exe not in BROWSER_EXES:
                continue

            lower_title = title.lower()
            now_sec = time.time()
            if now_sec - last_trigger < 3.0:
                continue

            matched = None
            reason = ""
            if block_incog:
                for p in ("inprivate", "incognito", "samaran", "private browsing", "new private window"):
                    if p in lower_title:
                        matched = "Incognito"
                        reason = f"Mode samaran ({p}) terdeteksi di {exe}"
                        break

            if not matched:
                hit = match_keyword(lower_title, all_kw)
                if hit:
                    matched = hit
                    reason = f"Kata kunci \"{hit}\" terdeteksi di tab {exe}"

            if matched:
                last_trigger = now_sec
                if auto_close:
                    send_ctrl_w()
                mins = int(settings.get("lockoutDurationMinutes", 10))
                until = now_ms() + mins * 60_000
                with data_lock:
                    state_data["settings"]["lockoutUntilMillis"] = until
                    state_data["settings"]["lockoutMode"] = "SOS"
                    state_data["triggerJournal"].insert(0, {
                        "id": now_ms(),
                        "trigger": f"Auto-Block PC ({matched})",
                        "note": reason,
                        "isRelapse": False,
                        "timestamp": now_ms(),
                    })
                    state_data["pcRuntime"] = {
                        "lastBlockReason": reason,
                        "lastBlockAt": now_ms(),
                        "pendingSosDzikir": True,
                    }
                    save_data()
                time.sleep(0.15)
                bring_anchor_to_front(topmost=True, maximize=True)
        except Exception:
            pass


class AnchorHandler(BaseHTTPRequestHandler):
    def log_message(self, format, *args):
        return

    def _send_json(self, obj, status=200):
        raw = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def _read_json(self):
        ln = int(self.headers.get("Content-Length", "0"))
        if ln <= 0:
            return {}
        return json.loads(self.rfile.read(ln).decode("utf-8"))

    def do_GET(self):
        path = urlparse(self.path).path
        if path == "/" or path == "/index.html":
            raw = UI_FILE.read_bytes()
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(raw)))
            self.end_headers()
            self.wfile.write(raw)
        elif path == "/api/state":
            with data_lock:
                payload = json.loads(json.dumps(state_data))
            payload["meta"] = {
                "isAdmin": is_admin(),
                "hostsActive": is_hosts_block_active(),
                "dataFile": str(DATA_FILE),
            }
            self._send_json(payload)
        elif path == "/api/export":
            with data_lock:
                export_obj = {k: v for k, v in state_data.items() if k != "pcRuntime"}
                export_obj["exportedAt"] = now_ms()
            self._send_json(export_obj)
        else:
            self.send_error(404)

    def do_POST(self):
        global state_data
        path = urlparse(self.path).path
        body = self._read_json()

        if path == "/api/save":
            with data_lock:
                for key in (
                    "settings", "triggerJournal", "timeCapsules", "memoryVault",
                    "dailyFocus", "backlog", "habits", "brainDump",
                    "competitions", "xpLogs", "energyCheckIns",
                    "weeklyCheckpoints", "dzikirLogs",
                ):
                    if key in body:
                        state_data[key] = body[key]
                save_data()
            self._send_json({"ok": True})
        elif path == "/api/ack_block":
            with data_lock:
                state_data["pcRuntime"]["pendingSosDzikir"] = False
                save_data()
            self._send_json({"ok": True})
        elif path == "/api/sos":
            mins = int(body.get("minutes", state_data["settings"].get("lockoutDurationMinutes", 10)))
            until = now_ms() + mins * 60_000
            with data_lock:
                state_data["settings"]["lockoutUntilMillis"] = until
                state_data["settings"]["lockoutMode"] = "SOS"
                state_data["xpLogs"].insert(0, {
                    "id": now_ms(),
                    "source": "Berani Mengaktifkan SOS",
                    "amount": 25,
                    "dateKey": today_key(),
                    "createdAt": now_ms(),
                })
                save_data()
            bring_anchor_to_front(topmost=True, maximize=True)
            self._send_json({"ok": True, "lockoutUntilMillis": until})
        elif path == "/api/unlock":
            with data_lock:
                state_data["settings"]["lockoutUntilMillis"] = 0
                state_data["settings"]["lockoutMode"] = "NONE"
                state_data["pcRuntime"]["pendingSosDzikir"] = False
                save_data()
            bring_anchor_to_front(topmost=False, maximize=False)
            self._send_json({"ok": True})
        elif path == "/api/hosts/apply":
            with data_lock:
                kws = list(state_data["settings"].get("blockedKeywords") or [])
            ok, msg = apply_hosts_block(kws)
            self._send_json({"ok": ok, "message": msg, "hostsActive": is_hosts_block_active()})
        elif path == "/api/hosts/remove":
            ok, msg = remove_hosts_block()
            self._send_json({"ok": ok, "message": msg, "hostsActive": is_hosts_block_active()})
        elif path == "/api/import":
            with data_lock:
                base = default_data()
                for key in (
                    "settings", "triggerJournal", "timeCapsules", "memoryVault",
                    "dailyFocus", "backlog", "habits", "brainDump",
                    "competitions", "xpLogs", "energyCheckIns",
                    "weeklyCheckpoints", "dzikirLogs",
                ):
                    if key in body:
                        if key == "settings":
                            merged = dict(base["settings"])
                            merged.update(body["settings"])
                            merged["lockoutUntilMillis"] = 0
                            merged["lockoutMode"] = "NONE"
                            state_data["settings"] = merged
                        else:
                            state_data[key] = body[key]
                save_data()
            self._send_json({"ok": True, "message": "Import JSON berhasil! Data sinkron dengan Anchor HP."})
        else:
            self.send_error(404)


def pick_free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return s.getsockname()[1]


def launch_app_window(url: str) -> None:
    candidates = [
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe",
    ]
    for exe in candidates:
        if os.path.exists(exe):
            try:
                subprocess.Popen([exe, f"--app={url}", "--window-size=440,860"])
                return
            except Exception:
                pass
    webbrowser.open(url)


def main():
    load_data()
    port = pick_free_port()
    server = ThreadingHTTPServer(("127.0.0.1", port), AnchorHandler)
    stop_event = threading.Event()

    watcher = threading.Thread(target=browser_watcher_loop, args=(stop_event,), daemon=True)
    watcher.start()

    url = f"http://127.0.0.1:{port}/"
    print(f"Anchor PC berjalan di {url}")
    print(f"Data lokal tersimpan di: {DATA_FILE}")
    print("Biarkan jendela konsol ini terbuka agar auto-close tab browser tetap aktif.")

    threading.Timer(0.4, launch_app_window, args=(url,)).start()
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        stop_event.set()
        server.server_close()


if __name__ == "__main__":
    main()
