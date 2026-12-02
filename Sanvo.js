// Variables used by Scriptable.
// These must be at the very top of the file. Do not edit.
// icon-color: deep-purple; icon-glyph: terminal;

/**
 * Sanvo v2 for iOS (Scriptable)
 * - 320+ curated English-Indonesian words (A1 -> C1) across 6 topics + Custom Words
 * - Spaced Repetition (SRS Leitner Box 0-5) + Daily Streak tracking
 * - In-app Quiz Mode ("Which is the meaning?"), Flashcard Mode, Search & Setup
 * - Lock Screen (Rectangular, Inline, Circular) & Home Screen (Small, Medium, Large)
 * - 4 Themes: terminal (default), sticky, gradient, flashcard (override via Widget Parameter)
 * - Apple Shortcuts support: Parameter "shortcut" (full text) or "speak" (English word only)
 */

const STATE_FILE = "sanvo_state_v2.json";
const LEGACY_STATE_FILE = "sanvo_state_v1.json";

const TOPICS = {
  daily: "Daily Life",
  tech: "Technology",
  academic: "Academic",
  business: "Business",
  travel: "Travel",
  emotions: "Emotions",
  custom: "Custom Words",
};

const LEVEL_GROUPS = {
  starter: { label: "Just starting (A1-C1)", levels: ["A1", "A2", "B1", "B2", "C1"] },
  intermediate: { label: "Intermediate (B1-C1)", levels: ["B1", "B2", "C1"] },
  advanced: { label: "I know it well (B2-C1)", levels: ["B2", "C1"] },
};

const LEVEL_RANK = { A1: 1, A2: 2, B1: 3, B2: 4, C1: 5 };
// Days until next review per Leitner SRS box (0 -> today, 1 -> 1d, 2 -> 3d, 3 -> 7d, 4 -> 14d, 5 -> 30d)
const SRS_INTERVAL_DAYS = [0, 1, 3, 7, 14, 30];

const DEFAULT_STATE = {
  topics: ["daily", "tech", "academic"],
  levelGroup: "starter",
  dailyGoal: 15,
  intervalMin: 1,
  theme: "terminal",
  srs: {}, // { [word]: { box: 0..5, nextDue: "YYYY-MM-DD", lastSeen: "YYYY-MM-DD" } }
  customVocab: [], // [ [word, phonetic, pos, meaning, example, "custom", level] ]
  todayDate: "",
  todayWords: [],
  todayDone: [], // words reviewed/passed today
  manualOffset: 0,
  streak: 0,
  lastActiveDate: "",
  quizCorrectTotal: 0,
  quizTotal: 0,
};

