# Sanvo di iPhone dan iPad

[Unduh Sanvo.ipa](https://github.com/Fayzz327/sanvo/releases/latest/download/Sanvo.ipa) untuk aplikasi dan widget. Berkas ini belum ditandatangani, jadi mengetuknya di aplikasi File saja belum cukup untuk memasang Sanvo.

Di iOS 17 atau lebih baru, kamu bisa belajar kosakata 10 bahasa, mendengarkan pelafalan, dan mengulang kata lewat widget. Untuk membaca komik, gunakan iOS 18 atau lebih baru. Buka **Belajar → Terjemahkan komik → Pilih gambar komik**, lalu pilih hingga empat gambar. Savi menampilkan arti di bawah dialog di dalam Sanvo.

## Pasang lewat SideStore

1. Ikuti [panduan pemasangan SideStore](https://sidestore.io/) jika aplikasinya belum ada di iPhone.
2. Buka **Sources**, ketuk **+**, lalu tempel alamat ini.

   ```text
   https://github.com/Fayzz327/sanvo/releases/latest/download/altstore-source.json
   ```

3. Pilih **Sanvo → GET**. Kalau muncul pilihan **Keep App Extensions**, pilih itu agar widget ikut terpasang.
4. Periksa sisa masa aktifnya di SideStore. Dengan akun Apple gratis, biasanya kamu perlu memperbarui tanda tangan setiap tujuh hari. Jalankan **Refresh All Apps** sebelum waktunya habis.

## Pasang lewat Sideloadly di Windows atau Mac

1. Hubungkan iPhone ke komputer dan buka [Sideloadly](https://sideloadly.io/).
2. Pilih perangkatmu, lalu seret [Sanvo.ipa](https://github.com/Fayzz327/sanvo/releases/latest/download/Sanvo.ipa) ke jendela Sideloadly. Ikuti petunjuk penandatanganan dan klik **Start**.
3. Jika iOS memintanya, periksa profil penandatanganan di **Pengaturan → Umum → VPN & Manajemen Perangkat** dan aktifkan **Mode Pengembang** di **Privasi & Keamanan**.

## Jalankan dari kode sumber di Mac

Pasang Xcode dan XcodeGen. Dari folder utama repositori, jalankan perintah berikut.

```bash
brew install xcodegen
cd ios-app
xcodegen generate
open Sanvo.xcodeproj
```

Di **Signing & Capabilities**, pilih **Team** untuk target `Sanvo` dan `SanvoWidget`. Pastikan keduanya memakai App Group yang sama untuk berbagi data kosakata. Pilih perangkat lalu tekan **⌘R**.

## Widget lewat Scriptable

Kalau kamu hanya ingin melihat kosakata di layar utama, pasang **Scriptable** dari App Store. Buat skrip baru, salin isi [SanvoInstaller.js](../SanvoInstaller.js), lalu ketuk **Run**. Pemasang akan mengunduh [Sanvo.js](../Sanvo.js). Tambahkan widget Scriptable dan pilih skrip **Sanvo**. Pembaca komik Savi tersedia di aplikasi Sanvo.
