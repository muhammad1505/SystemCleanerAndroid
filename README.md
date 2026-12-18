# System Cleaner — Android

Aplikasi Android **System Cleaner** dengan UI premium dark dan aksen mint.
Dibangun dengan Kotlin, Jetpack Compose, Material 3, dan Plus Jakarta Sans.

## Fitur

- **Kesehatan Perangkat** — skor kondisi dihitung dari penyimpanan, memori,
  baterai, dan koneksi; tombol **Optimalkan Sekarang** menjalankan pemeliharaan
  nyata (bersihkan cache sementara System Cleaner, hapus folder kosong di folder
  yang sudah diizinkan, hapus cache aplikasi lain lewat Setelan bila layanan
  aksesibilitas aktif, minta sistem menghentikan proses latar, ukur ulang)
  dengan progres dan hasil terukur.
- **Penyimpanan** — ruang tersedia/terpakai real-time, kategori media dari
  MediaStore setelah izin diberikan, akses ke pengaturan penyimpanan sistem,
  serta bagian **Cache Aplikasi** opsional dengan Akses Penggunaan untuk membaca
  ukuran cache aplikasi lain. Ada layanan aksesibilitas opsional **Hapus cache
  otomatis**: setelah diaktifkan, tombol **Hapus cache N aplikasi** membuka
  halaman Setelan tiap aplikasi lalu menekan tombol "Hapus cache" di layar
  Setelan. Ketuk baris aplikasi untuk membuka Setelan aplikasi secara manual.
- **Pembersih Folder Kosong** — pilih folder lewat pemilih dokumen Android
  (SAF); System Cleaner memindai subfolder yang benar-benar kosong, menampilkan
  jumlah dan contohnya, lalu menghapusnya setelah konfirmasi. Folder yang
  diizinkan juga ikut dibersihkan saat optimasi dan pemeliharaan otomatis.
- **Pembersih WhatsApp** — menampilkan pratinjau/cover foto, video, audio,
  dokumen, dan stiker WhatsApp lengkap dengan nama file, ukuran, dan tanggal;
  pilih media lalu hapus melalui dialog konfirmasi sistem Android (Android 11+).
  Database/chat WhatsApp tidak pernah diakses.
- **Pengoptimal Memori** — RAM tersedia/terpakai; tombol optimalkan meminta
  sistem menghentikan proses latar aplikasi dan membersihkan cache sementara
  dengan progres serta pengukuran ulang RAM (bukan angka palsu).
- **Tes Jaringan** — status koneksi; memilih server Speedtest (Ookla) terdekat
  lewat direktori server publik, menguji unduh/unggah multi-koneksi, ping, dan
  jitter dengan progres real-time (persentase, byte, kecepatan berjalan) serta
  info server. Jika server tidak terjangkau, otomatis beralih ke server
  cadangan Cloudflare. Konfirmasi pemakaian kuota ditampilkan sebelum tes
  (hingga sekitar 65 MB per tes: unduh maks. 50 MB, unggah maks. 15 MB).
- **Monitor Perangkat** — memori, baterai, suhu, uptime, grafik suhu langsung,
  dan detail perangkat.
- **Perawatan Baterai** — tingkat pengisian, kesehatan, suhu, tegangan, dan
  akses pengaturan hemat daya.
- **Pengelola Aplikasi** — daftar aplikasi terpasang lengkap dengan ikon asli
  dan pencarian; ketuk baris untuk membuka aplikasi, tekan ikon hapus untuk
  uninstal satu aplikasi, atau tekan **Pilih** untuk menandai beberapa aplikasi
  pengguna lalu menghapusnya berurutan. Setiap uninstal tetap memakai dialog
  konfirmasi sistem Android dan hasilnya diverifikasi ulang; aplikasi sistem
  tidak dapat diuninstal.