// Format: [word, phonetic, pos, meaning_id, example_en, topic, level]
const RAW_VOCAB = [
  // ==================== DAILY LIFE (75 words: A1 -> C1) ====================
  ["breakfast", "brekfest", "kata benda", "sarapan", "I eat eggs for breakfast.", "daily", "A1", "Aku makan telur untuk sarapan."],
  ["habit", "hebit", "kata benda", "kebiasaan", "Reading daily is a good habit.", "daily", "A1", "Membaca tiap hari adalah kebiasaan baik."],
  ["neighbor", "neiber", "kata benda", "tetangga", "My neighbor is very friendly.", "daily", "A1", "Tetanggaku sangat ramah."],
  ["grocery", "groseri", "kata benda", "belanjaan harian", "I need to buy groceries today.", "daily", "A1", "Aku perlu membeli belanjaan hari ini."],
  ["borrow", "borow", "kata kerja", "meminjam", "Can I borrow your charger?", "daily", "A1", "Boleh aku pinjam charger-mu?"],
  ["kitchen", "kicen", "kata benda", "dapur", "The coffee smells great in the kitchen.", "daily", "A1", "Aroma kopi tercium harum di dapur."],
  ["blanket", "blengket", "kata benda", "selimut", "Grab a warm blanket tonight.", "daily", "A1", "Ambil selimut hangat malam ini."],
  ["umbrella", "ambrela", "kata benda", "payung", "Bring an umbrella, it looks cloudy.", "daily", "A1", "Bawa payung, langit terlihat mendung."],
  ["mirror", "mirer", "kata benda", "cermin", "She checked her hair in the mirror.", "daily", "A1", "Dia merapikan rambutnya di depan cermin."],
  ["pocket", "poket", "kata benda", "saku / kantong", "My keys are in my front pocket.", "daily", "A1", "Kunciku ada di saku depan."],
  ["wallet", "wolet", "kata benda", "dompet", "Check if your wallet is in the bag.", "daily", "A1", "Cek apakah dompetmu ada di dalam tas."],
  ["hungry", "hanggri", "kata sifat", "lapar", "I always get hungry at noon.", "daily", "A1", "Aku selalu merasa lapar saat siang."],
  ["thirsty", "tersti", "kata sifat", "haus", "Drink water when you feel thirsty.", "daily", "A1", "Minumlah air saat kamu merasa haus."],
  ["quiet", "kwaiet", "kata sifat", "tenang / sepi", "The street is quiet on Sunday morning.", "daily", "A1", "Jalanan terasa sepi di Minggu pagi."],
  ["early", "erli", "kata keterangan", "lebih awal / pagi", "I woke up early to jog.", "daily", "A1", "Aku bangun pagi-pagi untuk jogging."],
  ["chores", "cors", "kata benda", "pekerjaan rumah", "I finish my chores on Sunday.", "daily", "A2", "Aku menyelesaikan pekerjaan rumah di hari Minggu."],
  ["receipt", "risit", "kata benda", "struk belanja", "Keep the receipt just in case.", "daily", "A2", "Simpan struknya untuk berjaga-jaga."],
  ["afford", "eford", "kata kerja", "mampu membeli", "I cannot afford a new car yet.", "daily", "A2", "Aku belum mampu membeli mobil baru."],
  ["crowded", "kraudid", "kata sifat", "ramai / sesak", "The train is crowded at 8 AM.", "daily", "A2", "Kereta sangat ramai pada jam 8 pagi."],
  ["tidy", "taidi", "kata sifat", "rapi", "She keeps her desk very tidy.", "daily", "A2", "Dia selalu menjaga mejanya tetap rapi."],
  ["laundry", "londri", "kata benda", "cucian baju", "I have to fold the laundry tonight.", "daily", "A2", "Aku harus melipat cucian malam ini."],
  ["apologize", "epolejaiz", "kata kerja", "meminta maaf", "He called to apologize for being late.", "daily", "A2", "Dia menelepon untuk meminta maaf karena terlambat."],
  ["bargain", "bargen", "kata benda", "barang murah / tawar-menawar", "This jacket was a real bargain.", "daily", "A2", "Jaket ini benar-benar murah meriah."],
  ["recipe", "resepi", "kata benda", "resep masakan", "Try this simple pancake recipe.", "daily", "A2", "Coba resep panekuk sederhana ini."],
  ["delivery", "diliveri", "kata benda", "pengiriman / antar", "Our food delivery arrives in ten minutes.", "daily", "A2", "Pesanan makanan kita tiba dalam sepuluh menit."],
  ["repair", "riper", "kata kerja", "memperbaiki", "I need to repair my broken lamp.", "daily", "A2", "Aku perlu memperbaiki lampuku yang rusak."],
  ["garbage", "garbij", "kata benda", "sampah", "Take the garbage out before bed.", "daily", "A2", "Buang sampah keluar sebelum tidur."],
  ["curtain", "kerten", "kata benda", "gorden / tirai", "Open the curtain to let sunlight in.", "daily", "A2", "Buka gordennya agar sinar matahari masuk."],
  ["pillows", "pilows", "kata benda", "bantal", "Fluff the pillows on the sofa.", "daily", "A2", "Tepuk-tepuk bantal di sofa agar mengembang."],
  ["schedule", "skejul", "kata benda", "jadwal harian", "Check your schedule before saying yes.", "daily", "A2", "Cek jadwalmu sebelum mengiyakan."],
  ["errand", "erend", "kata benda", "urusan / keperluan", "I have a few errands to run.", "daily", "B1", "Ada beberapa urusan yang harus aku selesaikan."],
  ["routine", "rutin", "kata benda", "rutinitas", "Morning walks are part of my routine.", "daily", "B1", "Jalan pagi adalah bagian dari rutinitasku."],
  ["convenient", "kenvinient", "kata sifat", "praktis / nyaman", "Online payment is very convenient.", "daily", "B1", "Pembayaran online sangat praktis."],
  ["essential", "isensyel", "kata sifat", "penting / pokok", "Water is essential for life.", "daily", "B1", "Air sangat penting bagi kehidupan."],
  ["postpone", "pouspoun", "kata kerja", "menunda", "We had to postpone the dinner.", "daily", "B1", "Kami harus menunda makan malam itu."],
  ["beverage", "beverij", "kata benda", "minuman", "Would you like a hot beverage?", "daily", "B1", "Mau minuman hangat?"],
  ["reliable", "rilayebel", "kata sifat", "dapat diandalkan", "This old bike is still reliable.", "daily", "B1", "Sepeda tua ini masih bisa diandalkan."],
  ["oversleep", "overslip", "kata kerja", "kesiangan", "Set two alarms so you do not oversleep.", "daily", "B1", "Pasang dua alarm agar kamu tidak kesiangan."],
  ["ingredient", "inggridient", "kata benda", "bahan masakan", "Fresh basil is the key ingredient.", "daily", "B1", "Kemangi segar adalah bahan utamanya."],
  ["household", "haushold", "kata benda", "rumah tangga", "We split all household bills equally.", "daily", "B1", "Kami membagi semua tagihan rumah tangga sama rata."],
  ["leftovers", "leftouvers", "kata benda", "makanan sisa", "I heated up last night's leftovers.", "daily", "B1", "Aku memanaskan makanan sisa semalam."],
  ["interrupt", "interapt", "kata kerja", "menyela", "Sorry to interrupt your lunch.", "daily", "B1", "Maaf mengganggu makan siangmu."],
  ["hesitate", "heziteit", "kata kerja", "ragu-ragu", "Do not hesitate to ask for help.", "daily", "B1", "Jangan ragu untuk meminta bantuan."],
  ["preserve", "prizerv", "kata kerja", "mengawetkan / menjaga", "Store herbs in water to preserve them.", "daily", "B1", "Simpan daun bumbu di air agar tetap awet."],
  ["consume", "kensyum", "kata kerja", "mengonsumsi", "Try to consume less caffeine at night.", "daily", "B1", "Coba kurangi konsumsi kafein di malam hari."],
  ["clutter", "klater", "kata benda", "barang berantakan", "Clear the clutter from your room.", "daily", "B2", "Rapikan barang-barang berantakan di kamarmu."],
  ["thrift", "trift", "kata benda", "hemat / belanja bekas", "She loves shopping at thrift stores.", "daily", "B2", "Dia suka belanja di toko barang bekas."],
  ["moderate", "moderet", "kata sifat", "secukupnya / sedang", "Eat sugar in moderate amounts.", "daily", "B2", "Konsumsi gula secukupnya saja."],
  ["spontaneous", "sponteines", "kata sifat", "spontan", "We took a spontaneous road trip.", "daily", "B2", "Kami melakukan perjalanan darat secara spontan."],
  ["utensil", "yutensil", "kata benda", "peralatan makan/dapur", "Wash every kitchen utensil after use.", "daily", "B2", "Cuci setiap peralatan dapur setelah dipakai."],
  ["commute", "kemyut", "kata kerja", "perjalanan pulang-pergi", "My daily commute takes 40 minutes.", "daily", "B2", "Perjalanan pulang-pergiku memakan waktu 40 menit."],
  ["appliance", "eplaiens", "kata benda", "peralatan elektronik rumah", "Unplug the kitchen appliance after use.", "daily", "B2", "Cabut peralatan elektronik dapur setelah dipakai."],
  ["perishable", "perisyebel", "kata sifat", "mudah basi / rusak", "Put perishable food in the fridge fast.", "daily", "B2", "Segera simpan makanan mudah basi ke kulkas."],
  ["tedious", "tidies", "kata sifat", "membosankan / melelahkan", "Ironing shirts feels tedious to me.", "daily", "B2", "Menyetrika kemeja terasa membosankan bagiku."],
  ["dwell", "dwel", "kata kerja", "tinggal / terpaku", "Do not dwell on small mistakes.", "daily", "B2", "Jangan terus terpaku pada kesalahan kecil."],
  ["upkeep", "apkip", "kata benda", "biaya perawatan", "Old houses require constant upkeep.", "daily", "B2", "Rumah tua butuh perawatan terus-menerus."],
  ["nurture", "nercer", "kata kerja", "merawat / membina", "Good friendships take time to nurture.", "daily", "B2", "Persahabatan yang baik butuh waktu untuk dijaga."],
  ["unanimous", "yunenimes", "kata sifat", "sepakat bulat", "Our family choice for dinner was unanimous.", "daily", "B2", "Pilihan makan malam keluarga kami sepakat bulat."],
  ["wholesome", "holsem", "kata sifat", "sehat / penuh kebaikan", "We cooked a wholesome vegetable soup.", "daily", "B2", "Kami memasak sup sayur yang sehat."],
  ["makeshift", "meiksyift", "kata sifat", "darurat / sementara", "We used a box as a makeshift table.", "daily", "B2", "Kami memakai kardus sebagai meja darurat."],
  ["mundane", "mandein", "kata sifat", "biasa saja / rutin", "Even mundane tasks can feel calm.", "daily", "C1", "Tugas rutin yang biasa pun bisa terasa menenangkan."],
  ["frugal", "frugel", "kata sifat", "hemat / irit", "He lives a simple and frugal life.", "daily", "C1", "Dia menjalani hidup yang sederhana dan hemat."],
  ["ubiquitous", "yubikwites", "kata sifat", "ada di mana-mana", "Coffee shops are ubiquitous here.", "daily", "C1", "Kedai kopi ada di mana-mana di sini."],
  ["resilient", "rizilient", "kata sifat", "tangguh / cepat bangkit", "Kids are surprisingly resilient.", "daily", "C1", "Anak-anak ternyata sangat tangguh."],
  ["ephemeral", "ifemerel", "kata sifat", "sementara / singkat", "Sunset colors are beautiful yet ephemeral.", "daily", "C1", "Warna matahari terbenam indah namun hanya sebentar."],
  ["meticulous", "metikyules", "kata sifat", "sangat teliti", "She is meticulous about organizing notes.", "daily", "C1", "Dia sangat teliti saat merapikan catatan."],
  ["pragmatic", "pregmetik", "kata sifat", "praktis / realistis", "Let us take a pragmatic approach today.", "daily", "C1", "Mari ambil pendekatan praktis hari ini."],
  ["cordial", "kordiel", "kata sifat", "ramah / hangat", "They kept a cordial relationship.", "daily", "C1", "Mereka menjaga hubungan yang ramah."],
  ["procrastinate", "prokrestineit", "kata kerja", "menunda-nunda", "Break big tasks down so you do not procrastinate.", "daily", "C1", "Pecah tugas besar agar tidak menunda-nunda."],
  ["impeccable", "impekebel", "kata sifat", "sempurna / tanpa cela", "The cafe has impeccable service.", "daily", "C1", "Kafe itu punya pelayanan yang sempurna."],
  ["ameliorate", "emilioreit", "kata kerja", "memperbaiki keadaan", "More parks help ameliorate city heat.", "daily", "C1", "Lebih banyak taman membantu mengurangi panas kota."],
  ["conspicuous", "kenspikues", "kata sifat", "mencolok / mudah terlihat", "His bright yellow coat was conspicuous.", "daily", "C1", "Mantel kuning cerahnya sangat mencolok."],
  ["alleviate", "elivieit", "kata kerja", "meringankan", "A warm shower helps alleviate stress.", "daily", "C1", "Mandi air hangat membantu meredakan stres."],
  ["fastidious", "festidies", "kata sifat", "pemilih / sangat rapi", "He is fastidious about clean shoes.", "daily", "C1", "Dia sangat perfeksionis soal kebersihan sepatu."],
  ["gregarious", "grigeries", "kata sifat", "suka bergaul", "My sister is warm and gregarious.", "daily", "C1", "Adik perempuanku hangat dan suka bergaul."],

  // ==================== TECHNOLOGY (75 words: A1 -> C1) ====================
  ["device", "divais", "kata benda", "perangkat", "Sync your notes on every device.", "tech", "A1", "Sinkronkan catatanmu di setiap perangkat."],
  ["screen", "skrin", "kata benda", "layar", "Lower your screen brightness at night.", "tech", "A1", "Turunkan kecerahan layar saat malam hari."],
  ["charge", "carj", "kata kerja", "mengisi daya", "Remember to charge your phone.", "tech", "A1", "Ingat untuk mengisi daya HP-mu."],
  ["update", "apdeit", "kata kerja", "memperbarui", "Update the app to fix bugs.", "tech", "A1", "Perbarui aplikasi untuk memperbaiki bug."],
  ["button", "baten", "kata benda", "tombol", "Press the side button to lock.", "tech", "A1", "Tekan tombol samping untuk mengunci layar."],
  ["search", "serc", "kata kerja", "mencari", "Search for the file by name.", "tech", "A1", "Cari file berdasarkan namanya."],
  ["download", "daunloud", "kata kerja", "mengunduh", "Download the guide for offline reading.", "tech", "A1", "Unduh panduan ini untuk dibaca offline."],
  ["upload", "aploud", "kata kerja", "mengunggah", "Upload the photo to the shared album.", "tech", "A1", "Unggah foto itu ke album bersama."],
  ["password", "paswerd", "kata benda", "kata sandi", "Use a strong password for email.", "tech", "A1", "Gunakan kata sandi yang kuat untuk email."],
  ["battery", "bateri", "kata benda", "baterai", "Low power mode saves battery life.", "tech", "A1", "Mode hemat daya memperpanjang umur baterai."],
  ["message", "mesij", "kata benda", "pesan", "I sent you a quick message.", "tech", "A1", "Aku sudah mengirim pesan singkat kepadamu."],
  ["folder", "folder", "kata benda", "map / folder", "Put all invoices in one folder.", "tech", "A1", "Masukkan semua tagihan ke dalam satu folder."],
  ["keyboard", "kibord", "kata benda", "papan ketik", "This mechanical keyboard feels great.", "tech", "A1", "Keyboard mekanikal ini terasa nyaman dipakai."],
  ["speaker", "spiker", "kata benda", "pengeras suara", "Connect the phone to the Bluetooth speaker.", "tech", "A1", "Hubungkan HP ke speaker Bluetooth."],
  ["network", "netwerk", "kata benda", "jaringan", "Switch to a faster Wi-Fi network.", "tech", "A1", "Pindah ke jaringan Wi-Fi yang lebih cepat."],
  ["storage", "storij", "kata benda", "penyimpanan", "My phone storage is almost full.", "tech", "A2", "Penyimpanan HP-ku hampir penuh."],
  ["backup", "bekap", "kata benda", "cadangan data", "Always keep a backup of your photos.", "tech", "A2", "Selalu simpan cadangan foto-fotomu."],
  ["shortcut", "syortkat", "kata benda", "jalan pintas", "Use keyboard shortcuts to work faster.", "tech", "A2", "Pakai pintasan keyboard agar kerja lebih cepat."],
  ["wireless", "waierles", "kata sifat", "nirkabel", "Wireless earbuds are easy to carry.", "tech", "A2", "Earbuds nirkabel mudah dibawa ke mana-mana."],
  ["browser", "brauzer", "kata benda", "peramban web", "Clear your browser cache if it lags.", "tech", "A2", "Hapus cache browser jika terasa lemot."],
  ["install", "instol", "kata kerja", "memasang aplikasi", "Install Scriptable from the App Store.", "tech", "A2", "Pasang Scriptable dari App Store."],
  ["restart", "ristart", "kata kerja", "mulai ulang", "Restart the laptop after updating.", "tech", "A2", "Mulai ulang laptop setelah pembaruan selesai."],
  ["connect", "kenekt", "kata kerja", "menghubungkan", "Connect the cable firmly to the port.", "tech", "A2", "Sambungkan kabel dengan kuat ke port."],
  ["delete", "dilit", "kata kerja", "menghapus", "Delete duplicate screenshots to free space.", "tech", "A2", "Hapus tangkapan layar ganda untuk hemat ruang."],
  ["version", "versyen", "kata benda", "versi", "Which iOS version are you running?", "tech", "A2", "Versi iOS berapa yang sedang kamu pakai?"],
  ["account", "ekaunt", "kata benda", "akun", "Turn on two-factor login for your account.", "tech", "A2", "Aktifkan login dua faktor untuk akunmu."],
  ["monitor", "moniter", "kata benda", "layar monitor", "A second monitor boosts productivity.", "tech", "A2", "Monitor kedua meningkatkan produktivitas."],
  ["offline", "oflain", "kata sifat", "luring / tanpa internet", "This widget works completely offline.", "tech", "A2", "Widget ini bekerja sepenuhnya tanpa internet."],
  ["default", "difolt", "kata benda", "pengaturan bawaan", "Dark mode is enabled by default.", "tech", "A2", "Mode gelap aktif secara bawaan."],
  ["refresh", "rifresy", "kata kerja", "menyegarkan ulang", "Pull down to refresh the feed.", "tech", "A2", "Tarik layar ke bawah untuk memuat ulang beranda."],
  ["privacy", "praivesi", "kata benda", "privasi", "Check your app privacy settings.", "tech", "B1", "Periksa pengaturan privasi aplikasimu."],
  ["feature", "ficer", "kata benda", "fitur", "The new version adds a dark mode feature.", "tech", "B1", "Versi baru menambahkan fitur mode gelap."],
  ["compatible", "kempetibel", "kata sifat", "kompatibel / cocok", "Is this cable compatible with iPhone?", "tech", "B1", "Apakah kabel ini kompatibel dengan iPhone?"],
  ["glitch", "glic", "kata benda", "gangguan kecil / error", "A quick reboot fixed the screen glitch.", "tech", "B1", "Restart cepat memperbaiki gangguan layar itu."],
  ["interface", "interfeis", "kata benda", "antarmuka", "The app has a clean user interface.", "tech", "B1", "Aplikasi ini punya tampilan antarmuka yang bersih."],
  ["prototype", "prototaip", "kata benda", "purwarupa / model awal", "We tested a working prototype today.", "tech", "B1", "Kami menguji purwarupa yang sudah jalan hari ini."],
  ["configure", "kenfiger", "kata kerja", "mengonfigurasi / mengatur", "Configure the widget in two minutes.", "tech", "B1", "Atur konfigurasi widget dalam dua menit."],
  ["database", "deitebeis", "kata benda", "basis data", "Every word is stored in a local database.", "tech", "B1", "Setiap kata disimpan di basis data lokal."],
  ["synchronize", "singkrenaiz", "kata kerja", "menyelaraskan / sinkronisasi", "Your notes synchronize across devices.", "tech", "B1", "Catatanmu tersinkronisasi di semua perangkat."],
  ["permission", "permisyen", "kata benda", "izin akses", "Only grant location permission when needed.", "tech", "B1", "Berikan izin lokasi hanya saat diperlukan."],
  ["notification", "notifikaisyen", "kata benda", "notifikasi / pemberitahuan", "Mute noisy notifications while studying.", "tech", "B1", "Bisukan notifikasi berisik saat sedang belajar."],
  ["customize", "kastemaiz", "kata kerja", "menyesuaikan", "Customize your lock screen with widgets.", "tech", "B1", "Sesuaikan layar kuncimu dengan widget."],
  ["debug", "dibag", "kata kerja", "melacak dan memperbaiki bug", "It took an hour to debug the script.", "tech", "B1", "Butuh satu jam untuk melacak bug di skrip ini."],
  ["patch", "pec", "kata benda", "tambalan perbaikan", "Apple released a security patch today.", "tech", "B1", "Apple merilis perbaikan keamanan hari ini."],
  ["server", "server", "kata benda", "peladen / server", "The game server is under maintenance.", "tech", "B1", "Server game sedang dalam pemeliharaan."],
  ["troubleshoot", "trabelsyut", "kata kerja", "memecahkan masalah teknis", "Restart the router to troubleshoot Wi-Fi.", "tech", "B2", "Restart router untuk mengatasi masalah Wi-Fi."],
  ["encrypt", "enkript", "kata kerja", "mengenkripsi", "The app encrypts every message.", "tech", "B2", "Aplikasi ini mengenkripsi setiap pesan."],
  ["bandwidth", "bendwid", "kata benda", "kapasitas jaringan", "Video calls use a lot of bandwidth.", "tech", "B2", "Panggilan video memakai banyak kapasitas jaringan."],
  ["latency", "leitensi", "kata benda", "jeda waktu / latensi", "Low latency matters in online games.", "tech", "B2", "Latensi rendah sangat penting di game online."],
  ["seamless", "simles", "kata sifat", "mulus / tanpa hambatan", "Switching between devices feels seamless.", "tech", "B2", "Berpindah antar perangkat terasa sangat mulus."],
  ["automate", "otomeit", "kata kerja", "mengotomatiskan", "You can automate daily reminders.", "tech", "B2", "Kamu bisa mengotomatiskan pengingat harian."],
  ["algorithm", "elgeridem", "kata benda", "algoritma", "The feed algorithm learns your taste.", "tech", "B2", "Algoritma beranda mempelajari seleramu."],
  ["credentials", "kridensyels", "kata benda", "data login / kredensial", "Never share your login credentials.", "tech", "B2", "Jangan pernah bagikan data login kamu."],
  ["deploy", "diploi", "kata kerja", "meluncurkan / memasang", "We deploy updates every Friday.", "tech", "B2", "Kami meluncurkan pembaruan setiap hari Jumat."],
  ["render", "render", "kata kerja", "menampilkan / merender", "The browser renders the page fast.", "tech", "B2", "Browser menampilkan halaman dengan cepat."],
  ["firmware", "fermwer", "kata benda", "perangkat lunak tertanam", "Install the latest router firmware.", "tech", "B2", "Pasang firmware router versi terbaru."],
  ["cache", "kesy", "kata benda", "memori sementara", "Caching speeds up repeated page loads.", "tech", "B2", "Penyimpanan sementara mempercepat muat ulang halaman."],
  ["endpoint", "endpoin", "kata benda", "titik akses API", "Check if the API endpoint returns JSON.", "tech", "B2", "Cek apakah endpoint API mengembalikan JSON."],
  ["vulnerable", "valnerebel", "kata sifat", "rentan", "Outdated apps are vulnerable to attacks.", "tech", "B2", "Aplikasi lawas rentan terhadap serangan."],
  ["syntax", "sinteks", "kata benda", "aturan penulisan kode", "A missing bracket causes a syntax error.", "tech", "B2", "Kurung yang hilang menyebabkan error sintaks."],
  ["scalable", "skeilebel", "kata sifat", "mudah diskalakan", "They built a scalable cloud system.", "tech", "C1", "Mereka membangun sistem cloud yang mudah diskalakan."],
  ["deprecated", "deprekeitid", "kata sifat", "usang / tidak didukung lagi", "That old API endpoint is deprecated.", "tech", "C1", "Endpoint API lama itu sudah tidak didukung."],
  ["redundant", "ridandent", "kata sifat", "berlebihan / cadangan", "Remove redundant code to keep it clean.", "tech", "C1", "Hapus kode berlebih agar tetap rapi."],
  ["obsolete", "obselit", "kata sifat", "ketinggalan zaman", "Floppy disks became obsolete long ago.", "tech", "C1", "Disket sudah ketinggalan zaman sejak lama."],
  ["throttle", "trotel", "kata kerja", "membatasi kecepatan", "iOS may throttle background refreshes.", "tech", "C1", "iOS bisa membatasi pembaruan latar belakang."],
  ["idempotent", "aidempotent", "kata sifat", "hasil tetap sama meski diulang", "Payment retries must be idempotent.", "tech", "C1", "Percobaan ulang pembayaran harus tetap menghasilkan efek sama."],
  ["bottleneck", "botelnek", "kata benda", "titik hambatan kinerja", "Slow disk reads were the main bottleneck.", "tech", "C1", "Pembacaan disk lambat menjadi hambatan utamanya."],
  ["deterministic", "ditermistik", "kata sifat", "pasti / hasil konsisten", "A deterministic shuffle gives the same deck.", "tech", "C1", "Pengacakan deterministik menghasilkan urutan deck yang konsisten."],
  ["immutable", "imyutebel", "kata sifat", "tidak dapat diubah", "Keep configuration objects immutable.", "tech", "C1", "Jaga objek konfigurasi agar tidak berubah."],
  ["concurrent", "kenkarent", "kata sifat", "berjalan bersamaan", "The server handles thousands of concurrent users.", "tech", "C1", "Server menangani ribuan pengguna secara bersamaan."],
  ["abstraction", "ebstreksyen", "kata benda", "abstraksi / penyederhanaan", "Good abstractions hide messy details.", "tech", "C1", "Abstraksi yang baik menyembunyikan detail rumit."],
  ["telemetry", "telemetri", "kata benda", "pengumpulan data metrik", "Telemetry helps spot crashes early.", "tech", "C1", "Data telemetri membantu mendeteksi crash lebih awal."],
  ["sandbox", "sendboks", "kata benda", "lingkungan uji terisolasi", "Test untrusted scripts inside a sandbox.", "tech", "C1", "Uji skrip tak dikenal di dalam lingkungan terisolasi."],
  ["interoperable", "interoperabel", "kata sifat", "saling kompatibel antar sistem", "Open formats keep tools interoperable.", "tech", "C1", "Format terbuka membuat berbagai alat saling terhubung."],
  ["resilience", "riziliens", "kata benda", "ketahanan sistem", "Backups improve system resilience.", "tech", "C1", "Cadangan data meningkatkan ketahanan sistem."],

  // ==================== ACADEMIC (75 words: A1 -> C1) ====================
  ["research", "riserc", "kata benda", "penelitian", "She is doing research on sleep.", "academic", "A1", "Dia sedang melakukan penelitian tentang tidur."],
  ["explain", "iksplein", "kata kerja", "menjelaskan", "Please explain the main idea.", "academic", "A1", "Tolong jelaskan gagasan utamanya."],
  ["compare", "kemper", "kata kerja", "membandingkan", "Compare the two charts carefully.", "academic", "A1", "Bandingkan kedua grafik itu dengan teliti."],
  ["example", "igzempel", "kata benda", "contoh", "Give one clear example for each rule.", "academic", "A1", "Berikan satu contoh jelas untuk tiap aturan."],
  ["chapter", "cepter", "kata benda", "bab buku", "Read chapter three before class.", "academic", "A1", "Baca bab tiga sebelum kelas dimulai."],
  ["library", "laibreri", "kata benda", "perpustakaan", "I study best in the quiet library.", "academic", "A1", "Aku paling fokus belajar di perpustakaan yang tenang."],
  ["subject", "sabjekt", "kata benda", "mata pelajaran / topik", "History was my favorite subject.", "academic", "A1", "Sejarah dulu adalah mata pelajaran favoritku."],
  ["practice", "prektis", "kata benda", "latihan", "Daily practice builds vocabulary fast.", "academic", "A1", "Latihan harian membangun kosakata dengan cepat."],
  ["answer", "enser", "kata benda", "jawaban", "Double-check every answer before submitting.", "academic", "A1", "Periksa ulang tiap jawaban sebelum mengumpulkan."],
  ["question", "kwescen", "kata benda", "pertanyaan", "Ask a question if anything feels unclear.", "academic", "A1", "Ajukan pertanyaan jika ada yang kurang jelas."],
  ["meaning", "mining", "kata benda", "arti / makna", "Guess the meaning from context first.", "academic", "A1", "Tebak artinya dari konteks kalimat dulu."],
  ["sentence", "sentens", "kata benda", "kalimat", "Write one sentence using the new word.", "academic", "A1", "Tulis satu kalimat menggunakan kata baru itu."],
  ["review", "rivyu", "kata kerja", "mengulas kembali", "Review yesterday's notes for five minutes.", "academic", "A1", "Ulas catatan kemarin selama lima menit."],
  ["topic", "topik", "kata benda", "topik / pokok bahasan", "Pick a topic you genuinely enjoy.", "academic", "A1", "Pilih topik yang benar-benar kamu sukai."],
  ["mistake", "misteik", "kata benda", "kesalahan", "Every mistake teaches you something useful.", "academic", "A1", "Setiap kesalahan mengajarimu hal berguna."],
  ["summary", "sameri", "kata benda", "ringkasan", "Write a short summary of the chapter.", "academic", "A2", "Tulis ringkasan singkat dari bab tersebut."],
  ["evidence", "evidens", "kata benda", "bukti", "The theory needs stronger evidence.", "academic", "A2", "Teori itu membutuhkan bukti yang lebih kuat."],
  ["method", "meted", "kata benda", "metode / cara", "This study uses a new method.", "academic", "A2", "Penelitian ini menggunakan metode baru."],
  ["article", "artikel", "kata benda", "artikel", "I read an interesting science article.", "academic", "A2", "Aku membaca artikel sains yang menarik."],
  ["lecture", "lekcer", "kata benda", "kuliah / ceramah", "Take brief notes during the lecture.", "academic", "A2", "Catat poin singkat selama kuliah berlangsung."],
  ["opinion", "epinyen", "kata benda", "pendapat", "Support your opinion with real facts.", "academic", "A2", "Dukung pendapatmu dengan fakta nyata."],
  ["purpose", "perpes", "kata benda", "tujuan", "State the purpose of your essay clearly.", "academic", "A2", "Nyatakan tujuan esaimu dengan jelas."],
  ["result", "rizalt", "kata benda", "hasil", "The test result surprised everyone.", "academic", "A2", "Hasil tes itu mengejutkan semua orang."],
  ["measure", "mejer", "kata kerja", "mengukur", "We measure progress every week.", "academic", "A2", "Kami mengukur kemajuan setiap minggu."],
  ["observe", "ebzerv", "kata kerja", "mengamati", "Observe how the plant grows in sunlight.", "academic", "A2", "Amati bagaimana tanaman tumbuh di sinar matahari."],
  ["pattern", "petern", "kata benda", "pola", "Look for a repeating pattern in the data.", "academic", "A2", "Cari pola berulang di dalam data."],
  ["source", "sors", "kata benda", "sumber", "Check if the news source is trustworthy.", "academic", "A2", "Pastikan sumber beritanya dapat dipercaya."],
  ["outline", "autlain", "kata benda", "kerangka tulisan", "Draft a quick outline before writing.", "academic", "A2", "Buat kerangka singkat sebelum mulai menulis."],
  ["detail", "diteil", "kata benda", "rincian", "Pay attention to every small detail.", "academic", "A2", "Perhatikan setiap rincian kecil."],
  ["achieve", "eciv", "kata kerja", "mencapai", "Small steps help you achieve big goals.", "academic", "A2", "Langkah kecil membantumu mencapai tujuan besar."],
  ["concept", "konsept", "kata benda", "konsep", "It takes time to grasp this concept.", "academic", "B1", "Butuh waktu untuk memahami konsep ini."],
  ["analyze", "enelaiz", "kata kerja", "menganalisis", "We analyze the survey data first.", "academic", "B1", "Kami menganalisis data survei terlebih dahulu."],
  ["define", "difain", "kata kerja", "mendefinisikan", "Define key terms in the first paragraph.", "academic", "B1", "Definisikan istilah kunci di paragraf pertama."],
  ["factor", "fekter", "kata benda", "faktor", "Sleep is a major factor in focus.", "academic", "B1", "Tidur adalah faktor utama dalam menjaga fokus."],
  ["relevant", "relevent", "kata sifat", "relevan / berkaitan", "Only include relevant examples.", "academic", "B1", "Sertakan hanya contoh yang relevan."],
  ["argument", "argyument", "kata benda", "argumen / alasan", "Her argument was clear and convincing.", "academic", "B1", "Argumennya jelas dan meyakinkan."],
  ["contrast", "kontrest", "kata kerja", "mengontraskan / membedakan", "Contrast traditional and modern methods.", "academic", "B1", "Bandingkan perbedaan metode tradisional dan modern."],
  ["evaluate", "ivelyueit", "kata kerja", "mengevaluasi / menilai", "Evaluate each option before deciding.", "academic", "B1", "Evaluasi tiap pilihan sebelum mengambil keputusan."],
  ["interpret", "interprit", "kata kerja", "menafsirkan", "How do you interpret this chart?", "academic", "B1", "Bagaimana kamu menafsirkan grafik ini?"],
  ["context", "kontekst", "kata benda", "konteks", "Words change nuance depending on context.", "academic", "B1", "Nuansa kata berubah tergantung konteksnya."],
  ["estimate", "estimeit", "kata kerja", "memperkirakan", "Scientists estimate the age of the fossil.", "academic", "B1", "Ilmuwan memperkirakan usia fosil tersebut."],
  ["principle", "prinsipel", "kata benda", "prinsip / asas", "Spaced repetition is a proven learning principle.", "academic", "B1", "Pengulangan berkala adalah prinsip belajar yang terbukti."],
  ["structure", "strakcer", "kata benda", "struktur / susunan", "A clear structure makes essays easy to read.", "academic", "B1", "Struktur yang jelas membuat esai mudah dibaca."],
  ["variable", "veriebel", "kata benda", "variabel / faktor berubah", "Control every variable in the experiment.", "academic", "B1", "Kendalikan setiap variabel dalam eksperimen."],
  ["indicate", "indikeit", "kata kerja", "menunjukkan", "The numbers indicate steady growth.", "academic", "B1", "Angka-angka tersebut menunjukkan pertumbuhan stabil."],
  ["hypothesis", "haipotesis", "kata benda", "hipotesis / dugaan awal", "The experiment proved our hypothesis.", "academic", "B2", "Eksperimen itu membuktikan hipotesis kami."],
  ["significant", "signifikent", "kata sifat", "signifikan / berarti", "There was a significant drop in errors.", "academic", "B2", "Terjadi penurunan kesalahan yang signifikan."],
  ["perspective", "perspektiv", "kata benda", "sudut pandang", "Look at the issue from a new perspective.", "academic", "B2", "Lihat masalah ini dari sudut pandang baru."],
  ["derive", "diraiv", "kata kerja", "memperoleh / menurunkan", "We can derive the formula from data.", "academic", "B2", "Kita bisa menurunkan rumusnya dari data."],
  ["coherent", "kohirent", "kata sifat", "runtut / masuk akal", "Her essay presents a coherent argument.", "academic", "B2", "Esainya menyajikan argumen yang runtut."],
  ["cite", "sait", "kata kerja", "mengutip sumber", "Always cite your academic sources.", "academic", "B2", "Selalu cantumkan kutipan sumber akademikmu."],
  ["abstract", "ebstrekt", "kata benda", "abstrak / intisari", "Read the abstract before the full paper.", "academic", "B2", "Baca abstraknya sebelum membaca makalah lengkap."],
  ["criteria", "kraitiria", "kata benda", "kriteria / tolok ukur", "Check the grading criteria first.", "academic", "B2", "Periksa kriteria penilaian terlebih dahulu."],
  ["infer", "infer", "kata kerja", "menyimpulkan", "What can you infer from the graph?", "academic", "B2", "Apa yang bisa kamu simpulkan dari grafik itu?"],
  ["concise", "kensais", "kata sifat", "ringkas dan padat", "Keep your answers clear and concise.", "academic", "B2", "Buat jawabanmu jelas dan ringkas."],
  ["contradict", "kontredikt", "kata kerja", "bertentangan dengan", "New findings contradict the old claim.", "academic", "B2", "Temuan baru bertentangan dengan klaim lama."],
  ["preliminary", "priliminari", "kata sifat", "awal / pendahuluan", "These are only preliminary test results.", "academic", "B2", "Ini baru hasil pengujian awal."],
  ["substantial", "sabstensyel", "kata sifat", "besar / substansial", "She made substantial progress this term.", "academic", "B2", "Dia membuat kemajuan besar semester ini."],
  ["valid", "velid", "kata sifat", "sah / masuk akal", "That is a completely valid concern.", "academic", "B2", "Itu adalah kekhawatiran yang sangat masuk akal."],
  ["verify", "verifai", "kata kerja", "memverifikasi / memastikan", "Always verify quotes before publishing.", "academic", "B2", "Selalu verifikasi kutipan sebelum menerbitkan."],
  ["correlate", "koreleit", "kata kerja", "berkorelasi / berhubungan", "Study hours correlate with better scores.", "academic", "C1", "Jam belajar berkorelasi dengan nilai lebih baik."],
  ["empirical", "empirikel", "kata sifat", "empiris / berdasar pengamatan", "They rely on empirical data, not guesses.", "academic", "C1", "Mereka mengandalkan data empiris, bukan tebakan."],
  ["nuance", "nyuans", "kata benda", "nuansa / perbedaan halus", "Good writers capture subtle nuances.", "academic", "C1", "Penulis hebat mampu menangkap nuansa halus."],
  ["ambiguous", "embigyuas", "kata sifat", "ambigu / bermakna ganda", "Avoid ambiguous wording in exams.", "academic", "C1", "Hindari kalimat ambigu saat ujian."],
  ["synthesize", "sintesaiz", "kata kerja", "memadukan / menyintesis", "Synthesize findings from three papers.", "academic", "C1", "Padukan temuan dari tiga makalah penelitian."],
  ["plausible", "plozibel", "kata sifat", "masuk akal / mungkin benar", "That sounds like a plausible explanation.", "academic", "C1", "Itu terdengar seperti penjelasan yang masuk akal."],
  ["rigorous", "rigeres", "kata sifat", "ketat / teliti", "The paper went through rigorous review.", "academic", "C1", "Makalah itu melewati peninjauan yang ketat."],
  ["paradigm", "peredaim", "kata benda", "paradigma / pola pikir", "AI created a new paradigm in learning.", "academic", "C1", "AI menciptakan paradigma baru dalam belajar."],
  ["scrutinize", "skrutenaiz", "kata kerja", "meneliti dengan cermat", "Reviewers scrutinize every claim.", "academic", "C1", "Peninjau meneliti setiap klaim dengan cermat."],
  ["corroborate", "keroboreit", "kata kerja", "menguatkan bukti", "Three studies corroborate this finding.", "academic", "C1", "Tiga penelitian menguatkan temuan ini."],
  ["extrapolate", "ikstrepoleit", "kata kerja", "memproyeksikan dari data", "Do not extrapolate too far from small samples.", "academic", "C1", "Jangan menarik proyeksi terlalu jauh dari sampel kecil."],
  ["ubiquity", "yubikwiti", "kata benda", "keberadaan di mana-mana", "The essay explores smartphone ubiquity.", "academic", "C1", "Esai ini membahas keberadaan ponsel di mana-mana."],
  ["discrepancy", "diskrepensi", "kata benda", "ketidaksesuaian / selisih", "Explain the discrepancy between the two tables.", "academic", "C1", "Jelaskan selisih antara kedua tabel tersebut."],
  ["articulate", "artikyuleit", "kata kerja", "mengungkapkan dengan jelas", "Practice how to articulate complex ideas.", "academic", "C1", "Latih cara mengungkapkan ide rumit dengan jelas."],
  ["substantiate", "sabstensyieit", "kata kerja", "membuktikan dengan data", "You must substantiate every claim in your thesis.", "academic", "C1", "Kamu harus membuktikan setiap klaim di skripsimu."],

  // ==================== BUSINESS (35 words: A1 -> C1) ====================
  ["meeting", "miting", "kata benda", "rapat", "Our weekly meeting starts at 10 AM.", "business", "A1", "Rapat mingguan kita dimulai jam 10 pagi."],
  ["office", "ofis", "kata benda", "kantor", "I work from the office twice a week.", "business", "A1", "Aku bekerja dari kantor dua kali seminggu."],
  ["salary", "seleri", "kata benda", "gaji", "They discussed the starting salary openly.", "business", "A1", "Mereka membahas gaji awal secara terbuka."],
  ["budget", "bajet", "kata benda", "anggaran", "We stayed under budget this quarter.", "business", "A2", "Pengeluaran kami tetap di bawah anggaran kuartal ini."],
  ["client", "klaient", "kata benda", "klien", "We have a call with a client at 3 PM.", "business", "A2", "Kita ada telepon dengan klien jam 3 sore."],
  ["deadline", "dedlain", "kata benda", "tenggat waktu", "The project deadline is this Friday.", "business", "A2", "Tenggat proyeknya adalah hari Jumat ini."],
  ["colleague", "kolig", "kata benda", "rekan kerja", "My colleague helped fix the slides.", "business", "A2", "Rekan kerjaku membantu memperbaiki slide."],
  ["invoice", "invois", "kata benda", "faktur / tagihan", "Send the invoice after project sign-off.", "business", "A2", "Kirim tagihan setelah proyek disetujui."],
  ["contract", "kontrekt", "kata benda", "kontrak", "Read every clause before signing the contract.", "business", "A2", "Baca setiap pasal sebelum menandatangani kontrak."],
  ["feedback", "fidbek", "kata benda", "masukan / umpan balik", "Thanks for your honest feedback.", "business", "A2", "Terima kasih atas masukan jujurmu."],
  ["negotiate", "nigosyieit", "kata kerja", "bernegosiasi", "Both teams met to negotiate the terms.", "business", "B1", "Kedua tim bertemu untuk menegosiasikan syarat."],
  ["proposal", "prepouzel", "kata benda", "proposal / usulan", "Send the budget proposal by noon.", "business", "B1", "Kirim proposal anggaran sebelum siang."],
  ["priority", "praioriti", "kata benda", "prioritas", "Customer support is our top priority.", "business", "B1", "Layanan pelanggan adalah prioritas utama kami."],
  ["agenda", "ejenda", "kata benda", "agenda rapat", "Share the meeting agenda beforehand.", "business", "B1", "Bagikan agenda rapat sebelum dimulai."],
  ["revenue", "revenyu", "kata benda", "pendapatan kotor", "Monthly revenue grew by 12 percent.", "business", "B1", "Pendapatan bulanan naik 12 persen."],
  ["collaborate", "keleboreit", "kata kerja", "berkolaborasi", "Design and engineering collaborate closely.", "business", "B1", "Tim desain dan rekayasa berkolaborasi erat."],
  ["objective", "ebjektiv", "kata benda", "sasaran / target", "Our main objective is faster onboarding.", "business", "B1", "Target utama kami adalah proses masuk lebih cepat."],
  ["strategy", "streteji", "kata benda", "strategi", "We refined our marketing strategy.", "business", "B1", "Kami menyempurnakan strategi pemasaran kami."],
  ["milestone", "mailstoun", "kata benda", "tonggak pencapaian", "Launching v1 was a huge milestone.", "business", "B1", "Peluncuran v1 adalah pencapaian besar."],
  ["stakeholder", "steikholder", "kata benda", "pemangku kepentingan", "Update every stakeholder on the delay.", "business", "B2", "Kabari semua pemangku kepentingan soal keterlambatan."],
  ["delegate", "delegeit", "kata kerja", "mendelegasikan", "Good managers delegate routine work.", "business", "B2", "Manajer yang baik mendelegasikan tugas rutin."],
  ["benchmark", "bencmark", "kata benda", "tolok ukur", "Compare our speed against industry benchmarks.", "business", "B2", "Bandingkan kecepatan kita dengan tolok ukur industri."],
  ["incentive", "insentiv", "kata benda", "insentif / dorongan", "Early-bird pricing gives a clear incentive.", "business", "B2", "Harga pesan awal memberi dorongan beli yang jelas."],
  ["retention", "ritensyen", "kata benda", "tingkat bertahan pengguna", "Daily widgets boost user retention.", "business", "B2", "Widget harian meningkatkan kesetiaan pengguna."],
  ["consensus", "kensenses", "kata benda", "kesepakatan bersama", "We reached consensus after a short debate.", "business", "B2", "Kami mencapai kesepakatan setelah diskusi singkat."],
  ["escalate", "eskeleit", "kata kerja", "menaikkan ke level lebih tinggi", "Escalate urgent outages immediately.", "business", "B2", "Segera naikkan laporan gangguan darurat ke atasan."],
  ["allocate", "elokeit", "kata kerja", "mengalokasikan", "Allocate more hours to user testing.", "business", "B2", "Alokasikan lebih banyak jam untuk uji pengguna."],
  ["leverage", "leverij", "kata kerja", "memanfaatkan secara maksimal", "Leverage your strengths in the pitch.", "business", "C1", "Manfaatkan keunggulanmu saat presentasi."],
  ["feasible", "fizibel", "kata sifat", "layak dilakukan", "Is this timeline actually feasible?", "business", "C1", "Apakah jadwal ini benar-benar layak dicapai?"],
  ["streamline", "strimlain", "kata kerja", "menyederhanakan proses", "New tools streamline our workflow.", "business", "C1", "Alat baru menyederhanakan alur kerja kita."],
  ["viable", "vaiebel", "kata sifat", "layak berjalan / berkelanjutan", "Check if the business model is viable.", "business", "C1", "Periksa apakah model bisnis ini berkelanjutan."],
  ["mitigate", "mitigeit", "kata kerja", "mengurangi risiko", "Early testing helps mitigate launch risks.", "business", "C1", "Pengujian awal membantu mengurangi risiko peluncuran."],
  ["lucrative", "lukretiv", "kata sifat", "sangat menguntungkan", "They entered a lucrative niche market.", "business", "C1", "Mereka memasuki pasar khusus yang sangat menguntungkan."],
  ["contingent", "kentinjent", "kata sifat", "bergantung pada syarat", "Approval is contingent on final budget review.", "business", "C1", "Persetujuan bergantung pada tinjauan anggaran akhir."],
  ["expedite", "ekspedait", "kata kerja", "mempercepat proses", "Can we expedite the vendor approval?", "business", "C1", "Bisakah kita mempercepat persetujuan vendor?"],

  // ==================== TRAVEL (30 words: A1 -> C1) ====================
  ["journey", "jerni", "kata benda", "perjalanan", "The journey took six hours.", "travel", "A1", "Perjalanan itu memakan waktu enam jam."],
  ["ticket", "tiket", "kata benda", "tiket", "Keep your boarding ticket ready.", "travel", "A1", "Siapkan tiket naik pesawatmu."],
  ["airport", "erport", "kata benda", "bandara", "Arrive at the airport two hours early.", "travel", "A1", "Tiba di bandara dua jam lebih awal."],
  ["passport", "pasport", "kata benda", "paspor", "Check your passport expiration date.", "travel", "A1", "Periksa tanggal kedaluwarsa paspormu."],
  ["hotel", "houtel", "kata benda", "hotel", "The hotel is near the train station.", "travel", "A1", "Hotel itu dekat dengan stasiun kereta."],
  ["explore", "iksplor", "kata kerja", "menjelajahi", "We walked around to explore the city.", "travel", "A2", "Kami berjalan-jalan untuk menjelajahi kota."],
  ["luggage", "lagij", "kata benda", "bagasi / koper", "Keep your luggage close at the station.", "travel", "A2", "Jaga kopermu tetap dekat saat di stasiun."],
  ["souvenir", "suvenir", "kata benda", "oleh-oleh / cendera mata", "I bought a magnet as a souvenir.", "travel", "A2", "Aku membeli magnet kulkas sebagai oleh-oleh."],
  ["currency", "karensi", "kata benda", "mata uang", "Exchange a little local currency first.", "travel", "A2", "Tukar sedikit mata uang lokal terlebih dahulu."],
  ["reserve", "rizerv", "kata kerja", "memesan tempat", "Reserve a window seat if possible.", "travel", "A2", "Pesan kursi dekat jendela jika memungkinkan."],
  ["departure", "diparcer", "kata benda", "keberangkatan", "Check the departure gate on the board.", "travel", "B1", "Cek gerbang keberangkatan di papan informasi."],
  ["arrival", "eraivel", "kata benda", "kedatangan", "Text me upon arrival at the hotel.", "travel", "B1", "Kabari aku setibanya di hotel."],
  ["destination", "destineisyen", "kata benda", "tujuan wisata", "Kyoto is my dream destination.", "travel", "B1", "Kyoto adalah tujuan wisata impianku."],
  ["boarding", "bording", "kata benda", "naik pesawat", "Boarding begins in twenty minutes.", "travel", "B1", "Proses naik pesawat dimulai dua puluh menit lagi."],
  ["customs", "kastems", "kata benda", "bea cukai", "Declare food items at airport customs.", "travel", "B1", "Laporkan barang makanan di bea cukai bandara."],
  ["delay", "dilei", "kata benda", "keterlambatan", "Bad weather caused a flight delay.", "travel", "B1", "Cuaca buruk menyebabkan keterlambatan penerbangan."],
  ["landmark", "lendmark", "kata benda", "ikon / tempat terkenal", "Visit the city's historic landmark at dusk.", "travel", "B1", "Kunjungi ikon bersejarah kota itu saat senja."],
  ["itinerary", "aitinereri", "kata benda", "rencana perjalanan", "Here is our 3-day Bali itinerary.", "travel", "B2", "Ini rencana perjalanan 3 hari kita di Bali."],
  ["layover", "lei-ouver", "kata benda", "transit penerbangan", "We have a two-hour layover in Singapore.", "travel", "B2", "Kita transit dua jam di Singapura."],
  ["scenic", "sinik", "kata sifat", "indah pemandangannya", "We took the scenic coastal route.", "travel", "B2", "Kami memilih rute pesisir yang indah."],
  ["accommodate", "ekomodeit", "kata kerja", "menampung / memfasilitasi", "The villa can accommodate six guests.", "travel", "B2", "Vila ini bisa menampung enam tamu."],
  ["excursion", "ikskersyen", "kata benda", "wisata singkat / tamasya", "We booked a morning boat excursion.", "travel", "B2", "Kami memesan wisata perahu pagi hari."],
  ["hospitable", "hospitebel", "kata sifat", "ramah terhadap tamu", "The local hosts were warm and hospitable.", "travel", "B2", "Tuan rumah lokal sangat hangat dan ramah."],
  ["tranquil", "trengkwil", "kata sifat", "tenang dan damai", "The mountain village felt wonderfully tranquil.", "travel", "B2", "Desa pegunungan itu terasa sangat damai."],
  ["immerse", "imers", "kata kerja", "membaur / mendalami", "Travel helps you immerse in new cultures.", "travel", "C1", "Bepergian membantumu mendalami budaya baru."],
  ["wanderlust", "wonderlast", "kata benda", "hasrat kuat untuk bepergian", "Old travel photos always spark my wanderlust.", "travel", "C1", "Foto liburan lama selalu membangkitkan hasrat jalan-jalanku."],
  ["picturesque", "pikceres", "kata sifat", "indah seperti lukisan", "The harbor looks picturesque at sunrise.", "travel", "C1", "Pelabuhan itu tampak indah bagai lukisan saat matahari terbit."],
  ["serendipity", "serendipiti", "kata benda", "kebetulan yang menyenangkan", "Finding that hidden cafe was pure serendipity.", "travel", "C1", "Menemukan kafe tersembunyi itu kebetulan yang manis."],
  ["sojourn", "soujern", "kata benda", "persinggahan sementara", "Her summer sojourn in Japan changed her outlook.", "travel", "C1", "Persinggahannya di Jepang musim panas lalu mengubah cara pandangnya."],
  ["nomadic", "nomedik", "kata sifat", "berpindah-pindah", "Remote work enabled his nomadic lifestyle.", "travel", "C1", "Kerja jarak jauh memungkinkannya hidup berpindah-pindah."],

  // ==================== EMOTIONS (30 words: A1 -> C1) ====================
  ["happy", "hepi", "kata sifat", "bahagia / senang", "Small wins keep me happy.", "emotions", "A1", "Kemenangan kecil membuatku bahagia."],
  ["nervous", "nerves", "kata sifat", "gugup", "I felt nervous before my first speech.", "emotions", "A1", "Aku merasa gugup sebelum pidato pertamaku."],
  ["excited", "iksaitid", "kata sifat", "bersemangat / antusias", "She is excited about the new job.", "emotions", "A1", "Dia sangat antusias dengan pekerjaan barunya."],
  ["proud", "praud", "kata sifat", "bangga", "Be proud of every steady step.", "emotions", "A1", "Banggalah pada setiap langkah konsistenmu."],
  ["calm", "kam", "kata sifat", "tenang", "Take a deep breath and stay calm.", "emotions", "A1", "Tarik napas dalam dan tetap tenang."],
  ["grateful", "greitful", "kata sifat", "bersyukur", "I am grateful for your help.", "emotions", "A2", "Aku bersyukur atas bantuanmu."],
  ["confident", "konfident", "kata sifat", "percaya diri", "Practice makes you feel confident.", "emotions", "A2", "Latihan membuatmu merasa percaya diri."],
  ["curious", "kyuries", "kata sifat", "penasaran / ingin tahu", "Stay curious when learning a language.", "emotions", "A2", "Tetaplah penasaran saat belajar bahasa."],
  ["patient", "peisyent", "kata sifat", "sabar", "Be patient with your daily progress.", "emotions", "A2", "Sabarlah terhadap proses belajarmu tiap hari."],
  ["disappointed", "disepointid", "kata sifat", "kecewa", "He looked disappointed after the match.", "emotions", "A2", "Dia tampak kecewa setelah pertandingan."],
  ["anxious", "engsyas", "kata sifat", "cemas / gelisah", "He felt anxious before the interview.", "emotions", "B1", "Dia merasa cemas sebelum wawancara."],
  ["relieved", "rilivd", "kata sifat", "lega", "She felt relieved after the exam.", "emotions", "B1", "Dia merasa lega setelah ujian selesai."],
  ["inspired", "inspaierd", "kata sifat", "terinspirasi", "That talk left the whole team inspired.", "emotions", "B1", "Ceramah itu membuat seluruh tim terinspirasi."],
  ["frustrated", "frastreitid", "kata sifat", "frustrasi / kesal", "Step away briefly when you feel frustrated.", "emotions", "B1", "Menjauh sejenak saat kamu mulai merasa kesal."],
  ["determined", "ditermind", "kata sifat", "bertekad kuat", "She is determined to master English.", "emotions", "B1", "Dia bertekad kuat menguasai bahasa Inggris."],
  ["sincere", "sinsir", "kata sifat", "tulus", "Thank you for your sincere advice.", "emotions", "B1", "Terima kasih atas nasihat tulusmu."],
  ["content", "kentent", "kata sifat", "puas / merasa cukup", "He felt quietly content after dinner.", "emotions", "B1", "Dia merasa cukup dan tenang setelah makan malam."],
  ["overwhelmed", "ouverwelmd", "kata sifat", "kewalahan", "Take a break when you feel overwhelmed.", "emotions", "B2", "Beristirahatlah saat kamu merasa kewalahan."],
  ["empathy", "empeti", "kata benda", "empati", "Listening closely builds empathy.", "emotions", "B2", "Mendengarkan dengan saksama menumbuhkan empati."],
  ["nostalgic", "nosteljik", "kata sifat", "rindu masa lalu", "That song makes me feel nostalgic.", "emotions", "B2", "Lagu itu membuatku rindu masa lalu."],
  ["apprehensive", "eprihensiv", "kata sifat", "khawatir / was-was", "I was apprehensive about moving abroad.", "emotions", "B2", "Aku sempat khawatir soal pindah ke luar negeri."],
  ["resentful", "rizentful", "kata sifat", "menyimpan rasa kesal / dendam", "Let go of small slights so you do not feel resentful.", "emotions", "B2", "Lepaskan kekesalan kecil agar tidak menyimpan dendam."],
  ["enthusiastic", "entuziestik", "kata sifat", "sangat antusias", "The audience gave an enthusiastic applause.", "emotions", "B2", "Penonton memberikan tepuk tangan penuh semangat."],
  ["melancholy", "melengkoli", "kata benda", "rasa sendu / melankolis", "Rainy afternoons bring a gentle melancholy.", "emotions", "B2", "Sore yang hujan membawa rasa sendu yang lembut."],
  ["serene", "serin", "kata sifat", "tenang / damai", "The lake looked calm and serene.", "emotions", "C1", "Danau itu terlihat tenang dan damai."],
  ["ambivalent", "embivelent", "kata sifat", "bimbang / perasaan campur aduk", "I feel ambivalent about changing careers.", "emotions", "C1", "Perasaanku campur aduk soal pindah karier."],
  ["elated", "ileitid", "kata sifat", "sangat gembira", "She was elated when the scholarship arrived.", "emotions", "C1", "Dia sangat gembira saat beasiswanya diterima."],
  ["stoic", "stouik", "kata sifat", "tabah / tenang menghadapi cobaan", "He stayed remarkably stoic under pressure.", "emotions", "C1", "Dia tetap tabah luar biasa di bawah tekanan."],
  ["compassion", "kempesyen", "kata benda", "belas kasih", "Treat yourself with patience and compassion.", "emotions", "C1", "Perlakukan dirimu dengan sabar dan penuh kasih."],
  ["euphoria", "yuforia", "kata benda", "kebahagiaan meluap", "Crossing the finish line brought pure euphoria.", "emotions", "C1", "Melewati garis finis membawa kebahagiaan luar biasa."],
];

