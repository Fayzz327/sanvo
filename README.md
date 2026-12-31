<p align="center">
  <img src="assets/icon.png" alt="Sanvo Icon" width="72" />
</p>

<h1 align="center">Sanvo</h1>

<p align="center">
  Aplikasi &amp; widget kosakata <strong>10 bahasa</strong> untuk <strong>iPhone (iOS)</strong> dan <strong>Android</strong>, lengkap dengan <strong>visual ilustrasi per kata</strong> (320 konsep A1–C1 × 10 bahasa).
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-4ADE80.svg" alt="License: MIT" /></a>
  <a href="https://github.com/Fayzz327/sanvo/actions/workflows/build-ipa.yml"><img src="https://github.com/Fayzz327/sanvo/actions/workflows/build-ipa.yml/badge.svg" alt="Build Sanvo IPA" /></a>
  <a href="https://github.com/Fayzz327/sanvo/actions/workflows/build-apk.yml"><img src="https://github.com/Fayzz327/sanvo/actions/workflows/build-apk.yml/badge.svg" alt="Build Sanvo APK" /></a>
  <a href="https://github.com/Fayzz327/sanvo/releases/tag/latest"><img src="https://img.shields.io/github/v/release/Fayzz327/sanvo?include_prereleases" alt="Latest Release" /></a>
</p>

---

## Baca komik bersama Savi

Di tab **Belajar**, pilih **Terjemahkan komik**. Pilih bahasa Inggris, Korea, Jepang atau Mandarin. Teks asli tetap terlihat. Untuk komik non-Inggris, Savi juga menampilkan bahasa Inggris sebelum arti Indonesia. Terjemahan mesin bisa keliru, terutama pada tulisan vertikal, efek suara dan dialog yang berdempetan.

| Perangkat | Cara memakai |
| --- | --- |
| Android | Aktifkan **Otomatis saat digulir**, siapkan bahasa, izinkan tampilan di atas aplikasi lain lalu mulai sesi. Pilih aplikasi komik di dialog berbagi layar jika tersedia. Ketuk Savi untuk menjeda, tahan untuk berhenti. |
| iPhone atau iPad dengan iOS/iPadOS 18+ | Pilih hingga empat gambar komik yang boleh dibaca. Savi membaca gambar di dalam Sanvo dan menyisipkan ruang untuk arti di bawah dialog. Ketuk ikon suara untuk mendengarkan bahasa Inggris. Fitur kosakata tetap mendukung iOS 17. |

**Batasan Android** — Savi mengukur perubahan layar saat digulir. Saat gerakan terlalu cepat, teks tidak terbaca, atau ruang di bawah dialog terlalu sempit, terjemahan bisa menghilang. Jangan bagikan layar berisi informasi pribadi.

Pada pengujian WEBTOON 26.122.1, halaman baca *Bluechair* episode 1 mengaktifkan [FLAG_SECURE](https://developer.android.com/security/fraud-prevention/activities). Android memberikan gambar hitam, sehingga terjemahan otomatis tidak muncul meski izin berbagi sudah diberikan. Savi memperingatkan bila gambar tetap hitam. Gunakan materi yang mengizinkan berbagi layar.

**Privasi** — Pengenalan teks dan terjemahan menggunakan ML Kit di Android dan Vision serta Translation di iOS. Unduhan model pertama memerlukan internet. Sanvo tidak menyimpan rekaman layar. Di iPhone, pembaca ini bekerja di dalam Sanvo dan tidak menggambar di atas aplikasi WEBTOON.

### Menguji perubahan sebelum rilis

Di [pull request](https://github.com/Fayzz327/sanvo/pull/1), buka **Checks** lalu lihat artefak dari run Android atau iOS. APK pratinjau memakai ID aplikasi terpisah. IPA belum ditandatangani dan perlu penandatanganan untuk dipasang di perangkat. Artefak tersedia selama tujuh hari. Tautan rilis di bawah mengikuti versi yang sudah diterbitkan.

- **Android PR** menjalankan pengujian unit dan membuka halaman contoh di emulator.
- [Moon Walk](android-app/ci/comic/) adalah aplikasi uji terpisah untuk memeriksa OCR dan terjemahan langsung. Enam balon dialog digambar dengan Canvas. Aplikasi ini hanya memuat teks Inggris tanpa kunci jawaban dan tanpa izin jaringan.
- **iOS PR** memeriksa susunan gambar, membangun aplikasi dan widget, lalu membuka contoh di simulator.
- Dialog contoh memakai arti yang sudah disiapkan. Untuk menguji otomatisasi Android, pilih halaman baru di aplikasi pembaca, tunggu tanpa mengetuk Savi, lalu gulir perlahan dan cepat. Periksa posisi setiap arti terhadap teks aslinya sebelum, selama, dan sesudah gerakan. Di iOS, uji terjemahan pada perangkat fisik dengan gambar sendiri.

## Memasang versi rilis

### 1. Android
1. Download langsung: **[Sanvo.apk (Latest Release)](https://github.com/Fayzz327/sanvo/releases/download/latest/Sanvo.apk)**
2. Buka berkas `Sanvo.apk` dan ikuti petunjuk pemasangan Android.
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
2. Buat script baru → copy-paste isi file pendek **[SanvoInstaller.js](SanvoInstaller.js)** (~56 baris) → tekan **▶ Run**.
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

---

## Kontribusi (Contributing)
Kontribusi terbuka untuk perbaikan terjemahan (terutama Jawa, Arab, Jepang, Mandarin, Rusia), penambahan kosakata/bahasa baru, dan pengembangan fitur!
- Baca panduan lengkap di **[CONTRIBUTING.md](CONTRIBUTING.md)**.
- Ikuti aturan komunitas di **[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)**.
- Laporkan bug atau usulkan kosakata lewat **[GitHub Issues](https://github.com/Fayzz327/sanvo/issues/new/choose)**.

## Lisensi (License)
Proyek ini berlisensi **[MIT License](LICENSE)** — bebas digunakan, dimodifikasi, dan didistribusikan kembali.