- **Pengaturan Otomatis** — jadwal berkala (WorkManager, sekitar tiap 15 menit
  saat perangkat aktif dan baterai tidak lemah) untuk membersihkan cache
  sementara System Cleaner, menghapus folder kosong di folder yang diizinkan,
  dan meminta sistem mengoptimalkan proses latar, plus tombol pemeliharaan
  manual dan riwayat hasil terakhir.
- **Perkakas & Privasi** — akses cepat ke semua alat dan informasi privasi.

## Desain

- Referensi: Figma **System Cleaner — Android UI**
  (https://www.figma.com/design/fZb9yOEOovTIak1bvQ7dtJ/System-Cleaner-%E2%80%94-Android-UI).
- Palet: latar `#090D12`, kartu `#111B20`, mint `#61EBBC`, biru `#58A6FF`,
  amber `#F2B45C`.
- Launcher icon adaptive + fallback PNG legacy, splash screen memakai
  `androidx.core:core-splashscreen`.
- Edge-to-edge gelap dengan bottom navigation empat tab: Beranda, Bersihkan,
  Perkakas, Perangkat.

## Konfigurasi

- Package: `com.example.systemcleaner`
- Minimum Android: API 23 (Android 6.0)
- Compile/Target SDK: 35
- JDK: 17
- Bahasa: Kotlin
- UI: Jetpack Compose + Material 3

## Build dan rilis

Build dan pengujian divalidasi melalui GitHub Actions
(`.github/workflows/build.yml`), bukan build lokal.

- Push/PR non-tag: job test menjalankan `testDebugUnitTest assembleDebug`.
- Tag `v<versi>`: job release membangun APK bertanda tangan, memverifikasi
  signature dengan `apksigner`, lalu mempublikasikan
  `system-cleaner-${TAG}.apk` dan `SHA256SUMS` (pre-release bila tag memuat
  suffix beta).
- Secret yang dibutuhkan: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`,
  `KEY_ALIAS`, `KEY_PASSWORD`.
- Backup keystore berada di luar repo (`/sdcard/code/system-cleaner-signing/`).
  Jangan commit atau bagikan isinya.

## Catatan keamanan dan batasan Android

- System Cleaner tidak menghapus file otomatis. Setiap penghapusan memerlukan
  aksi pengguna dan konfirmasi sistem Android.
- Akses media (`READ_MEDIA_*`/`READ_EXTERNAL_STORAGE`) diminta saat fitur
  pembersih media dibuka, bukan saat startup.
- Tes jaringan memakai kuota internet, menghubungi direktori server publik
  Speedtest (Ookla) dan/atau Cloudflare tanpa mengirim data identitas pengguna,
  serta selalu meminta persetujuan pengguna sebelum berjalan. Ini bukan SDK
  resmi berlisensi Ookla; jika server Speedtest tidak terjangkau, tes memakai
  server cadangan Cloudflare.
- Database privat/chat WhatsApp tidak pernah diakses.
- Penghapusan massal media dengan dialog sistem membutuhkan Android 11+.
- Data baterai dan suhu bergantung pada API dan model perangkat.
- Pembersih otomatis hanya menghapus cache sementara milik System Cleaner dan
  subfolder kosong di folder yang diizinkan lewat pemilih dokumen Android;
  media dan chat pengguna tidak pernah dihapus tanpa aksi dan konfirmasi.
- Android membatasi aplikasi biasa agar tidak menghapus cache aplikasi lain
  secara langsung. Untuk membaca ukuran cache aplikasi lain (API 26+), System
  Cleaner memakai izin opsional **Akses Penggunaan**. Untuk menghapusnya, ada
  layanan aksesibilitas opsional **Hapus cache otomatis**: layanan ini membuka
  halaman Setelan tiap aplikasi lalu menekan tombol "Hapus cache" di layar
  Setelan. System Cleaner tidak menghapus folder data aplikasi lain secara
  langsung dan tidak mengirim isi layar ke mana pun. Layanan hanya berjalan
  setelah pengguna mengaktifkannya di Setelan aksesibilitas dan menekan tombol
  hapus cache; di Android 13+ APK sideload perlu mengizinkan "Setelan terbatas"
  dulu. Fitur ini bersifat eksperimental: label dan tampilan Setelan berbeda
  antar merek, jadi pembersihan otomatis bisa gagal di sebagian perangkat.
  Bila gagal, aplikasi menampilkan alasan kegagalan di layar Penyimpanan.
  Layanan juga harus tersambung (terdaftar di Setelan aksesibilitas belum tentu
  tersambung); bila belum, matikan lalu nyalakan lagi layanannya. Google Play
  Protect dapat memblokir pemasangan APK sideload yang memakai layanan
  aksesibilitas; ini peringatan keamanan sistem dan aplikasi tidak mencoba
  melewatinya. Tanpa izin tersebut, ukuran cache aplikasi lain tidak ditampilkan
  dan pembersihan tetap manual lewat Setelan aplikasi.
- Pembersih folder kosong hanya bekerja di dalam folder yang dipilih pengguna
  lewat SAF (tidak pernah menghapus folder akar yang dipilih) dan hanya
  menghapus subfolder yang kosong atau berisi subfolder kosong saja.
- Penghentian proses latar memakai izin normal `KILL_BACKGROUND_PROCESSES`;
  Android dapat menolak atau menunda permintaan tersebut dan hasilnya diukur
  ulang secara nyata.
- Jadwal otomatis memakai WorkManager dengan interval minimum 15 menit dan
  dapat ditunda oleh optimasi baterai perangkat.
- Ikon aplikasi dan pratinjau media dimuat di perangkat, tidak diunggah.

## Rilis 1.0.0-beta.1

Rilis beta pertama System Cleaner untuk uji coba di perangkat.

- Kerangka UI Jetpack Compose untuk Beranda, Pembersih Penyimpanan, WhatsApp Cleaner, RAM Booster, Tes Jaringan, Monitor Perangkat, dan Pengelola Aplikasi.
- Tombol fitur masih berupa kerangka; pemindaian media, informasi perangkat, dan tes jaringan sungguhan belum diimplementasikan.
- APK rilis ditandatangani dan dipublikasikan sebagai pre-release beta.

## Rilis 1.0.0-beta.2

Rilis beta kedua dengan tampilan baru dan fitur yang membaca kondisi perangkat secara nyata.

- Tampilan baru bergaya gelap premium dengan font Plus Jakarta Sans, ikon peluncur adaptif, splash screen, dan navigasi empat tab: Beranda, Bersihkan, Perkakas, Perangkat.
- Beranda menampilkan skor kesehatan perangkat dari ruang penyimpanan, memori, baterai, dan koneksi.
- Penyimpanan menampilkan ruang kosong/terpakai sebenarnya dan kategori media setelah izin akses media diberikan.
- Pembersih WhatsApp menampilkan foto, video, audio, dokumen, dan stiker WhatsApp; penghapusan hanya lewat dialog konfirmasi sistem Android (Android 11+) dan tidak menyentuh database chat.
- Monitor Perangkat menampilkan suhu baterai langsung, uptime, dan grafik sederhana; Perawatan Baterai menampilkan kesehatan, suhu, tegangan, serta akses pengaturan hemat daya.
- Tes Jaringan mengukur kecepatan unduh/unggah, ping, dan jitter setelah kamu menyetujui pemakaian kuota (sekitar 6 MB per tes).
- Pengelola Aplikasi menampilkan daftar aplikasi terpasang dengan pencarian dan membuka info aplikasi di pengaturan sistem.
- Pengoptimal Memori menampilkan RAM tersedia/terpakai dan tips; aplikasi lain tidak dihentikan secara paksa.
- Catatan: angka dan ketersediaan data dapat berbeda tergantung model dan versi Android perangkat. Penghapusan massal media membutuhkan Android 11 ke atas.

## Rilis 1.0.0-beta.3

Rilis beta ketiga yang memperbaiki alur optimasi, pratinjau media, dan menambah otomatisasi.

- Tombol **Optimalkan Sekarang** di Beranda kini menjalankan proses nyata langkah demi langkah dengan progres: memeriksa perangkat, membersihkan cache sementara, meminta sistem menghentikan proses latar, lalu menghitung ulang skor kesehatan. Hasil menampilkan perubahan ruang kosong, RAM, dan skor secara terukur.
- Tombol **Optimalkan memori** kini menjalankan proses nyata dengan progres dan pengukuran ulang RAM, bukan sekadar menampilkan dialog.
- **Tes Jaringan** menampilkan proses secara real-time: tahap ping, unduh, dan unggah, persentase progres, jumlah data, serta kecepatan berjalan sebelum hasil akhir muncul.
- **Pengelola Aplikasi** menampilkan ikon asli setiap aplikasi terpasang, dengan fallback inisial bila ikon gagal dimuat.
- **Pembersih WhatsApp** menampilkan cover/pratinjau foto, video, dan stiker di daftar kategori dan layar pemilihan, lengkap dengan nama file, ukuran, dan tanggal agar lebih mudah memilih file yang akan dihapus.
- **Pengaturan Otomatis** baru dapat dibuka dari ikon gerigi di Beranda atau menu Perkakas: berisi sakelar Pembersih otomatis dan Optimasi RAM otomatis yang dijadwalkan lewat WorkManager sekitar tiap 15 menit saat perangkat aktif dan baterai tidak lemah, tombol pemeliharaan manual dengan progres, serta riwayat hasil terakhir.
- Catatan jujur: pembersih otomatis hanya menghapus cache sementara milik System Cleaner (media dan chat tidak pernah dihapus otomatis). Permintaan penghentian proses latar dapat ditolak atau ditunda oleh Android; hasil yang ditampilkan adalah pengukuran ulang nyata. Jadwal otomatis dapat ditunda oleh optimasi baterai perangkat.

## Rilis 1.0.0-beta.4

Rilis beta keempat yang memperbarui tes jaringan dan aksi pengelola aplikasi.

- **Tes Jaringan** kini memilih server Speedtest (Ookla) terdekat dari direktori server publik, lalu mengukur ping, jitter, kecepatan unduh, dan unggah memakai koneksi multi-jalur agar hasil lebih akurat. Nama server yang dipakai ditampilkan di hasil dan riwayat.
- Jika server Speedtest tidak dapat dijangkau, tes otomatis beralih ke server cadangan Cloudflare dan memberi tahu pengguna.
- Progres tes tetap real-time (tahap, persentase, byte, kecepatan berjalan). Konfirmasi kuota diperbarui: pemakaian hingga sekitar 65 MB per tes (unduh maks. 50 MB, unggah maks. 15 MB).
- **Pengelola Aplikasi**: mengetuk baris aplikasi kini langsung membuka aplikasinya (bukan halaman info sistem). Jika aplikasi tidak memiliki layar pembuka, barulah halaman info sistem dibuka.
- Aplikasi pengguna memiliki tombol hapus yang langsung membuka dialog konfirmasi uninstal sistem Android, lalu daftar aplikasi dimuat ulang setelah selesai. Aplikasi sistem tidak menampilkan tombol uninstal.
- Catatan jujur: tes jaringan memakai direktori dan endpoint publik server Speedtest (Ookla), bukan SDK resmi berlisensi Ookla. Uninstal tetap memerlukan konfirmasi sistem Android; aplikasi sistem tidak dapat diuninstal.

## Rilis 1.0.0-beta.5

Rilis beta kelima yang menambah pembersih folder kosong, ukuran cache aplikasi, dan uninstal massal.

- **Pembersih Folder Kosong** baru: pilih folder lewat pemilih dokumen Android (SAF), lalu System Cleaner memindai subfolder yang benar-benar kosong, menampilkan jumlah dan contohnya, dan menghapusnya setelah kamu setujui. Folder akar yang dipilih tidak pernah dihapus, dan folder yang diizinkan ikut dibersihkan saat optimasi serta pemeliharaan otomatis.
- **Penyimpanan** kini punya bagian **Cache Aplikasi** opsional: dengan izin **Akses Penggunaan**, aplikasi menampilkan ukuran cache aplikasi lain (Android 8 ke atas) dan pintasan ke Setelan aplikasi untuk membersihkannya.
- **Pengelola Aplikasi**: tombol **Pilih** memungkinkan kamu menandai beberapa aplikasi pengguna lalu menghapusnya berurutan. Setiap uninstal tetap memakai dialog konfirmasi sistem Android, hasilnya diperiksa ulang, dan aplikasi sistem tidak bisa diuninstal.
- Tombol **Optimalkan Sekarang** dan pemeliharaan otomatis kini juga menghapus folder kosong di folder yang sudah kamu izinkan.
- Catatan jujur: Android tidak mengizinkan aplikasi biasa menghapus cache aplikasi lain secara langsung. System Cleaner hanya menghapus cache miliknya sendiri; untuk aplikasi lain, ukuran cache hanya ditampilkan setelah izin Akses Penggunaan diberikan dan pembersihannya lewat Setelan aplikasi. Tanpa izin tersebut, ukuran cache aplikasi lain tidak ditampilkan.

## Rilis 1.0.0-beta.6

Rilis beta keenam yang menambah hapus cache aplikasi lain lewat layanan aksesibilitas opsional.

- **Hapus cache otomatis** baru di layar Penyimpanan: setelah izin **Akses Penggunaan** dan layanan aksesibilitas **Hapus cache otomatis** diaktifkan, tombol **Hapus cache N aplikasi** membuka halaman Setelan tiap aplikasi lalu menekan tombol "Hapus cache" secara otomatis. Progres dan hasil per aplikasi ditampilkan apa adanya.
- Tombol **Optimalkan Sekarang** di Beranda kini punya langkah tambahan **Membersihkan cache aplikasi lain** yang berjalan hanya bila izin Akses Penggunaan dan layanan aksesibilitas aktif.
- Layanan hanya berjalan setelah kamu mengaktifkannya di Setelan aksesibilitas dan menekan tombol; isi layar tidak dikirim ke mana pun. Di Android 13+ APK sideload perlu mengizinkan "Setelan terbatas" untuk layanan aksesibilitas.
- Catatan jujur: fitur ini bergantung pada label tombol di layar Setelan yang bisa berbeda antar merek. Di sebagian perangkat pembersihan otomatis bisa gagal dan laporannya akan menunjukkan kegagalan tersebut. Fitur ini belum diuji di semua perangkat.

## Rilis 1.0.0-beta.7

Rilis beta ketujuh yang memperkuat hapus cache aplikasi lain lewat layanan aksesibilitas.

- Pencocokan label tombol Setelan kini lebih fleksibel, termasuk label yang disertai ukuran cache atau variasi penulisan antar merek.
- Tombol yang tidak bisa diklik lewat aksesibilitas kini dicoba lewat ketukan koordinat cadangan, dan halaman Setelan digulir bila tombol belum terlihat.
- Layar Penyimpanan kini membedakan layanan aksesibilitas yang sudah terdaftar dan yang sudah tersambung. Bila belum tersambung, tombol mengarah ke Setelan aksesibilitas dengan petunjuk.
- Jika pembersihan gagal, layar Penyimpanan menampilkan alasan kegagalannya agar mudah dilaporkan.
- Catatan jujur: fitur ini masih eksperimental dan belum diuji di perangkat. Keberhasilan tetap bergantung pada tampilan Setelan tiap merek. Google Play Protect dapat memblokir pemasangan APK sideload yang memakai layanan aksesibilitas; itu peringatan sistem dan aplikasi tidak mencoba melewatinya.