function mapTuple(row) {
  return {
    word: row[0],
    phonetic: row[1],
    pos: row[2],
    meaning: row[3],
    example: row[4],
    topic: row[5],
    level: row[6],
    exampleId: row[7] || "",
  };
}

function getAllVocab(state) {
  const seen = new Set();
  const list = [];
  const combined = [...(state.customVocab || []), ...RAW_VOCAB];
  for (const row of combined) {
    const obj = mapTuple(row);
    const key = obj.word.toLowerCase();
    if (!seen.has(key)) {
      seen.add(key);
      list.push(obj);
    }
  }
  return list;
}

// ==================== Date & Persistence ====================
function formatDate(d) {
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function getTodayKey() {
  return formatDate(new Date());
}

function addDaysKey(baseDateStr, days) {
  const parts = baseDateStr.split("-").map(Number);
  const d = new Date(parts[0], parts[1] - 1, parts[2]);
  d.setDate(d.getDate() + days);
  return formatDate(d);
}

function daysBetween(dateA, dateB) {
  if (!dateA || !dateB) return 999;
  const a = dateA.split("-").map(Number);
  const b = dateB.split("-").map(Number);
  const ta = new Date(a[0], a[1] - 1, a[2]).getTime();
  const tb = new Date(b[0], b[1] - 1, b[2]).getTime();
  return Math.round((tb - ta) / (24 * 60 * 60 * 1000));
}

function getFM() {
  return FileManager.local();
}

function getStatePath(filename = STATE_FILE) {
  const fm = getFM();
  return fm.joinPath(fm.documentsDirectory(), filename);
}

function loadState() {
  const fm = getFM();
  const path = getStatePath(STATE_FILE);
  if (fm.fileExists(path)) {
    try {
      const parsed = JSON.parse(fm.readString(path));
      return {
        ...DEFAULT_STATE,
        ...parsed,
        topics: Array.isArray(parsed.topics) && parsed.topics.length ? parsed.topics : [...DEFAULT_STATE.topics],
        srs: parsed.srs && typeof parsed.srs === "object" ? parsed.srs : {},
        customVocab: Array.isArray(parsed.customVocab) ? parsed.customVocab : [],
        todayWords: Array.isArray(parsed.todayWords) ? parsed.todayWords : [],
        todayDone: Array.isArray(parsed.todayDone) ? parsed.todayDone : [],
      };
    } catch (e) {
      // fall through to fresh state
    }
  }

  // Migrate v1 state if user upgraded from v1
  const legacyPath = getStatePath(LEGACY_STATE_FILE);
  const fresh = {
    ...DEFAULT_STATE,
    topics: [...DEFAULT_STATE.topics],
    srs: {},
    customVocab: [],
    todayWords: [],
    todayDone: [],
  };
  if (fm.fileExists(legacyPath)) {
    try {
      const old = JSON.parse(fm.readString(legacyPath));
      if (Array.isArray(old.topics) && old.topics.length) fresh.topics = old.topics;
      if (old.levelGroup && LEVEL_GROUPS[old.levelGroup]) fresh.levelGroup = old.levelGroup;
      if (old.dailyGoal) fresh.dailyGoal = old.dailyGoal;
      if (old.intervalMin) fresh.intervalMin = old.intervalMin;
      if (old.theme) fresh.theme = old.theme;
      const today = getTodayKey();
      if (Array.isArray(old.known)) {
        for (const w of old.known) {
          fresh.srs[w] = { box: 2, nextDue: addDaysKey(today, 3), lastSeen: today };
        }
      }
      saveState(fresh);
    } catch (e) {
      // ignore corrupted legacy file
    }
  }
  return fresh;
}

function saveState(state) {
  const fm = getFM();
  fm.writeString(getStatePath(STATE_FILE), JSON.stringify(state, null, 2));
}

function recordActivity(state) {
  const today = getTodayKey();
  if (state.lastActiveDate === today) return;
  const diff = daysBetween(state.lastActiveDate, today);
  state.streak = diff === 1 ? (state.streak || 0) + 1 : 1;
  state.lastActiveDate = today;
}

// ==================== SRS Engine ====================
function getSrsBox(state, word) {
  return (state.srs[word] && state.srs[word].box) || 0;
}

function promoteWord(state, word) {
  const today = getTodayKey();
  const currentBox = getSrsBox(state, word);
  const nextBox = Math.min(SRS_INTERVAL_DAYS.length - 1, currentBox + 1);
  const intervalDays = SRS_INTERVAL_DAYS[nextBox];
  state.srs[word] = {
    box: nextBox,
    nextDue: addDaysKey(today, intervalDays),
    lastSeen: today,
  };
  if (!state.todayDone.includes(word)) {
    state.todayDone.push(word);
  }
  recordActivity(state);
  saveState(state);
}

function demoteWord(state, word) {
  const today = getTodayKey();
  state.srs[word] = {
    box: 0,
    nextDue: today,
    lastSeen: today,
  };
  state.todayDone = state.todayDone.filter((w) => w !== word);
  recordActivity(state);
  saveState(state);
}

function countMastered(state) {
  return Object.values(state.srs).filter((s) => s && s.box >= 1).length;
}

// ==================== Daily Deck Builder ====================
function hashSeed(str) {
  let h = 2166136261;
  for (let i = 0; i < str.length; i++) {
    h ^= str.charCodeAt(i);
    h = Math.imul(h, 16777619);
  }
  return h >>> 0;
}

function buildDailyDeck(state, forceRebuild = false) {
  const today = getTodayKey();
  const allVocab = getAllVocab(state);
  const byWord = new Map(allVocab.map((v) => [v.word, v]));
  const allowedLevels = (LEVEL_GROUPS[state.levelGroup] || LEVEL_GROUPS.starter).levels;

  if (!forceRebuild && state.todayDate === today && state.todayWords.length > 0) {
    const existing = state.todayWords.map((w) => byWord.get(w)).filter(Boolean);
    if (existing.length > 0) return existing;
  }

  // Filter pool by selected topics + level (custom words always included)
  const pool = allVocab.filter(
    (v) =>
      v.topic === "custom" ||
      (state.topics.includes(v.topic) && allowedLevels.includes(v.level))
  );
  const activePool = pool.length ? pool : allVocab;

  // Priority 1: SRS due review words (box > 0 and nextDue <= today)
  const dueReview = activePool.filter((v) => {
    const rec = state.srs[v.word];
    return rec && rec.box > 0 && rec.nextDue <= today;
  });

  // Priority 2: Unlearned words (no record or box === 0), sorted A1 -> C1
  const newWords = activePool.filter((v) => {
    const rec = state.srs[v.word];
    return !rec || rec.box === 0;
  });

  dueReview.sort((a, b) => hashSeed(today + a.word) - hashSeed(today + b.word));
  newWords.sort((a, b) => {
    const rankDiff = (LEVEL_RANK[a.level] || 1) - (LEVEL_RANK[b.level] || 1);
    if (rankDiff !== 0) return rankDiff;
    return hashSeed(today + a.word) - hashSeed(today + b.word);
  });

  let selected = [...dueReview, ...newWords].slice(0, state.dailyGoal);
  if (selected.length < state.dailyGoal) {
    const chosenSet = new Set(selected.map((v) => v.word));
    const extras = activePool
      .filter((v) => !chosenSet.has(v.word))
      .sort((a, b) => hashSeed(today + a.word) - hashSeed(today + b.word));
    selected = [...selected, ...extras].slice(0, Math.min(state.dailyGoal, activePool.length));
  }

  state.todayDate = today;
  state.todayWords = selected.map((v) => v.word);
  state.todayDone = [];
  state.manualOffset = 0;
  saveState(state);
  return selected;
}

function getCurrentWordInfo(state) {
  const deck = buildDailyDeck(state);
  const doneSet = new Set(state.todayDone);
  const remaining = deck.filter((v) => !doneSet.has(v.word));
  const doneCount = deck.length - remaining.length;

  const activeList = remaining.length > 0 ? remaining : deck;
  const intervalMs = Math.max(1, state.intervalMin) * 60 * 1000;
  const slot = Math.floor(Date.now() / intervalMs);
  const idx =
    (((slot + (state.manualOffset || 0)) % activeList.length) + activeList.length) %
    activeList.length;

  const entry = activeList[idx];
  const nextWords = [];
  for (let i = 1; i <= Math.min(4, activeList.length - 1); i++) {
    nextWords.push(activeList[(idx + i) % activeList.length]);
  }

  return {
    entry,
    box: getSrsBox(state, entry.word),
    doneCount,
    totalCount: deck.length,
    allDone: remaining.length === 0,
    deck,
    nextWords,
    streak: state.streak || 0,
  };
}

// ==================== Widget Renderers ====================
function buildLockScreenInline(info) {
  const w = new ListWidget();
  const e = info.entry;
  const t = w.addText(`${e.word} = ${e.meaning}`);
  t.font = Font.mediumSystemFont(13);
  return w;
}

function buildLockScreenRectangular(info) {
  const w = new ListWidget();
  w.setPadding(2, 2, 2, 2);
  const e = info.entry;

  const top = w.addStack();
  top.layoutHorizontally();
  top.centerAlignContent();

  const wordText = top.addText(`> ${e.word}`);
  wordText.font = new Font("Menlo-Bold", 15);
  wordText.lineLimit = 1;
  wordText.minimumScaleFactor = 0.72;

  top.addSpacer();
  const lvl = top.addText(`${e.level}`);
  lvl.font = new Font("Menlo", 10);
  lvl.textOpacity = 0.7;

  const phon = w.addText(`/${e.phonetic}/ \u00B7 ${e.meaning}`);
  phon.font = Font.semiboldSystemFont(12);
  phon.lineLimit = 1;
  phon.minimumScaleFactor = 0.72;

  const ex = w.addText(e.example);
  ex.font = Font.systemFont(10);
  ex.textOpacity = 0.8;
  ex.lineLimit = 1;
  ex.minimumScaleFactor = 0.78;

  return w;
}

function buildLockScreenCircular(info) {
  const w = new ListWidget();
  const e = info.entry;
  const t1 = w.addText(e.level);
  t1.font = Font.boldSystemFont(11);
  t1.centerAlignText();

  const t2 = w.addText(e.word);
  t2.font = Font.semiboldSystemFont(11);
  t2.lineLimit = 1;
  t2.minimumScaleFactor = 0.5;
  t2.centerAlignText();
  return w;
}

function addTrafficLights(stack) {
  const colors = ["#ff5f56", "#ffbd2e", "#27c93f"];
  for (let i = 0; i < colors.length; i++) {
    const sym = SFSymbol.named("circle.fill");
    const img = stack.addImage(sym.image);
    img.imageSize = new Size(8, 8);
    img.tintColor = new Color(colors[i]);
    if (i < colors.length - 1) stack.addSpacer(4);
  }
}

function appendLargeQueue(w, info, isDark = true) {
  w.addSpacer(10);
  const divider = w.addStack();
  divider.size = new Size(280, 1);
  divider.backgroundColor = isDark ? new Color("#ffffff", 0.14) : new Color("#000000", 0.12);
  w.addSpacer(8);

  const label = w.addText("NEXT TODAY");
  label.font = new Font("Menlo-Bold", 10);
  label.textColor = isDark ? new Color("#8ba89c") : new Color("#6b7280");
  w.addSpacer(4);

  for (const item of info.nextWords) {
    const row = w.addStack();
    row.layoutHorizontally();
    row.centerAlignContent();
    const wTxt = row.addText(`${item.word}`);
    wTxt.font = new Font("Menlo-Bold", 12);
    wTxt.textColor = isDark ? new Color("#f8fafc") : new Color("#111827");
    wTxt.lineLimit = 1;
    row.addSpacer(6);
    const mTxt = row.addText(`\u2014 ${item.meaning}`);
    mTxt.font = Font.systemFont(12);
    mTxt.textColor = isDark ? new Color("#94a3b8") : new Color("#4b5563");
    mTxt.lineLimit = 1;
    row.addSpacer();
    const lv = row.addText(item.level);
    lv.font = new Font("Menlo", 10);
    lv.textColor = isDark ? new Color("#4ade80") : new Color("#6b7280");
    w.addSpacer(3);
  }
}

function actionUrl(action, extra = "") {
  try {
    const base = URLScheme.forRunningScript();
    const sep = base.includes("?") ? "&" : "?";
    return `${base}${sep}action=${encodeURIComponent(action)}${extra}`;
  } catch (e) {
    return "";
  }
}

function addWidgetActionBar(container, entry, style = "terminal", isMedium = false) {
  const bar = container.addStack();
  bar.layoutHorizontally();
  bar.centerAlignContent();
  bar.spacing = isMedium ? 5 : 8;

  const isLight = style === "sticky";
  const primaryBg =
    style === "terminal" || style === "flashcard"
      ? new Color("#16a34a", 0.9)
      : style === "sticky"
        ? new Color("#16a34a")
        : new Color("#ffffff", 0.92);
  const primaryText = style === "gradient" ? new Color("#4c1d95") : Color.white();
  const secondaryBg = isLight
    ? new Color("#1f2937", 0.1)
    : new Color("#ffffff", 0.12);
  const secondaryText = isLight ? new Color("#1f2937") : new Color("#f1f5f9");

  const buttons = [
    {
      label: "\u2713 Hafal",
      url: actionUrl("known", `&word=${encodeURIComponent(entry.word)}`),
      primary: true,
    },
    { label: "\u2192 Next", url: actionUrl("next"), primary: false },
    { label: "\u26A1 Kuis", url: actionUrl("quiz"), primary: false },
    { label: "\u2699 Menu", url: actionUrl("menu"), primary: false },
  ];

  for (const b of buttons) {
    const pill = bar.addStack();
    pill.layoutHorizontally();
    pill.centerAlignContent();
    pill.backgroundColor = b.primary ? primaryBg : secondaryBg;
    pill.cornerRadius = isMedium ? 7 : 9;
    pill.setPadding(isMedium ? 4 : 6, isMedium ? 7 : 10, isMedium ? 4 : 6, isMedium ? 7 : 10);
    if (b.url) pill.url = b.url;

    const txt = pill.addText(b.label);
    txt.font = Font.semiboldSystemFont(isMedium ? 10 : 12);
    txt.textColor = b.primary ? primaryText : secondaryText;
    txt.lineLimit = 1;
    txt.minimumScaleFactor = 0.75;
  }
}

function buildTerminalWidget(info, family) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#090d10"), new Color("#0c1d18"), new Color("#0a0e12")];
  grad.locations = [0.0, 0.55, 1.0];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(
    isMedium ? 8 : isSmall ? 12 : 14,
    isSmall ? 12 : 16,
    isMedium ? 8 : isSmall ? 12 : 14,
    isSmall ? 12 : 16
  );

  const header = w.addStack();
  header.layoutHorizontally();
  header.centerAlignContent();
  addTrafficLights(header);
  header.addSpacer();

  const streakStr = info.streak > 0 && !isSmall ? ` \u00B7 \uD83D\uDD25${info.streak}` : "";
  const progress = header.addText(`words ${info.doneCount}/${info.totalCount}${streakStr}`);
  progress.font = new Font("Menlo", isSmall ? 9 : 10);
  progress.textColor = new Color("#8ba89c");

  w.addSpacer(isMedium ? 2 : isSmall ? 6 : 8);

  const cmdText = info.allDone
    ? "~ % learn --done \u2713"
    : info.box > 0
      ? `~ % review --srs-lv${info.box}`
      : "~ % learn --today";
  const cmd = w.addText(cmdText);
  cmd.font = new Font("Menlo", isSmall || isMedium ? 9 : 11);
  cmd.textColor = new Color("#889992");
  cmd.lineLimit = 1;

  w.addSpacer(isMedium ? 2 : isSmall ? 4 : 6);

  const wordRow = w.addStack();
  wordRow.layoutHorizontally();
  wordRow.centerAlignContent();

  const arrow = wordRow.addText("> ");
  arrow.font = new Font("Menlo-Bold", isSmall ? 16 : isMedium ? 18 : 22);
  arrow.textColor = new Color("#4ade80");

  const wordTxt = wordRow.addText(e.word);
  wordTxt.font = new Font("Menlo-Bold", isSmall ? 16 : isMedium ? 18 : 22);
  wordTxt.textColor = new Color("#ffffff");
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.62;

  wordRow.addSpacer(4);
  const cursor = wordRow.addStack();
  cursor.size = new Size(isSmall ? 7 : isMedium ? 8 : 9, isSmall ? 16 : isMedium ? 18 : 22);
  cursor.backgroundColor = new Color("#4ade80");
  cursor.cornerRadius = 1;

  w.addSpacer(isMedium ? 2 : isSmall ? 4 : 6);

  const phon = w.addText(`# ${e.phonetic}  [${e.level}]`);
  phon.font = new Font("Menlo", isSmall || isMedium ? 10 : 12);
  phon.textColor = new Color("#9ca3af");
  phon.lineLimit = 1;

  w.addSpacer(isMedium ? 1 : 2);

  const meaning = w.addText(`// ${e.meaning}`);
  meaning.font = new Font("Menlo-Bold", isSmall || isMedium ? 11 : 13);
  meaning.textColor = new Color("#4ade80");
  meaning.lineLimit = isSmall ? 2 : 1;
  meaning.minimumScaleFactor = 0.8;

  if (!isSmall) {
    w.addSpacer(isMedium ? 2 : 4);
    const ex = w.addText(`// ${e.example}`);
    ex.font = new Font("Menlo", isMedium ? 10 : 11);
    ex.textColor = new Color("#e2e8f0");
    ex.lineLimit = isMedium ? 1 : 2;
    ex.minimumScaleFactor = 0.72;

    if (e.exampleId) {
      const exId = w.addText(`// \u21B3 ${e.exampleId}`);
      exId.font = new Font("Menlo", isMedium ? 9 : 11);
      exId.textColor = new Color("#94a3b8");
      exId.lineLimit = isMedium ? 1 : 2;
      exId.minimumScaleFactor = 0.72;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(w, info, true);
  }

  w.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(w, e, "terminal", isMedium);
  }
  return w;
}

