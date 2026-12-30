# Anchor

Aplikasi Android Native (Kotlin, Jetpack Compose, Material 3, Room + DataStore, MVVM) untuk fokus, pemulihan kebiasaan, pengingat dzikir, *Competition Tracker*, dan *Memory Vault*. **100% lokal & offline di perangkat.**

## Fitur Utama
- **Timer Bebas PMO (Clean Streak)** live per detik (`hari` + `JJ:MM:DD`) + progress milestone & backdate waktu mulai.
- **SOS Hard Lock & Dzikir 99× Beranimasi**: alur otomatis *Astaghfirullah 33× → Subhanallah 33× → La ilaha illallah 33×* (dengan suara tasbih kayu & chime offline + anti-spam cooldown) sebelum masuk ke layar Lockout, lengkap dengan doa penenang, foto pengingat, *voice note waveform player*, *Mini-Quest 50 langkah*, dan *whitelist* aplikasi.
- **Mode Dzikir Mandiri 99×** kapan saja tanpa mengaktifkan Lockout.
- **Guardian Service (`AnchorAccessibilityService`):** blokir kata kunci URL/pencarian browser & Incognito, blokir pencarian/install aplikasi terlarang di Play Store & installer APK, layar jeda (*Friction*) yang bisa diatur on/off & durasinya, *Screen Time Budget*, *Night Guard*, dan proteksi anti-bypass 24 jam.
- **Focus & Habits:** Pomodoro ring timer, Mode Persiapan Lari, Anti-Mager 5 menit, Grounding 4-4-4, Ambient Sound offline, Top 3 Daily Focus, Backlog, Brain Dump, dan Habit Tracker + *Rest Day*.
- **Tracker Lomba:** 4 status (`Aktif`, `Wishlist`, `Menunggu`, `Selesai`), *DatePicker* deadline, preset berkas, hadiah/self-reward, dan **Copy Ringkasan CV / LinkedIn**.
- **Insights & Memory Vault:** XP/Level, grafik korelasi XP vs Urge, Heatmap waktu rawan, penghitung dzikir, Time Capsule, Weekly Checkpoint, *Memory Vault*, serta ringkasan mingguan siap kirim ke WhatsApp partner.
- **Backup & Restore Lokal (JSON)** + pengingat backup bulanan + **Onboarding 3 langkah** + **Widget Home Screen (Glance)**.

## Cara Download & Install (Gratis via GitHub Releases)
1. Buka halaman **Releases** di repository ini → unduh file **`app-release.apk`** versi terbaru.
2. Saat muncul peringatan **Google Play Protect** (normal untuk APK di luar Play Store yang memakai izin *AccessibilityService*):
   - Ketuk **Detail selengkapnya (*More details*)** → **Tetap instal (*Install anyway*)**.
   - Jika tidak muncul tombol *Tetap instal*, matikan sementara *Pindai aplikasi dengan Play Protect* di Play Store → install APK → nyalakan kembali.
3. **(Android 13+)** Untuk mengaktifkan *Accessibility Service*:
   - Buka **Setelan HP → Aplikasi → Anchor → ikon ⋮ (kanan atas) → Izinkan setelan terbatas**.
4. Buka **Anchor** → ikuti panduan 3 langkah untuk mengaktifkan *Accessibility*, *Device Admin*, *Abaikan Optimasi Baterai*, dan memilih *whitelist* SOS.

## Auto-Update (Opsional)
Gunakan aplikasi **Obtainium** di Android, lalu masukkan URL repository GitHub ini untuk mendapat notifikasi & update otomatis setiap ada rilis baru.

## Build dari Source
```bash
# Release APK (minified R8, ~4 MB)
./gradlew :app:assembleRelease

# Debug APK
./gradlew :app:assembleDebug
```
> Di Windows PowerShell gunakan `.\gradlew.bat :app:assembleRelease`.
