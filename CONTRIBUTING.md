# Berkontribusi di Sanvo (Contributing Guide)

Terima kasih sudah tertarik membantu mengembangkan **Sanvo**! Kontribusi terbuka untuk perbaikan terjemahan, penambahan kosakata, bahasa baru, maupun perbaikan UI/widget di iOS, Android, dan Scriptable.

## Jenis Kontribusi yang Paling Dibutuhkan
- **Koreksi terjemahan & cara baca**: terutama untuk bahasa Jepang, Mandarin, Rusia, Arab, dan Jawa (Ngoko).
- **Penambahan kosakata baru**: kata sehari-hari, teknologi, akademik, bisnis, travel, atau emosi (A1–C1).
- **Penambahan bahasa baru**: menambah kode bahasa baru ke `vocab.json`, `AppLanguage` (iOS & Android), dan `LANGS` (`Sanvo.js`).
- **Perbaikan bug & tampilan widget**: kompatibilitas ukuran layar Lock Screen / Home Screen iOS dan Android.

---

## Aturan Data Kosakata (`vocab.json`)
Dataset utama berada di dua lokasi yang **wajib identik**:
- `ios-app/Shared/vocab.json`
- `android-app/app/src/main/assets/vocab.json`

Setiap item di `vocab.json` memakai format JSON berikut:
```json
{
  "id": "breakfast",
  "topic": "daily",
  "level": "A1",
  "pos": "noun",
  "t": {
    "en": { "w": "breakfast", "r": "brekfest", "x": "I eat eggs for breakfast.", "xr": "" },
    "id": { "w": "sarapan", "r": "", "x": "Aku makan telur untuk sarapan.", "xr": "" },
    "ja": { "w": "朝ごはん", "r": "あさごはん · asagohan", "x": "朝ごはんに卵を食べます。", "xr": "asagohan ni tamago o tabemasu." }
  },
  "v": { "e": "🍳", "sf": "fork.knife", "c": "F59E0B", "bg": "2A1A06" }
}
```

Pastikan:
1. Semua 10 bahasa (`en`, `id`, `ja`, `zh`, `ru`, `ar`, `de`, `fr`, `it`, `jv`) terisi lengkap (`w` dan `x` tidak boleh kosong).
2. Bahasa non-Latin (`ja`, `zh`, `ru`, `ar`) wajib menyertakan `r` (bacaan kata) dan `xr` (bacaan kalimat).
3. Field `v.sf` menggunakan nama **SF Symbol standar iOS 16/17** yang valid, dan `v.c` / `v.bg` berupa 6 digit hex huruf besar tanpa `#`.
4. Copy hasil edit agar `ios-app/Shared/vocab.json` dan `android-app/app/src/main/assets/vocab.json` sama persis (byte-for-byte).

---

## Menjalankan Proyek Secara Lokal

### 1. iOS (`ios-app/`, butuh Mac + Xcode 16+)
```bash
brew install xcodegen
cd ios-app
xcodegen generate
open Sanvo.xcodeproj
```
Pilih **Team** pada target `Sanvo` dan `SanvoWidget`, lalu jalankan di simulator atau iPhone.

### 2. Android (`android-app/`, butuh JDK 17 + Android SDK)
Buka folder `android-app/` di **Android Studio**, atau build dari terminal:
```bash
cd android-app
gradle assembleRelease
```
Untuk menguji perubahan tanpa mengganggu Sanvo yang sudah terpasang, jalankan `gradle testReleaseUnitTest assembleRelease -PsanvoPreview` dari folder `android-app`. APK ini muncul sebagai **Sanvo Live** dan memakai kunci debug lokal. Kamu tidak memerlukan kunci rilis untuk berkontribusi.

### Rilis dari kode sumber

GitHub Actions membaca nomor versi dari [VERSION](VERSION). Saat membuat rilis, perbarui juga versi bawaan Xcode di [ios-app/project.yml](ios-app/project.yml) dan [catatan rilis](.github/release-notes.md). Setelah perubahan versi masuk ke `main`, [alur rilis](.github/workflows/release.yml) membuat APK dan IPA dari commit yang sama.

Untuk mendistribusikan fork sendiri, gunakan ID aplikasi dan kunci milikmu. Langkah penandatanganan Android memakai dua secret di GitHub Actions, yaitu `SANVO_RELEASE_KEYSTORE` (PKCS12 dalam Base64 dengan alias `sanvo`) dan `SANVO_RELEASE_PASSWORD`. Sesuaikan sidik jari sertifikat di [build-apk.yml](.github/workflows/build-apk.yml) dan alamat unduhan di katalog iOS. Simpan kunci dan sandinya di luar repositori.

### 3. Scriptable (`Sanvo.js`)
Pastikan `Sanvo.js` tetap **100% ASCII murni** (gunakan `\uXXXX` untuk simbol/emoji) agar tidak rusak saat di-copy-paste di iPhone.

---

## Alur Pull Request
1. **Fork** repository ini dan buat branch baru:
   ```bash
   git checkout -b feat/nama-fitur
   # atau
   git checkout -b fix/nama-perbaikan
   ```
2. Lakukan perubahan dan pastikan validasi JSON/kode lolos.
3. Commit dengan pesan yang jelas (mis. `fix(vocab): improve Javanese translation for neighbor`).
4. Buka **Pull Request** ke branch `main` dan sertakan screenshot jika mengubah tampilan widget/UI.