function buildStickyWidget(info, family) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#f97316"), new Color("#ec4899")];
  grad.locations = [0, 1];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(8, 8, 8, 8);

  const note = w.addStack();
  note.layoutVertically();
  note.backgroundColor = new Color("#fef9c3");
  note.cornerRadius = 12;
  note.setPadding(isMedium ? 9 : 11, 12, isMedium ? 9 : 11, 12);

  const top = note.addStack();
  top.layoutHorizontally();
  const wordTxt = top.addText(e.word);
  wordTxt.font = Font.boldSystemFont(isSmall ? 17 : isMedium ? 19 : 21);
  wordTxt.textColor = new Color("#1f2937");
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.7;

  top.addSpacer();
  const count = top.addText(`${info.doneCount}/${info.totalCount}`);
  count.font = Font.mediumSystemFont(10);
  count.textColor = new Color("#9ca3af");

  const phon = note.addText(`/${e.phonetic}/ \u00B7 ${e.pos} \u00B7 ${e.level}`);
  phon.font = Font.italicSystemFont(isSmall ? 10 : 11);
  phon.textColor = new Color("#6b7280");
  phon.lineLimit = 1;

  note.addSpacer(3);

  const meaning = note.addText(`= ${e.meaning}`);
  meaning.font = Font.semiboldSystemFont(isSmall ? 12 : 14);
  meaning.textColor = new Color("#111827");
  meaning.lineLimit = isMedium ? 1 : 2;

  if (!isSmall) {
    note.addSpacer(2);
    const ex = note.addText(e.example);
    ex.font = Font.systemFont(isMedium ? 10 : 11);
    ex.textColor = new Color("#374151");
    ex.lineLimit = isMedium ? 1 : 2;
    ex.minimumScaleFactor = 0.75;
    if (e.exampleId) {
      const exId = note.addText(`\u21B3 ${e.exampleId}`);
      exId.font = Font.italicSystemFont(isMedium ? 9 : 11);
      exId.textColor = new Color("#6b7280");
      exId.lineLimit = isMedium ? 1 : 2;
      exId.minimumScaleFactor = 0.75;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(note, info, false);
  }

  note.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(note, e, "sticky", isMedium);
  }
  return w;
}

