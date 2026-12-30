# Anchor

Aplikasi Android Native (Kotlin, Jetpack Compose, Material 3, Room + DataStore, MVVM) untuk fokus, pemulihan kebiasaan, pengingat dzikir, *Competition Tracker*, dan *Memory Vault*. **100% lokal & offline di perangkat — tidak mengirim data apa pun ke server.**

## Fitur Utama
- **Timer Bebas PMO (Clean Streak)** live per detik (`hari` + `JJ:MM:DD`), progress milestone, & tombol *backdate* waktu mulai.
- **SOS Hard Lock & Dzikir 99× Beranimasi:** alur otomatis *Astaghfirullah 33× → Subhanallah 33× → La ilaha illallah 33×* (suara tasbih kayu & chime offline + anti-spam cooldown) sebelum masuk ke layar Lockout, lengkap dengan doa penenang, foto pengingat, *voice note waveform player*, *Mini-Quest 50 langkah*, dan *whitelist* aplikasi.
- **Mode Dzikir Mandiri 99×** kapan saja tanpa mengaktifkan Lockout.
- **Guardian Service (`AnchorAccessibilityService`):** blokir kata kunci URL/pencarian browser & Incognito, blokir pencarian/install aplikasi terlarang di Play Store (aman dari *history search* pasif), OEM app stores & sideload APK, layar jeda (*Friction*) yang bisa di-ON/OFF & diatur durasinya, *Screen Time Budget*, *Night Guard*, dan proteksi anti-bypass 24 jam.
- **Focus & Habits:** Pomodoro ring timer, Mode Persiapan Lari, Anti-Mager 5 menit, Grounding 4-4-4, Ambient Sound offline, Top 3 Daily Focus, Backlog, Brain Dump, dan Habit Tracker + *Rest Day*.
- **Tracker Lomba:** 4 status (`Aktif`, `Wishlist`, `Menunggu`, `Selesai`), *DatePicker* deadline, preset berkas, hadiah/self-reward, dan **Copy Ringkasan CV / LinkedIn**.
- **Insights & Memory Vault:** XP/Level, grafik korelasi XP vs Urge, Heatmap waktu rawan, penghitung dzikir, Time Capsule, Weekly Checkpoint, *Memory Vault*, serta ringkasan mingguan siap kirim ke WhatsApp partner.
- **Backup & Restore Lokal (JSON)** + pengingat backup bulanan + **Onboarding 3 langkah** + **Widget Home Screen (Glance)**.

---

## Cara Download & Install (Panduan Lengkap)

### 1. Unduh APK Terbaru
Buka halaman **[Releases](https://github.com/haziq2143/anchor-android/releases)** di repository ini, lalu unduh file **`app-release.apk`** (`~4 MB`).

### 2. Izinkan Instalasi & Lewati Peringatan Play Protect
> **Kenapa muncul peringatan?** Karena APK ini di-install langsung dari GitHub (*sideload*, di luar Play Store) dan memakai izin **`AccessibilityService`** untuk fitur *Lockout* & *auto-block*. Ini normal untuk semua aplikasi kontrol diri/otomasi di luar Play Store (seperti *Tasker*, *MacroDroid*, dll.) — **bukan virus**.

- Saat muncul popup **Google Play Protect**:
  1. Ketuk **Detail selengkapnya (*More details*)**.
  2. Pilih **Tetap instal (*Install anyway*)**.
- *(Jika tombol Tetap instal tidak muncul):* Buka **Play Store → foto profil kanan atas → Play Protect → ⚙️ Setelan** → matikan sementara *"Pindai aplikasi dengan Play Protect"* → install **`app-release.apk`** → **nyalakan kembali** Play Protect setelah selesai.

### 3. Buka `Restricted setting` untuk Mengaktifkan Accessibility (Android 13/14/15+)
Jika saat mencoba menyalakan **Anchor Guard Service** muncul pesan **`Restricted setting — For your security, this setting is currently unavailable`**:

1. Ketuk **OK** di popup tersebut *(wajib diketuk sekali agar menu pembuka muncul)*.
2. Buka **Settings HP → Apps / Aplikasi → App management → Anchor** *(Info Aplikasi)*.
3. Ketuk ikon **⋮ (titik tiga)** di pojok kanan atas.
4. Pilih **Allow restricted settings (*Izinkan setelan terbatas*)**, lalu konfirmasi dengan sidik jari / PIN HP.
5. Kembali ke **Accessibility → Downloaded apps → Anchor Guard Service**, lalu aktifkan **On**.

> **Catatan khusus merk HP:**
> - **OPPO / Realme / OnePlus (ColorOS/OxygenOS):** Pastikan sudah mengetuk `Anchor Guard Service` lalu tekan **OK** sebelum membuka menu `⋮` di *App info*.
> - **Xiaomi / POCO / Redmi (HyperOS/MIUI):** Setelah mengaktifkan Accessibility, buka *App info Anchor → Battery saver → No restrictions*.
> - **Samsung (OneUI):** Buka *App info Anchor → Battery → Unrestricted* agar layanan penjaga tidak dimatikan sistem.

### 4. Pengaturan Awal di Dalam Anchor
1. Ikuti **Onboarding 3 langkah** (isi nama panggilan, aktifkan izin inti, pilih *whitelist* SOS seperti Telepon, Maps, WhatsApp).
2. Di tab **Settings**, pastikan izin berikut aktif:
   - **Accessibility Service** *(wajib untuk Lockout & auto-block)*
   - **Device Admin** *(mencegah uninstall impulsif)*
   - **Abaikan Optimasi Baterai** *(agar layanan tidak dimatikan di background)*
   - **Overlay** *(untuk Safe Mode redup)* & **Usage Stats** *(untuk Screen Time Budget)*

### Opsi Install Tanpa `Restricted setting` (via ADB / Laptop)
Jika punya kabel USB & `adb` di laptop, APK yang di-install via ADB tidak terkunci *Restricted setting*:
```powershell
adb install -r app-release.apk
```

### Auto-Update (Opsional)
Install aplikasi **Obtainium** di Android, lalu tambahkan URL repository ini:
```text
https://github.com/haziq2143/anchor-android
```
Setiap ada rilis baru, kamu akan mendapat notifikasi update langsung dari GitHub Releases.

---

## Privasi & Keamanan Data
- Semua data (jurnal, *Memory Vault*, foto, *voice note*, lomba, dan pengaturan) disimpan **100% lokal di perangkat** menggunakan Room Database, DataStore, dan internal storage aplikasi.
- Tidak ada akun, tidak ada iklan, dan tidak ada analitik/pelacakan server.
- Gunakan **Settings → Export JSON** secara berkala untuk mencadangkan data sebelum ganti HP atau *clean install*.

## Build dari Source
```bash
# Release APK (minified R8, ~4 MB)
./gradlew :app:assembleRelease

# Debug APK
./gradlew :app:assembleDebug
```
> Di Windows PowerShell gunakan `.\gradlew.bat :app:assembleRelease`.
