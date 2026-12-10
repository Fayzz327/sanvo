# Sanvo

Aplikasi & widget kosakata **10 bahasa** untuk **iPhone (iOS)** dan **Android**, lengkap dengan **visual ilustrasi per kata** (320 konsep A1–C1 × 10 bahasa).

---

## Install Mudah (1-Tap Download)

### 1. Android — 1-Tap & Gratis Selamanya
1. Download langsung: **[Sanvo.apk (Latest Release)](https://github.com/Fayzz327/sanvo/releases/download/latest/Sanvo.apk)**
2. Tap file `Sanvo.apk` → izinkan install → selesai (aktif selamanya).
3. Pasang widget **Sanvo** di Home Screen, dan aktifkan **"Muncul tiap buka layar"** di tab Menu agar kosakata + gambar muncul tiap buka HP.

---

### 2. iPhone — Pilih Jalur Sesuai Kebutuhan

#### Opsi A: Native App + SideStore (Tombol silent di widget, rotasi 1 menit, auto-refresh Wi-Fi tanpa PC lagi)
> **Catatan jujur Apple**: App native `.ipa` yang dipasang gratis memakai Apple ID standar perlu diperpanjang tiap 7 hari oleh aturan iOS (untuk rilis bebas 7 hari tanpa SideStore, Apple mewajibkan Apple Developer berbayar \$99/tahun). Dengan **SideStore + Apple Shortcuts**, perpanjangan berjalan **otomatis lewat Wi-Fi tanpa colok laptop lagi**.

1. Setup **SideStore** sekali di iPhone lewat panduan `https://sidestore.io` (atau download langsung `Sanvo.ipa` untuk Sideloadly: **[Sanvo.ipa](https://github.com/Fayzz327/sanvo/releases/download/latest/Sanvo.ipa)**).
2. Di SideStore → tab **Sources** → tap **+** → masukkan URL Source resmi Sanvo:
   ```
   https://github.com/Fayzz327/sanvo/releases/download/latest/altstore-source.json
   ```
3. Tap **Sanvo → GET** → pilih **Keep App Extensions** agar widget ikut terpasang.
4. **Biar jalan terus otomatis tanpa ingat 7 hari**: Buka app **Shortcuts** di iPhone → tab **Automation** → **+** → **Time of Day** (mis. `22:00` tiap hari) → **Run Immediately** → tambah aksi **Refresh All Apps (SideStore)**. Selama iPhone tersambung Wi-Fi (dengan StosVPN/WireGuard aktif), app akan terus hidup selamanya tanpa perlu colok PC lagi.

#### Opsi B: Scriptable 100% Gratis Selamanya (0-Day Expiry, Tanpa PC, Tanpa Kabel, 10 Bahasa + Visual)
Jika tidak mau ribet dengan SideStore atau masa 7 hari:
1. Install **Scriptable** gratis dari App Store.
2. Buat script baru → copy-paste isi file pendek **[SanvoInstaller.js](SanvoInstaller.js)** (~35 baris) → tekan **▶ Run**.
3. Otomatis terpasang **`Sanvo.js`** lengkap dengan **10 bahasa + gambar visual per kata** (offline cache).
4. Pasang widget **Scriptable** di Home Screen / Lock Screen dan pilih script **`Sanvo`**. Aktif selamanya.

---

## Fitur Utama
- **Visual Ilustrasi per Kata (320 konsep)**: Setiap kosakata punya kartu visual tematik + warna aksen (di widget Home Screen, Lock Screen SF Symbol, Flashcard, Kuis, dan notifikasi Android).
- **10 Bahasa — Bebas Pilih Arah (`Dari → Ke`) + Tukar (`⇄`)**: Inggris, Indonesia, Jepang (Kanji/Kana + Romaji), Mandarin (Hanzi + Pinyin), Rusia (Sirilik + Transliterasi), Arab (Harakat + Transliterasi), Jerman, Prancis, Italia, dan Jawa (Ngoko).
- **Widget Interaktif Silent**: Tap **✓ Hafal** dan **→ Next** langsung di widget tanpa membuka aplikasi (iOS 17 `AppIntents` & Android `AppWidgetProvider`).
- **SRS per bahasa (Box 0–5)**, **🔥 Daily Streak**, **Kuis 5 soal**, **Flashcard**, **Tambah Kata Sendiri**, **Audio TTS**, dan **4 Tema Widget** (`Terminal`, `Sticky Note`, `Gradient`, `Flashcard`).

---

## Struktur Proyek
- `ios-app/` — App iOS native (SwiftUI + WidgetKit + XcodeGen). Lihat [ios-app/README.md](ios-app/README.md).
- `android-app/` — App Android native (Kotlin + Jetpack Compose + Widget + Unlock Notifier).
- `Sanvo.js` & `SanvoInstaller.js` — Versi Scriptable iOS (gratis selamanya tanpa expiry).
- `altstore-source.json` — Manifest source SideStore / AltStore.
- `.github/workflows/` — Auto-build & publish `Sanvo.ipa`, `Sanvo.apk`, dan `altstore-source.json` ke GitHub Releases `latest`.