function buildGradientWidget(info, family) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#4c1d95"), new Color("#9333ea"), new Color("#ec4899")];
  grad.locations = [0, 0.55, 1];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(isMedium ? 11 : 14, isSmall ? 12 : 16, isMedium ? 11 : 14, isSmall ? 12 : 16);

  const top = w.addStack();
  top.layoutHorizontally();
  top.centerAlignContent();

  const wordTxt = top.addText(e.word);
  wordTxt.font = Font.boldSystemFont(isSmall ? 18 : isMedium ? 21 : 24);
  wordTxt.textColor = Color.white();
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.68;

  if (!isSmall) {
    top.addSpacer(8);
    const pos = top.addText(e.pos);
    pos.font = Font.systemFont(11);
    pos.textColor = new Color("#ffffff", 0.78);
  }

  top.addSpacer();
  const badge = top.addText(`${info.doneCount}/${info.totalCount}`);
  badge.font = Font.semiboldSystemFont(11);
  badge.textColor = new Color("#ffffff", 0.85);

  const phon = w.addText(`/${e.phonetic}/ \u00B7 ${e.level}`);
  phon.font = Font.systemFont(isSmall ? 11 : 12);
  phon.textColor = new Color("#ffffff", 0.78);

  w.addSpacer(isMedium ? 4 : 6);

  const meaning = w.addText(e.meaning);
  meaning.font = Font.boldSystemFont(isSmall ? 14 : 16);
  meaning.textColor = Color.white();
  meaning.lineLimit = isMedium ? 1 : 2;

  if (!isSmall) {
    w.addSpacer(2);
    const ex = w.addText(e.example);
    ex.font = Font.systemFont(isMedium ? 10 : 12);
    ex.textColor = new Color("#ffffff", 0.92);
    ex.lineLimit = isMedium ? 1 : 2;
    ex.minimumScaleFactor = 0.75;
    if (e.exampleId) {
      const exId = w.addText(`\u21B3 ${e.exampleId}`);
      exId.font = Font.italicSystemFont(isMedium ? 9 : 11);
      exId.textColor = new Color("#ffffff", 0.75);
      exId.lineLimit = isMedium ? 1 : 2;
      exId.minimumScaleFactor = 0.75;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(w, info, true);
  }

  w.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(w, e, "gradient", isMedium);
  }
  return w;
}

