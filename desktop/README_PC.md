# Anchor PC (Windows)

Versi Desktop Windows dari **Anchor** dengan tampilan terang modern (selaras desain Google Stitch Anchor), **100% lokal/offline**, dan **kompatibel Export/Import JSON** dengan **Anchor Android**.

## Fitur Utama
- **Auto-Close Tab Browser Real-Time (`Ctrl + W`):** memantau judul tab aktif **Chrome, Edge, Brave, Firefox, Opera/GX, Vivaldi, Arc, Zen, & DuckDuckGo**. Jika terdeteksi kata kunci 18+, *MiChat*, atau mode *Incognito / InPrivate*, tab langsung **ditutup otomatis**, dicatat ke **Trigger Journal**, dan **Anchor PC** langsung muncul di paling depan untuk **Dzikir 99× → SOS Lockout**!
- **Blokir Level Sistem (`hosts` Windows):** 1 klik di **Settings** untuk memblokir domain 18+ di seluruh browser Windows sekaligus.
- **Alur Dzikir 99× Beranimasi + Suara Tasbih Offline:** *Astaghfirullah 33× → Subhanallah 33× → La ilaha illallah 33×* (Web Audio API click + chime + anti-spam cooldown).
- **Timer Bebas PMO Live + Energy Battery + Focus Pomodoro + Ambient Sound Offline + Tracker Lomba + Insights Heatmap + Memory Vault.**
- **Sinkronisasi HP ↔ PC:** Export JSON dari Anchor HP → Import JSON di **Anchor PC Settings** (dan sebaliknya).

## Cara Menjalankan
1. Double-click **`Start_Anchor_PC.bat`** (di folder `D:\Coding\Self Management\desktop\`).
   - *(Opsional)* Klik kanan → **Run as administrator** jika ingin mengaktifkan **Blokir `hosts` Windows**.
2. Biarkan jendela konsol kecil terbuka di background agar pemantau tab browser tetap aktif.
3. Data otomatis tersimpan di `%APPDATA%\AnchorPC\anchor_pc_data.json`.

## Opsional: Build ke `.exe` Windows
```powershell
pip install pyinstaller
pyinstaller --onefile --name AnchorPC --add-data "ui;ui" anchor_pc.py
```
