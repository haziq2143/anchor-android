# Anchor

Aplikasi Android untuk fokus, pemulihan kebiasaan, pengingat dzikir, *Competition Tracker*, dan *Memory Vault*. **100% offline & lokal di HP** — tanpa akun, tanpa iklan, dan tidak mengirim data apa pun ke server.

---

## Panduan Step-by-Step untuk Pemula

Ikuti urutan ini pelan-pelan (cuma sekitar 2–3 menit):

### Langkah 1 — Download Aplikasi
1. Buka halaman **[Releases](https://github.com/haziq2143/anchor-android/releases)**.
2. Di rilis paling atas (**Latest**), buka bagian **Assets**.
3. Ketuk file **`app-release.apk`** (`~4 MB`) sampai selesai ter-download.

### Langkah 2 — Install File APK
1. Buka file **`app-release.apk`** dari notifikasi download atau aplikasi **File Manager**.
2. Jika HP bertanya *"Izinkan sumber tidak dikenal?"* / *"Allow from this source?"*, ketuk **Setelan** → nyalakan **Izinkan** → tekan **Kembali** → ketuk **Instal**.
3. Jika muncul popup **Google Play Protect**:
   - Ketuk **Detail selengkapnya (*More details*)** → pilih **Tetap instal (*Install anyway*)**.
   - *Kenapa muncul?* Karena file ini di-download dari GitHub (bukan Play Store) dan memakai fitur *Accessibility* untuk mengunci layar saat SOS. **Aman, bukan virus.**
   - *Kalau tombol Tetap instal tidak muncul:* Buka **Play Store** → ketuk **foto profil** (kanan atas) → **Play Protect** → ikon ⚙️ → matikan sementara **Pindai aplikasi dengan Play Protect** → install Anchor → **nyalakan lagi** Play Protect setelah selesai.

### Langkah 3 — Buka Anchor (Layar Sambutan 1/3)
1. Buka aplikasi **Anchor** dari layar HP.
2. Masukkan **nama panggilan** kamu (misal: `Raka`), lalu ketuk **Lanjut**.

### Langkah 4 — Aktifkan Proteksi Inti (Layar Sambutan 2/3)
Di layar ini ada 4 baris izin. Ketuk satu per satu sampai berubah menjadi **centang hijau (`Aktif`)**:

1. **Accessibility Service** *(Wajib)*
   - Ketuk baris ini → cari **Anchor Guard Service** → nyalakan **On**.
   - **Kalau muncul popup `Restricted setting` (Android 13/14/15+):**
     1. Ketuk **OK** di popup itu dulu.
     2. Buka **Setelan HP → Aplikasi → Manajemen Aplikasi → Anchor** (*Info Aplikasi*).
     3. Ketuk ikon **⋮ (titik tiga)** di pojok kanan atas.
     4. Pilih **Allow restricted settings (*Izinkan setelan terbatas*)**, lalu konfirmasi PIN / sidik jari HP.
     5. Kembali ke **Accessibility → Downloaded apps → Anchor Guard Service** → nyalakan **On**.
2. **Device Admin** *(Cegah uninstall impulsif)*
   - Ketuk baris ini → pilih **Aktifkan (*Activate*)**.
3. **Abaikan Optimasi Baterai** *(Agar layanan tidak dimatikan sistem)*
   - Ketuk baris ini → cari **Anchor** → pastikan berada di **Not optimized / Tidak dibatasi**.
   - *Catatan HP Infinix / Tecno / Itel:* Jika di halaman Battery Optimization Anchor sudah tertulis **`Battery optimization not available`** di tab **`Not optimized`**, itu **sudah aman** — walau ikon di Anchor masih kuning (`! Atur`), kamu bisa langsung ketuk **Lanjut**.
   - *Catatan Xiaomi / POCO / Redmi:* Buka **Info Aplikasi Anchor → Battery saver → No restrictions**.
   - *Catatan Samsung:* Buka **Info Aplikasi Anchor → Baterai → Tidak dibatasi (Unrestricted)**.
4. **Notifikasi Pengingat**
   - Ketuk baris ini → pilih **Izinkan (*Allow*)**.

Setelah selesai, ketuk **Lanjut**.

### Langkah 5 — Pilih Whitelist SOS (Layar Sambutan 3/3)
1. Ketuk **Atur Whitelist**.
2. Centang **hanya aplikasi penting** yang boleh dibuka saat Hard Lock SOS aktif (misal: **Telepon**, **WhatsApp**, **Maps**).
3. Ketuk **Simpan**, lalu ketuk **Mulai Bersama Anchor**.

### Langkah 6 — Mulai Pakai Sehari-hari
- **Tab Home:** Lihat **Timer Bebas PMO** live per detik, geser **Baterai Energi Harian**, simpan **1 Hal Baik** di Memory Vault, atau tekan **SOS Hard Lock** saat dorongan kuat datang (akan masuk **Dzikir 99×** dulu baru **Lockout**).
- **Tab Focus:** Mulai timer Pomodoro (`25/5`, `50/10`, `5m Anti-Mager`, `15m Lari`), pilih suara latar offline, isi **Top 3 Focus**, **Backlog**, & **Habits**.
- **Tab Lomba:** Catat lomba (`Aktif`, `Wishlist`, `Menunggu`, `Selesai`), deadline, hadiah/self-reward, checklist berkas, & salin ringkasan CV/LinkedIn.
- **Tab Insights:** Cek XP/Level, milestone, grafik XP vs Urge, peta waktu rawan, total dzikir, & kirim ringkasan mingguan ke partner WhatsApp.
- **Tab Settings:** Atur durasi SOS, kata kunci blokir URL/Play Store, matikan/atur **Layar Jeda (Friction)** IG/X/TikTok, foto & *voice note* pengingat, PIN/sidik jari, dan **Export/Import JSON** untuk backup data.

---

## Fitur Utama
- **Timer Bebas PMO (Clean Streak)** live per detik (`hari` + `JJ:MM:DD`), progress milestone, & *backdate* waktu mulai.
- **SOS Hard Lock & Dzikir 99× Beranimasi:** *Astaghfirullah 33× → Subhanallah 33× → La ilaha illallah 33×* (suara tasbih kayu & chime offline + anti-spam cooldown) → layar Lockout lengkap dengan doa penenang, foto, *voice note waveform player*, *Mini-Quest 50 langkah*, dan *whitelist*.
- **Mode Dzikir Mandiri 99×** kapan saja tanpa mengaktifkan Lockout.
- **Guardian Service:** blokir URL/pencarian browser & Incognito, blokir pencarian/install aplikasi terlarang di Play Store (aman dari *history search* pasif), OEM app stores & sideload APK, *Friction* yang bisa diatur on/off & durasinya, *Screen Time Budget*, *Night Guard*, dan anti-bypass 24 jam.
- **Backup & Restore Lokal (JSON)** + pengingat backup bulanan + **Widget Home Screen (Glance)**.

## Opsi Lanjutan (Opsional)
- **Install via ADB (tanpa `Restricted setting`):**
  ```powershell
  adb install -r app-release.apk
  ```
- **Auto-update via Obtainium:** Tambahkan URL `https://github.com/haziq2143/anchor-android` di aplikasi **Obtainium**.
- **Build dari Source:**
  ```bash
  ./gradlew :app:assembleRelease   # Release (~4 MB)
  ./gradlew :app:assembleDebug     # Debug
  ```
  *(Di Windows PowerShell gunakan `.\gradlew.bat`)*

## Privasi & Keamanan
Semua data (jurnal, *Memory Vault*, foto, *voice note*, lomba, dan pengaturan) tersimpan **100% lokal di perangkat** menggunakan Room Database & DataStore. Rutin gunakan **Settings → Export JSON** untuk backup data.
