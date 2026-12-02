# Sanvo — Native iOS App (10 Bahasa, SwiftUI + WidgetKit + iOS 17 AppIntents)

App iOS native belajar kosakata multi-bahasa langsung dari Lock Screen & Home Screen:
- **10 Bahasa bebas pilih arah (`Dari → Ke`) + tombol Tukar (`⇄`)**: Inggris, Indonesia, Jepang (kanji/kana + romaji), Mandarin (Hanzi + Pinyin), Rusia (Sirilik + transliterasi), Arab (harakat + transliterasi), Jerman, Prancis, Italia, dan Jawa (ngoko).
- **Tombol silent langsung di widget**: Tap **✓ Hafal** dan **→ Next** di widget Home Screen maupun Lock Screen jalan di background tanpa membuka app (iOS 17 `AppIntents`).
- **Rotasi kata tepat tiap 1 menit**: WidgetKit Timeline 60 entri otomatis.
- **320 konsep kosakata A1–C1** (3.200 entri kata + 3.200 contoh kalimat lintas 10 bahasa) + **Tambah Kata Sendiri**.
- **SRS per bahasa (Box 0–5)**, **🔥 Daily Streak**, **Kuis 5 soal**, **Flashcard**, dan **Audio Pengucapan (TTS)** sesuai bahasa target.
- **4 Tema Widget**: `Terminal`, `Sticky Note`, `Gradient`, `Flashcard`.

---

## Cara Install ke iPhone

### Opsi A — Punya Mac + Xcode (Paling Cepat)
1. Install XcodeGen (sekali saja):
   ```bash
   brew install xcodegen
   ```
2. Generate dan buka proyek Xcode:
   ```bash
   cd ios-app
   xcodegen generate
   open Sanvo.xcodeproj
   ```
3. Di Xcode:
   - Klik proyek **Sanvo** → tab **Signing & Capabilities**.
   - Pilih **Team** (Apple ID kamu) untuk target **Sanvo** dan **SanvoWidget**.
   - Jika memakai Apple ID gratis dan Bundle ID sudah terpakai, ubah prefix `com.sanvo` menjadi unik (misal `com.namakamu.sanvo` dan `com.namakamu.sanvo.widget`), serta samakan **App Group** keduanya.
4. Colok iPhone → pilih iPhone sebagai target → tekan **▶ Run (Cmd+R)**.
5. Di iPhone: **Settings → General → VPN & Device Management → Trust** akun Apple ID kamu.

### Opsi B — Tanpa Mac (Windows / Linux via GitHub Actions + SideStore)
1. Buat repository GitHub baru (bisa Private), lalu push folder proyek ini (`ios-app/` dan `.github/workflows/build-ipa.yml`).
2. Buka tab **Actions** di GitHub → klik workflow **Build Sanvo IPA** → klik **Run workflow**.
3. Tunggu ~3–5 menit → download artifact **`Sanvo-iOS-IPA`** (berisi `Sanvo.ipa`).
4. Install **SideStore** (direkomendasikan karena auto-refresh 7 hari lewat Wi-Fi langsung di iPhone) atau **AltStore** di iPhone.
5. Buka `Sanvo.ipa` lewat SideStore/AltStore → saat ditanya App Extensions, pilih **Keep App Extensions** agar widget terpasang.
6. `SharedContainer` otomatis mendeteksi App Group yang di-rewrite oleh SideStore/AltStore sehingga data app & widget langsung sinkron.

---

## Pasang Widget & Ganti Bahasa
- **Ganti Bahasa**: Tap pil bahasa di pojok kiri atas (mis. `EN → ID`) atau buka tab **Menu → Pasangan Bahasa** untuk memilih bebas dari 10 bahasa atau tekan **⇄ Tukar Arah**.
- **Home Screen**: Tahan layar → **+** → cari **Sanvo** → pilih ukuran **Medium** atau **Large**.
- **Lock Screen**: Tahan Lock Screen → **Customize** → tap area widget bawah jam → pilih **Sanvo (Rectangular / Inline)**.
