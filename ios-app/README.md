# Sanvo — Native iOS App (10 Bahasa + Visual Widget)

App iOS native belajar kosakata multi-bahasa langsung dari Lock Screen & Home Screen:
- **Visual ilustrasi per kata** pada semua 320 konsep (kartu warna di Home Screen widget, SF Symbol di Lock Screen, Flashcard, Kuis, dan daftar kata).
- **10 Bahasa bebas pilih arah (`Dari → Ke`) + tombol Tukar (`⇄`)**: Inggris, Indonesia, Jepang (kanji/kana + romaji), Mandarin (Hanzi + Pinyin), Rusia (Sirilik + transliterasi), Arab (harakat + transliterasi), Jerman, Prancis, Italia, dan Jawa (ngoko).
- **Tombol silent langsung di widget**: Tap **✓ Hafal** dan **→ Next** di widget Home Screen maupun Lock Screen jalan di background tanpa membuka app (iOS 17 `AppIntents`).
- **Rotasi kata tepat tiap 1 menit**: WidgetKit Timeline 60 entri otomatis.
- **SRS per bahasa (Box 0–5)**, **🔥 Daily Streak**, **Kuis 5 soal**, **Flashcard**, **Audio Pengucapan (TTS)**, dan **4 Tema Widget** (`Terminal`, `Sticky Note`, `Gradient`, `Flashcard`).

---

## Cara Install Mudah ke iPhone

### Opsi 1 — SideStore (1-Tap Source + Auto-Refresh Wi-Fi tanpa PC lagi)
1. Install **SideStore** sekali di iPhone (`https://sidestore.io`).
2. Buka SideStore → tab **Sources** → **+** → masukkan:
   ```
   https://github.com/Fayzz327/sanvo/releases/download/latest/altstore-source.json
   ```
3. Tap **Sanvo → GET** → pilih **Keep App Extensions** agar widget terpasang.
4. Buat otomatisasi harian di app **Shortcuts** (*Time of Day 22:00 → Refresh All Apps (SideStore)*) supaya masa aktif 7 hari terus ter-refresh otomatis lewat Wi-Fi tanpa perlu laptop lagi.

### Opsi 2 — Sideloadly (Windows / Mac)
1. Download langsung **[Sanvo.ipa](https://github.com/Fayzz327/sanvo/releases/download/latest/Sanvo.ipa)**.
2. Buka **Sideloadly** (`https://sideloadly.io`) → seret `Sanvo.ipa` → isi Apple ID → klik **Start**.
3. Di iPhone: **Settings → General → VPN & Device Management → Trust** + aktifkan **Developer Mode**.

### Opsi 3 — Punya Mac + Xcode (atau Apple Developer Account \$99/thn untuk 1 tahun penuh)
1. Install XcodeGen: `brew install xcodegen`
2. Jalankan:
   ```bash
   cd ios-app
   xcodegen generate
   open Sanvo.xcodeproj
   ```
3. Pilih **Team** di tab **Signing & Capabilities** untuk target `Sanvo` dan `SanvoWidget` → tekan **▶ Run (Cmd+R)**.
   *(Dengan akun Apple Developer berbayar, sertifikat berlaku 1 tahun penuh / bisa masuk TestFlight internal tanpa refresh mingguan.)*

### Opsi 4 — Scriptable (100% Gratis Selamanya Tanpa Expiry & Tanpa PC)
Jika mau **0-day expiry selamanya tanpa laptop**, install **Scriptable** dari App Store, paste `SanvoInstaller.js` dari root repo ini, lalu tekan **▶ Run**.
