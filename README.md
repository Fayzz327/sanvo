# Sanvo

Aplikasi & widget kosakata **10 bahasa** untuk **iOS** dan **Android** (plus versi ringan **Scriptable**).

## Fitur Utama
- **10 Bahasa — Bebas Pilih Arah (`Dari → Ke`) + Tukar (`⇄`)**:
  Inggris, Indonesia, Jepang (Kanji/Kana + Romaji), Mandarin (Hanzi + Pinyin), Rusia (Sirilik + Transliterasi), Arab (Harakat + Transliterasi), Jerman, Prancis, Italia, dan Jawa (Ngoko).
- **320 konsep kosakata A1–C1** (3.200 kata + 3.200 contoh kalimat lintas 10 bahasa) + **Tambah Kata Sendiri**.
- **Widget Interaktif Silent**: Tap **✓ Hafal** dan **→ Next** langsung di widget tanpa membuka aplikasi.
  - **iOS**: SwiftUI + WidgetKit + iOS 17 `AppIntents`, rotasi tiap 1 menit, Home Screen & Lock Screen.
  - **Android**: Kotlin + Jetpack Compose + Home Screen Widget + **Notifikasi otomatis tiap buka kunci layar**.
- **SRS per bahasa (Box 0–5)**, **🔥 Daily Streak**, **Kuis 5 soal**, **Flashcard**, **Audio Pengucapan (TTS)**, dan **4 Tema Widget** (`Terminal`, `Sticky Note`, `Gradient`, `Flashcard`).

---

## Struktur Proyek
- `ios-app/` — App iOS native (SwiftUI + WidgetKit + XcodeGen). Lihat [ios-app/README.md](ios-app/README.md).
- `android-app/` — App Android native (Kotlin + Jetpack Compose + Widget + Unlock Notifier).
- `Sanvo.js` — Versi single-file untuk app **Scriptable** di iPhone (EN–ID).
- `.github/workflows/build-ipa.yml` — Auto-build `Sanvo.ipa` untuk iOS.
- `.github/workflows/build-apk.yml` — Auto-build `Sanvo.apk` untuk Android.

---

## Cara Download Build (Tanpa Mac / Tanpa Android Studio)
1. Buka tab **Actions** di repository ini.
2. Pilih workflow:
   - **Build Sanvo IPA** → download artifact `Sanvo-iOS-IPA` (`Sanvo.ipa`) → install di iPhone pakai **SideStore** atau **AltStore** (*Keep App Extensions*).
   - **Build Sanvo APK** → download artifact `Sanvo-Android-APK` (`Sanvo.apk`) → tap langsung untuk install di Android.