function buildFlashcardWidget(info, family) {
  const w = new ListWidget();
  const isSmall = family === "small";
  const isMedium = family === "medium";
  const isLarge = family === "large";
  const e = info.entry;

  const grad = new LinearGradient();
  grad.colors = [new Color("#0a1612"), new Color("#11291f"), new Color("#0c1c16")];
  grad.locations = [0, 0.6, 1];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;
  w.setPadding(isMedium ? 11 : 14, isSmall ? 12 : 16, isMedium ? 11 : 14, isSmall ? 12 : 16);

  const top = w.addStack();
  top.layoutHorizontally();
  const tag = top.addText(`FLASHCARD \u00B7 ${e.level}`);
  tag.font = Font.semiboldSystemFont(isSmall ? 9 : 11);
  tag.textColor = new Color("#6ee7b7");
  top.addSpacer();
  const prog = top.addText(`${info.doneCount}/${info.totalCount}`);
  prog.font = Font.mediumSystemFont(isSmall ? 9 : 11);
  prog.textColor = new Color("#9ca3af");

  w.addSpacer(isMedium ? 5 : 8);

  const wordTxt = w.addText(e.word);
  wordTxt.font = Font.boldSystemFont(isSmall ? 20 : isMedium ? 22 : 26);
  wordTxt.textColor = Color.white();
  wordTxt.lineLimit = 1;
  wordTxt.minimumScaleFactor = 0.65;

  const meaning = w.addText(e.meaning);
  meaning.font = Font.boldSystemFont(isSmall ? 14 : 16);
  meaning.textColor = new Color("#34d399");
  meaning.lineLimit = isMedium ? 1 : 2;

  if (!isSmall) {
    w.addSpacer(2);
    const sub = w.addText(`/${e.phonetic}/ \u2014 ${e.example}`);
    sub.font = Font.systemFont(isMedium ? 10 : 11);
    sub.textColor = new Color("#e5e7eb");
    sub.lineLimit = isMedium ? 1 : 2;
    sub.minimumScaleFactor = 0.75;
    if (e.exampleId) {
      const subId = w.addText(`\u21B3 ${e.exampleId}`);
      subId.font = Font.italicSystemFont(isMedium ? 9 : 11);
      subId.textColor = new Color("#9ca3af");
      subId.lineLimit = isMedium ? 1 : 2;
      subId.minimumScaleFactor = 0.75;
    }
  }

  if (isLarge && info.nextWords.length) {
    appendLargeQueue(w, info, true);
  }

  w.addSpacer();
  if (isMedium || isLarge) {
    addWidgetActionBar(w, e, "flashcard", isMedium);
  }
  return w;
}

