<p align="center">
  <img src="assets/icon.png" alt="Ikon Sanvo" width="72" />
</p>

<h1 align="center">Sanvo</h1>

<p align="center">
  Belajar bahasa Inggris sambil baca komik. Savi menampilkan arti di bawah dialog supaya kamu tetap bisa membaca teks aslinya.
  <br />
  Untuk latihan sehari-hari, ada widget dan 320 kartu kosakata dalam 10 bahasa.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/Lisensi-MIT-4ADE80.svg" alt="Lisensi MIT" /></a>
  <a href="https://github.com/Fayzz327/sanvo/actions/workflows/release.yml"><img src="https://github.com/Fayzz327/sanvo/actions/workflows/release.yml/badge.svg?branch=main" alt="Status rilis Android dan iOS" /></a>
  <a href="https://github.com/Fayzz327/sanvo/releases/latest"><img src="https://img.shields.io/github/v/release/Fayzz327/sanvo?sort=semver" alt="Versi terbaru" /></a>
</p>

## Unduh dan pasang Sanvo

### Android 8 atau lebih baru

1. **[Unduh Sanvo.apk](https://github.com/Fayzz327/sanvo/releases/latest/download/Sanvo.apk)** langsung di HP.
2. Buka berkas dari folder **Unduhan**, lalu ketuk **Instal**. Kalau Android meminta izin, berikan izin pemasangan untuk aplikasi yang kamu pakai membuka APK. Kamu bisa mematikannya lagi setelah selesai.
3. Buka **Sanvo Savi**. Untuk mencoba tanpa berbagi layar, buka **Belajar → Terjemahkan komik**, aktifkan **Otomatis saat digulir**, lalu ketuk **Coba komik bergulir**.

**Sudah punya Sanvo lama?** Biarkan dulu terpasang. Sanvo Savi memakai kunci tanda tangan baru dan bisa dipasang berdampingan. Riwayat belajar dan kata yang kamu tambahkan tetap ada di aplikasi lama. Sanvo Savi tidak menyalinnya otomatis.

### iPhone dan iPad

**[Unduh Sanvo.ipa](https://github.com/Fayzz327/sanvo/releases/latest/download/Sanvo.ipa)** · **[Cara pasang lewat SideStore atau Sideloadly](ios-app/README.md)**

Berkas IPA perlu ditandatangani sebelum dipasang. Kalau kamu sudah memakai SideStore, tambahkan alamat ini di **Sources**, lalu pilih **Sanvo → GET**. Pertahankan ekstensi aplikasi agar widget ikut terpasang.

```text
https://github.com/Fayzz327/sanvo/releases/latest/download/altstore-source.json
```

Kosakata dan widget tersedia mulai iOS 17. Pembaca komik memerlukan iOS 18 atau lebih baru. Kalau hanya ingin widget kosakata, kamu juga bisa [memakai Scriptable](ios-app/README.md#widget-lewat-scriptable).

## Baca komik bersama Savi

Misalnya, di balon dialog tertulis *“Look behind you!”*. Kamu masih bisa membaca kalimat itu sambil melihat *“Lihat ke belakangmu!”* di bawahnya. Kalau komiknya berbahasa Jepang, Korea, atau Mandarin, Savi juga menampilkan versi Inggrisnya.

### Di Android

1. Buka **Belajar → Terjemahkan komik**, lalu pilih bahasa komik.
2. Aktifkan **Otomatis saat digulir**. Ketuk **Siapkan bahasa** dan tunggu unduhan pertama selesai.
3. Izinkan Savi tampil di atas aplikasi lain. Ketuk **Mulai terjemahan otomatis**. Kalau Android memberi pilihan, bagikan hanya aplikasi komik agar isi layar lain tetap pribadi.
4. Buka halaman komik dan gulir seperti biasa. Geser Savi kalau menghalangi gambar. Ketuk untuk menjeda atau melanjutkan, tahan untuk mengakhiri sesi.

Savi mengikuti posisi dialog saat kamu menggulir. Kalau kamu menggulir cepat, terjemahan bisa hilang sebentar. Saat ruang di bawah dialog terlalu sempit, Savi melewatkan terjemahan itu agar tulisan asli tetap terbaca.

> **Kenapa terjemahan tidak muncul di WEBTOON?** Saat kami menguji *Bluechair* di WEBTOON 26.122.1, Android hanya mengirim gambar hitam karena halaman baca memakai [perlindungan tangkapan layar](https://developer.android.com/security/fraud-prevention/activities). Izin berbagi layar tidak membuka perlindungan ini. Savi hanya bisa membaca halaman yang mengizinkan tangkapan layar.

### Di iPhone dan iPad

Buka **Belajar → Terjemahkan komik → Pilih gambar komik**. Pilih hingga empat gambar. Sanvo menyisipkan ruang di bawah dialog untuk terjemahan. Ketuk ikon suara untuk mendengar pelafalan bahasa Inggris. Pembaca ini bekerja di dalam Sanvo dan tidak tampil di atas aplikasi lain.

Kedua versi memproses gambar di perangkat. Android menggunakan ML Kit, sedangkan iOS memakai Vision dan Translation. Sanvo tidak menyimpan rekaman layar. Periksa lagi terjemahan kalau hurufnya bertumpuk, ditulis vertikal, atau berupa efek suara.

## Latihan kosakata

Pilih bahasa asal dan bahasa yang ingin kamu pelajari. Ketuk **⇄** untuk membalik arahnya. Tersedia 320 konsep bergambar dari tingkat A1 sampai C1 dalam bahasa Inggris, Indonesia, Jepang, Mandarin, Rusia, Arab, Jerman, Prancis, Italia, dan Jawa.

- Pasang widget di layar utama. Ketuk **Hafal** untuk menandai kata yang sudah kamu ingat atau **Next** untuk melihat kata berikutnya.
- Dengarkan pelafalan, tambahkan kata sendiri, atau kerjakan kuis lima soal. Sanvo menjadwalkan pengulangan kata untuk tiap bahasa.
- Di Android, aktifkan **Menu → Muncul tiap buka layar** kalau kamu ingin melihat kosakata setiap membuka kunci HP.

## Menjalankan dan menguji kode

Panduan [menjalankan proyek secara lokal](CONTRIBUTING.md) mencakup Android dan iOS. Kode Android ada di [android-app](android-app/), kode iPhone dan widget di [ios-app](ios-app/), dan versi Scriptable di [Sanvo.js](Sanvo.js).

- **Android** · Pengujian otomatis membuka contoh di emulator. Contoh bawaan memakai terjemahan yang sudah disiapkan. Untuk menguji pembacaan teks secara langsung, gunakan [Moon Walk](android-app/ci/comic/). Enam dialognya hanya berisi teks Inggris. Gulir perlahan lalu cepat dan periksa apakah arti tetap dekat dengan dialognya.
- **iOS** · Pengujian memeriksa posisi dialog, membuat aplikasi dan widget, lalu membuka contoh di simulator. Untuk mencoba terjemahan gambar sendiri, gunakan iPhone atau iPad.
- **Rilis** · Saat [VERSION](VERSION) berubah di `main`, [GitHub Actions](.github/workflows/release.yml) membuat APK, IPA, dan katalog SideStore dari commit yang sama. [Halaman rilis](https://github.com/Fayzz327/sanvo/releases/latest) menyertakan `SHA256SUMS.txt` untuk memeriksa unduhan.

## Kontribusi

Menemukan arti yang janggal? [Buka issue](https://github.com/Fayzz327/sanvo/issues/new/choose) dan tuliskan kalimat asli, hasil terjemahan, serta arti yang menurutmu lebih pas. Kalau ingin mengubah kode atau kosakata, baca [panduan kontribusi](CONTRIBUTING.md) dan [aturan komunitas](CODE_OF_CONDUCT.md).

## Lisensi

Kode Sanvo berlisensi [MIT](LICENSE). Kamu boleh memakai, mengubah, dan membagikannya kembali dengan menyertakan pemberitahuan hak cipta dan teks lisensinya. Pustaka pihak ketiga mengikuti lisensi masing-masing.