function createWidget(state) {
  const info = getCurrentWordInfo(state);
  const family = config.widgetFamily || "medium";
  const param = (args.widgetParameter || "").trim().toLowerCase();
  const theme = ["terminal", "sticky", "gradient", "flashcard"].includes(param)
    ? param
    : state.theme;

  let widget;
  if (family === "accessoryInline") {
    widget = buildLockScreenInline(info);
  } else if (family === "accessoryRectangular") {
    widget = buildLockScreenRectangular(info);
  } else if (family === "accessoryCircular") {
    widget = buildLockScreenCircular(info);
  } else if (theme === "sticky") {
    widget = buildStickyWidget(info, family);
  } else if (theme === "gradient") {
    widget = buildGradientWidget(info, family);
  } else if (theme === "flashcard") {
    widget = buildFlashcardWidget(info, family);
  } else {
    widget = buildTerminalWidget(info, family);
  }

  const refreshMs = Math.max(1, state.intervalMin) * 60 * 1000;
  widget.refreshAfterDate = new Date(Date.now() + refreshMs);
  return widget;
}

// ==================== Interactive Quiz & Flashcard ====================
function shuffle(arr) {
  const a = [...arr];
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

async function runQuizMode(state) {
  const info = getCurrentWordInfo(state);
  const allVocab = getAllVocab(state);
  const questions = shuffle(info.deck).slice(0, Math.min(5, info.deck.length));
  let score = 0;

  for (let i = 0; i < questions.length; i++) {
    const q = questions[i];
    const distractors = shuffle(
      allVocab.filter((v) => v.word !== q.word && v.meaning !== q.meaning)
    )
      .slice(0, 3)
      .map((v) => v.meaning);
    const options = shuffle([q.meaning, ...distractors]);

    const a = new Alert();
    a.title = `Kuis ${i + 1}/${questions.length} \u00B7 ${q.word}`;
    a.message = `/${q.phonetic}/ (${q.pos} \u00B7 ${q.level})\nPilih arti yang benar:`;
    options.forEach((opt) => a.addAction(opt));
    a.addCancelAction("Keluar Kuis");

    const picked = await a.presentSheet();
    if (picked === -1) break;

    state.quizTotal = (state.quizTotal || 0) + 1;
    const isRight = options[picked] === q.meaning;
    const res = new Alert();
    const exLine = q.exampleId ? `"${q.example}"\n\u21B3 ${q.exampleId}` : `"${q.example}"`;
    if (isRight) {
      score++;
      state.quizCorrectTotal = (state.quizCorrectTotal || 0) + 1;
      promoteWord(state, q.word);
      const box = getSrsBox(state, q.word);
      res.title = `\u2713 Benar! (${q.word} = ${q.meaning})`;
      res.message = `${exLine}\n\nSRS naik ke Lv ${box} (ulang ${SRS_INTERVAL_DAYS[box]} hari lagi).`;
    } else {
      demoteWord(state, q.word);
      res.title = `\u2717 Kurang tepat`;
      res.message = `${q.word} = ${q.meaning}\n${exLine}\n\nDiulang hari ini (SRS Lv 0).`;
    }
    res.addAction(i < questions.length - 1 ? "Lanjut \u2192" : "Lihat Skor");
    await res.presentAlert();
  }

  const done = new Alert();
  done.title = `Selesai! Skor ${score}/${questions.length}`;
  done.message = `\uD83D\uDD25 Streak: ${state.streak} hari\nTotal hafal (SRS Lv1+): ${countMastered(state)} kata`;
  done.addAction("OK");
  await done.presentAlert();
}

async function runFlashcardMode(state) {
  const info = getCurrentWordInfo(state);
  const cards = info.deck.filter((v) => !state.todayDone.includes(v.word));
  const list = cards.length ? cards : info.deck;

  for (let i = 0; i < list.length; i++) {
    const c = list[i];
    const front = new Alert();
    front.title = `Flashcard ${i + 1}/${list.length}`;
    front.message = `${c.word}\n/${c.phonetic}/ \u00B7 ${c.pos} [${c.level}]`;
    front.addAction("Lihat Arti");
    front.addCancelAction("Tutup");
    const step1 = await front.presentAlert();
    if (step1 === -1) break;

    const back = new Alert();
    back.title = `${c.word} = ${c.meaning}`;
    const fcEx = c.exampleId ? `"${c.example}"\n\u21B3 ${c.exampleId}` : `"${c.example}"`;
    back.message = `${fcEx}\n\nSRS saat ini: Lv ${getSrsBox(state, c.word)}`;
    back.addAction("\u2713 Sudah Hafal (Naik SRS)");
    back.addAction("\u21BA Masih Lupa (Ulang Hari Ini)");
    back.addCancelAction("Tutup");
    const step2 = await back.presentAlert();
    if (step2 === -1) break;
    if (step2 === 0) promoteWord(state, c.word);
    else demoteWord(state, c.word);
  }
}

async function addCustomWord(state) {
  const a = new Alert();
  a.title = "Tambah Kosakata Sendiri";
  a.message = "Kata custom langsung masuk ke deck & widget kamu.";
  a.addTextField("Kata Inggris (cth: resilience)", "");
  a.addTextField("Arti Indonesia (cth: ketangguhan)", "");
  a.addTextField("Cara baca (opsional, cth: riziliens)", "");
  a.addTextField("Contoh kalimat Inggris (opsional)", "");
  a.addTextField("Terjemahan contoh kalimat (opsional)", "");
  a.addAction("Simpan");
  a.addCancelAction("Batal");

  const idx = await a.presentAlert();
  if (idx === -1) return;

  const word = a.textFieldValue(0).trim();
  const meaning = a.textFieldValue(1).trim();
  const phonetic = a.textFieldValue(2).trim() || word.toLowerCase();
  const example = a.textFieldValue(3).trim() || `I learned the word "${word}" today.`;
  const exampleId = a.textFieldValue(4).trim() || `Aku belajar kata "${word}" hari ini.`;
  if (!word || !meaning) return;

  state.customVocab.unshift([word, phonetic, "custom", meaning, example, "custom", "B1", exampleId]);
  if (!state.todayWords.includes(word)) {
    state.todayWords.unshift(word);
  }
  saveState(state);

  const ok = new Alert();
  ok.title = "Tersimpan!";
  ok.message = `${word} = ${meaning} sudah masuk deck hari ini.`;
  ok.addAction("OK");
  await ok.presentAlert();
}

async function searchVocab(state) {
  const a = new Alert();
  a.title = "Cari Kosakata";
  a.addTextField("Ketik kata Inggris atau arti Indonesia...", "");
  a.addAction("Cari");
  a.addCancelAction("Batal");
  const idx = await a.presentAlert();
  if (idx === -1) return;

  const q = a.textFieldValue(0).trim().toLowerCase();
  if (!q) return;
  const matches = getAllVocab(state)
    .filter((v) => v.word.toLowerCase().includes(q) || v.meaning.toLowerCase().includes(q))
    .slice(0, 12);

  const res = new Alert();
  res.title = `Hasil "${q}" (${matches.length})`;
  if (!matches.length) {
    res.message = "Tidak ditemukan. Kamu bisa menambahkannya lewat menu Tambah Kata Sendiri.";
  } else {
    res.message = matches
      .map((v) => `\u2022 ${v.word} (/${v.phonetic}/) = ${v.meaning} [${v.level}]`)
      .join("\n");
  }
  res.addAction("OK");
  await res.presentAlert();
}

async function pickTopics(state) {
  const keys = Object.keys(TOPICS).filter((k) => k !== "custom");
  while (true) {
    const a = new Alert();
    a.title = "Toggle Topik (tap aktif/nonaktif)";
    keys.forEach((k) => {
      const on = state.topics.includes(k);
      a.addAction(`${on ? "\u2713" : "\u25CB"} ${TOPICS[k]}`);
    });
    a.addCancelAction("Simpan");
    const idx = await a.presentSheet();
    if (idx === -1) break;
    const key = keys[idx];
    if (state.topics.includes(key)) {
      if (state.topics.length > 1) {
        state.topics = state.topics.filter((t) => t !== key);
      }
    } else {
      state.topics.push(key);
    }
  }
  buildDailyDeck(state, true);
}

async function showMenu(state, requestPreview) {
  while (true) {
    const totalWords = getAllVocab(state).length;
    const mastered = countMastered(state);
    const acc = state.quizTotal ? Math.round((state.quizCorrectTotal / state.quizTotal) * 100) : 0;

    const a = new Alert();
    a.title = "Menu & Pengaturan";
    a.message =
      `\uD83D\uDD25 Streak: ${state.streak} hari \u00B7 Hafal: ${mastered}/${totalWords} \u00B7 Kuis: ${acc}%\n` +
      `Topik: ${state.topics.map((t) => TOPICS[t]).join(", ")}\n` +
      `Level: ${LEVEL_GROUPS[state.levelGroup].label}\n` +
      `Target: ${state.dailyGoal}/hari \u00B7 Rotasi: ${state.intervalMin} mnt \u00B7 Tema: ${state.theme}`;

    a.addAction("\uD83C\uDCCF Mode Flashcard");
    a.addAction("\u2795 Tambah Kosakata Sendiri");
    a.addAction("\uD83D\uDD0D Cari Kosakata");
    a.addAction("\uD83D\uDC41 Preview Widget (Medium)");
    a.addAction("\uD83D\uDCDA Pilih Topik");
    a.addAction("\uD83C\uDFAF Pilih Level (A1-C1)");
    a.addAction("\uD83D\uDD22 Target Kata / Hari (5/10/15/20)");
    a.addAction("\u23F1 Interval Ganti Kata");
    a.addAction("\uD83C\uDFA8 Tema Widget (Terminal / Sticky / Gradient / Flashcard)");
    a.addAction("\uD83D\uDD00 Acak Ulang Deck Hari Ini");
    a.addDestructiveAction("Reset Progres SRS");
    a.addCancelAction("Kembali");

    const choice = await a.presentSheet();
    if (choice === -1) break;

    if (choice === 0) {
      await runFlashcardMode(state);
    } else if (choice === 1) {
      await addCustomWord(state);
    } else if (choice === 2) {
      await searchVocab(state);
    } else if (choice === 3) {
      requestPreview();
      break;
    } else if (choice === 4) {
      await pickTopics(state);
    } else if (choice === 5) {
      const la = new Alert();
      la.title = "Pilih Level Bahasa Inggris";
      const keys = Object.keys(LEVEL_GROUPS);
      keys.forEach((k) => la.addAction(LEVEL_GROUPS[k].label));
      la.addCancelAction("Batal");
      const li = await la.presentSheet();
      if (li >= 0) {
        state.levelGroup = keys[li];
        buildDailyDeck(state, true);
      }
    } else if (choice === 6) {
      const ga = new Alert();
      ga.title = "Berapa kata per hari?";
      const opts = [5, 10, 15, 20];
      opts.forEach((n) => ga.addAction(`${n} kata / hari`));
      ga.addCancelAction("Batal");
      const gi = await ga.presentSheet();
      if (gi >= 0) {
        state.dailyGoal = opts[gi];
        buildDailyDeck(state, true);
      }
    } else if (choice === 7) {
      const ia = new Alert();
      ia.title = "Interval Ganti Kata";
      ia.message = "iOS membatasi refresh otomatis widget ~5-15 mnt. Pilih 1 menit untuk rotasi tercepat.";
      const opts = [1, 5, 10, 15, 30, 60];
      opts.forEach((m) => ia.addAction(m === 1 ? "Continuous (~1 menit)" : `${m} menit`));
      ia.addCancelAction("Batal");
      const ii = await ia.presentSheet();
      if (ii >= 0) {
        state.intervalMin = opts[ii];
        saveState(state);
      }
    } else if (choice === 8) {
      const ta = new Alert();
      ta.title = "Pilih Tema Widget";
      const opts = ["terminal", "sticky", "gradient", "flashcard"];
      ta.addAction("Terminal (vibes kode)");
      ta.addAction("Sticky Note (catatan kuning)");
      ta.addAction("Gradient (ungu-pink)");
      ta.addAction("Flashcard (hijau gelap)");
      ta.addCancelAction("Batal");
      const ti = await ta.presentSheet();
      if (ti >= 0) {
        state.theme = opts[ti];
        saveState(state);
      }
    } else if (choice === 9) {
      buildDailyDeck(state, true);
    } else if (choice === 10) {
      const confirm = new Alert();
      confirm.title = "Reset semua progres SRS?";
      confirm.message = "Kata custom kamu tetap aman.";
      confirm.addDestructiveAction("Ya, Reset");
      confirm.addCancelAction("Batal");
      if ((await confirm.presentAlert()) === 0) {
        state.srs = {};
        state.todayDone = [];
        state.streak = 0;
        state.quizCorrectTotal = 0;
        state.quizTotal = 0;
        buildDailyDeck(state, true);
      }
    }
  }
}

async function presentApp(state) {
  let previewRequested = false;
  const table = new UITable();
  table.showSeparators = true;

  function render() {
    table.removeAllRows();
    const info = getCurrentWordInfo(state);
    const e = info.entry;
    const doneSet = new Set(state.todayDone);

    // Hero card
    const hero = new UITableRow();
    hero.isHeader = true;
    hero.height = 110;
    const heroEx = e.exampleId ? `"${e.example}"\n\u21B3 ${e.exampleId}` : `"${e.example}"`;
    const hCell = hero.addText(
      `> ${e.word}  [${e.level} \u00B7 SRS Lv${info.box}]`,
      `/${e.phonetic}/ (${e.pos}) = ${e.meaning}\n${heroEx}`
    );
    hCell.titleFont = new Font("Menlo-Bold", 17);
    hCell.subtitleFont = Font.systemFont(13);
    table.addRow(hero);

    // Quick actions row
    const actRow = new UITableRow();
    actRow.height = 50;

    const btnKnown = actRow.addButton(doneSet.has(e.word) ? "\u21BA Ulangi" : "\u2713 Hafal");
    btnKnown.dismissOnTap = false;
    btnKnown.onTap = () => {
      if (doneSet.has(e.word)) {
        demoteWord(state, e.word);
      } else {
        promoteWord(state, e.word);
      }
      render();
      table.reload();
    };

    const btnNext = actRow.addButton("\u2192 Next");
    btnNext.dismissOnTap = false;
    btnNext.onTap = () => {
      state.manualOffset = (state.manualOffset || 0) + 1;
      saveState(state);
      render();
      table.reload();
    };

    const btnQuiz = actRow.addButton("\u26A1 Kuis");
    btnQuiz.dismissOnTap = false;
    btnQuiz.onTap = async () => {
      await runQuizMode(state);
      render();
      table.reload();
    };

    const btnMenu = actRow.addButton("\u2699 Menu");
    btnMenu.dismissOnTap = false;
    btnMenu.onTap = async () => {
      await showMenu(state, () => {
        previewRequested = true;
      });
      if (previewRequested) {
        const tip = new Alert();
        tip.title = "Preview Siap";
        tip.message = "Tap tombol X di kiri atas untuk langsung melihat preview widget.";
        tip.addAction("OK");
        await tip.presentAlert();
      }
      render();
      table.reload();
    };

    table.addRow(actRow);

    // 1-tap Widget Preview row
    const prevRow = new UITableRow();
    prevRow.height = 44;
    prevRow.dismissOnSelect = true;
    prevRow.onSelect = () => {
      previewRequested = true;
    };
    const pCell = prevRow.addText(
      `Preview Widget (${state.theme}) \u2014 Tap untuk lihat kartu`
    );
    pCell.titleFont = Font.semiboldSystemFont(13);
    pCell.titleColor = new Color("#4ade80");
    table.addRow(prevRow);

    // Section header
    const sec = new UITableRow();
    sec.isHeader = true;
    const streakLabel = info.streak > 0 ? ` \u00B7 \uD83D\uDD25${info.streak} hari` : "";
    sec.addText(
      `Deck Hari Ini (${info.doneCount}/${info.totalCount}${streakLabel}) \u2014 Tap kata untuk tandai SRS`
    );
    table.addRow(sec);

    // Today's words list
    for (const item of info.deck) {
      const isDone = doneSet.has(item.word);
      const box = getSrsBox(state, item.word);
      const row = new UITableRow();
      row.height = 70;
      row.dismissOnSelect = false;
      row.onSelect = () => {
        if (isDone) demoteWord(state, item.word);
        else promoteWord(state, item.word);
        render();
        table.reload();
      };
      const subText = item.exampleId
        ? `${item.meaning} \u2014 ${item.example} (${item.exampleId})`
        : `${item.meaning} \u2014 ${item.example}`;
      const cell = row.addText(
        `${isDone ? "\u2713" : "\u25CB"} ${item.word}  /${item.phonetic}/  [${item.level} \u00B7 Lv${box}]`,
        subText
      );
      cell.titleFont = Font.semiboldSystemFont(15);
      cell.subtitleFont = Font.systemFont(12);
      if (isDone) {
        cell.titleColor = new Color("#16a34a");
      }
      table.addRow(row);
    }
  }

  render();
  await table.present(false);

  if (previewRequested) {
    const w = createWidget(state);
    await w.presentLarge();
  }
}

// ==================== Entry Point ====================
async function main() {
  const state = loadState();
  const shortcutArg = String(args.shortcutParameter || "").trim().toLowerCase();

  // Apple Shortcuts Automation support
  if (config.runsWithSiri || shortcutArg === "shortcut" || shortcutArg === "speak") {
    state.manualOffset = (state.manualOffset || 0) + 1;
    saveState(state);
    const info = getCurrentWordInfo(state);
    const e = info.entry;
    if (shortcutArg === "speak") {
      Script.setShortcutOutput(e.word);
    } else {
      Script.setShortcutOutput(
        `${e.word} (/${e.phonetic}/) = ${e.meaning}\n"${e.example}"${e.exampleId ? `\n\u21B3 ${e.exampleId}` : ""}`
      );
    }
    Script.complete();
    return;
  }

  if (config.runsInWidget) {
    const widget = createWidget(state);
    Script.setWidget(widget);
    Script.complete();
    return;
  }

  // Handle direct button taps from Home Screen Medium/Large widget
  const q = args.queryParameters || {};
  const action = String(q.action || "").trim().toLowerCase();
  if (action === "known") {
    const targetWord = q.word ? decodeURIComponent(String(q.word)) : getCurrentWordInfo(state).entry.word;
    promoteWord(state, targetWord);
    Script.setWidget(createWidget(state));
    await presentApp(state);
  } else if (action === "next") {
    state.manualOffset = (state.manualOffset || 0) + 1;
    saveState(state);
    Script.setWidget(createWidget(state));
    await presentApp(state);
  } else if (action === "quiz") {
    await runQuizMode(state);
    Script.setWidget(createWidget(state));
  } else if (action === "menu") {
    let wantPreview = false;
    await showMenu(state, () => {
      wantPreview = true;
    });
    Script.setWidget(createWidget(state));
    if (wantPreview) {
      await createWidget(state).presentLarge();
    }
  } else {
    await presentApp(state);
    Script.setWidget(createWidget(state));
  }
  Script.complete();
}

main();
