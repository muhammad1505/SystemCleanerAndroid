# AGENTS.md — SystemCleanerAndroid

Instruksi ini berlaku untuk semua agent yang bekerja di repo ini. Baca juga
`README.md`, `app/build.gradle.kts`, dan `.github/workflows/build.yml` sebelum
mengubah kode.

## 1. Lingkungan kerja

- Repo: `/sdcard/code/SystemCleanerAndroid`, branch utama `main`.
- Remote: `git@github.com:muhammad1505/SystemCleanerAndroid.git` (publik).
- Android single-module `:app`, package/namespace `com.example.systemcleaner`.
- JDK 17, compileSdk/targetSdk 35, minSdk 23.
- Gradle wrapper 8.13, AGP 8.9.1, Kotlin 2.0.21, Jetpack Compose (BOM 2025.02.00).
- Versi aplikasi ada di `app/build.gradle.kts` (`versionCode` dan `versionName`).
- Changelog pengguna bersumber dari `README.md` (heading `## Rilis <versi>`).
- Workflow CI/release: `.github/workflows/build.yml`.
- Alat yang tersedia: `git`, `gh`, `curl`. File sementara gunakan `/tmp/opencode`.
- **Jangan menjalankan Gradle, build, atau test secara lokal** kecuali diminta
  eksplisit. Validasi hanya lewat GitHub Actions.
- Jangan menyentuh atau menghapus perubahan pengguna yang tidak terkait.
- Jangan commit `local.properties`, `*.jks`, `*.keystore`,
  `keystore.properties`, `build/`, `.gradle/`, `app/build/`, atau file secret.
- Jangan pernah menampilkan isi secret di log atau jawaban.

## 2. Alur kerja

1. Baca file terkait, `git status`, dan `git log -5`.
2. Buat perubahan sekecil mungkin. Ikuti arsitektur, nama, dan gaya yang sudah
   ada. Jangan refactor di luar kebutuhan.
3. Cek statis: `git diff --check`, cari `TODO`/placeholder, dan pastikan tidak
   ada file yang tidak sengaja ikut berubah.
4. Commit dengan pesan bahasa Indonesia yang ringkas. Commit rilis memakai
   format `Rilis <versi>: <ringkasan>`.
5. Push ke `main`, lalu tunggu CI (`testDebugUnitTest assembleDebug`) hijau.
6. Jangan membuat tag sebelum CI di commit yang sama hijau dan sebelum ambang
   rilis di bagian 3 terpenuhi.
7. Baru buat tag `v<versi>` dan push tag.
8. Tunggu job release hijau. Unduh dan verifikasi artefak.
9. Minta pengguna menguji di perangkat. Jangan klaim "sudah dites" jika belum.

## 3. Versi dan changelog

- Jangan merilis setiap perbaikan kecil. Kumpulkan minimal 5 perbaikan sejak
  rilis terakhir; rilis hanya setelah ambang itu tercapai atau pengguna meminta
  rilis secara eksplisit.
- Selama ambang belum tercapai, jangan menaikkan `versionCode`/`versionName`,
  menambah heading `## Rilis <versi>`, atau membuat tag.
- Satu rilis = satu versi. `versionCode` selalu naik dan tidak pernah dipakai
  ulang.
- Rilis stabil menaikkan patch satu langkah (misalnya `1.0.0` → `1.0.1`).
  Rilis beta memakai suffix `-beta.N` (misalnya `1.0.0-beta.1`,
  `1.0.0-beta.2`) dan ditandai `--prerelease` di GitHub.
- Jangan memakai suffix `-fix`, `-patch`, atau tanggal.
- Jangan lompat ke minor/major (misalnya `2.0.x`) tanpa persetujuan eksplisit.
- `versionName` harus sama persis dengan tag tanpa prefix `v` dan heading
  changelog.
- Setiap rilis wajib punya heading persis `## Rilis <versi>` di `README.md`.
- Catatan rilis memakai bahasa Indonesia, menjelaskan dampak ke pengguna, bukan
  detail internal. Jangan menulis ulang catatan rilis lama; hanya boleh
  merapikan urutan atau typo.
- Section rilis disimpan urut naik; rilis terbaru berada di akhir file.
- Ringkasan perubahan harus jujur: jangan mengklaim fitur yang belum diuji di
  perangkat.

## 4. CI/CD dan signing

- Test + debug build berjalan pada push/PR non-tag.
- Job release berjalan pada tag `v*` atau `workflow_dispatch` dengan input
  `release=true`.
- Guard rilis memeriksa `versionName` == tag == heading README. Jangan
  menonaktifkan guard ini.
- Build release ditandatangani dengan secret:
  - `KEYSTORE_BASE64`
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`
- Backup keystore (JANGAN commit): `/sdcard/code/system-cleaner-signing/`
  (`release.jks`, `release.jks.b64`, `store-password.txt`, `key-alias.txt`,
  `keystore.properties`). Alias `systemcleaner`.
- Artefak rilis: `system-cleaner-${TAG}.apk` dan `SHA256SUMS`.
- Jangan publikasikan APK unsigned. Workflow wajib memverifikasi signature
  dengan `apksigner` sebelum publikasi.
- Verifikasi rilis dengan `sha256sum -c SHA256SUMS`, cek signature, dan catat
  ukuran byte APK.
- Tag push melewati job test, jadi test harus hijau di `main` sebelum tag dibuat.
- Workflow menyimpan 3 rilis terbaru; jangan mengubah kebijakan prune tanpa
  diminta.
- Jika CI gagal: baca log lengkap, perbaiki file terkait saja, push ulang, dan
  ulangi. Jangan menurunkan versi atau menghapus test hanya agar hijau.

## 5. Build release dan ukuran APK

- Release memakai R8: `isMinifyEnabled = true` dan `isShrinkResources = true`.
- Jangan menambahkan aturan keep yang terlalu luas seperti `-keep class **` atau
  keep seluruh package library; library AndroidX/Compose sudah punya consumer
  rules.
- Aturan keep saat ini ada di `app/proguard-rules.pro`: nama enum di
  `com.example.systemcleaner.**` dipertahankan karena dapat disimpan sebagai
  JSON.
- Jika menambah kode yang diakses lewat reflection (Worker, receiver, dsb.),
  tambahkan keep rule spesifik untuk class/constructor tersebut, bukan seluruh
  package.
- `resourceConfigurations` dibatasi ke `in`/`id`. Jangan menambah bahasa baru
  tanpa permintaan.
- Metadata dependensi tidak ditulis ke APK (`dependenciesInfo`).
- Baseline v1.0.0-beta.1: APK signed 842.273 byte. Jika ukuran melonjak,
  periksa `classes.dex`, `resources.arsc`, font, dan aset besar sebelum menambah
  dependency baru.
- Jangan mengorbankan kompatibilitas data pengguna demi mengecilkan APK.

## 6. Data, izin, dan keamanan

- Jangan menghapus atau memindahkan file pengguna tanpa aksi eksplisit pengguna
  dan konfirmasi sistem Android (MediaStore/SAF/dialog sistem).
- Jangan mengakses database privat atau chat WhatsApp.
- Tes jaringan hanya boleh berjalan setelah pengguna menyetujui estimasi
  pemakaian kuota; jangan mengirim data pengguna ke server pihak ketiga.
- Aplikasi memakai izin media (`READ_MEDIA_*`/`READ_EXTERNAL_STORAGE`) hanya
  untuk membaca metadata media yang dapat diakses; minta izin saat fitur
  dibutuhkan, bukan saat startup.
- Jika menambah penyimpanan lokal (SharedPreferences/DataStore/JSON), jaga
  kompatibilitas data lama dan tulis migrasi + unit test jika format berubah.

## 7. Desain UI/UX

- Referensi desain: Figma "System Cleaner — Android UI"
  (`https://www.figma.com/design/fZb9yOEOovTIak1bvQ7dtJ/System-Cleaner-%E2%80%94-Android-UI`).
- Gaya: premium dark UI siap produksi. Palet utama:
  - Background `#090D12`, surface/card `#111B20`, surface elevasi `#162329`,
    border halus `#1E2E34`
  - Aksen mint `#61EBBC`, teks utama `#F4F7F5`, teks sekunder `#8FA3A8`
  - Aksen pendukung: biru `#58A6FF`, amber `#F2B45C`, merah `#FF6B6B`
- Tipografi: Plus Jakarta Sans (400/500/600/700/800) di
  `app/src/main/res/font`. Gunakan `SystemCleanerTheme` (`ui/theme/Theme.kt`),
  jangan hardcode warna/font di layar baru.
- Bentuk: kartu radius 20–24dp, tombol radius 16dp, chip pill; spasi layar
  18–20dp; kartu memakai border 1dp tipis, hindari bayangan berat.
- Semua layar memakai edge-to-edge gelap, status/navigation bar transparan,
  bottom navigation 4 tab (Beranda, Bersihkan, Perkakas, Perangkat), dan
  sub-layar dengan tombol kembali.
- Launcher icon adaptive (`mipmap-anydpi-v26/ic_launcher.xml`) + fallback PNG
  legacy; splash memakai `androidx.core:core-splashscreen` dengan tema
  `Theme.SystemCleaner.Splash`.
- Ikon UI memakai Material Icons; jangan menambah aset gambar besar tanpa
  kebutuhan.
- Konten harus jujur: jangan menampilkan data palsu seolah hasil pemindaian
  nyata. Jika fitur masih kerangka, jelaskan di UI dan README.

## 8. Gaya komunikasi

- Bahasa Indonesia, ringkas, langsung ke hasil.
- Laporkan: apa yang berubah, bukti CI (run ID/status), hash dan ukuran APK,
  serta hal yang perlu dites.
- Jangan mengklaim sukses tanpa bukti CI. Jika belum bisa diverifikasi,
  katakan terus terang.
- Jika ada keputusan desain yang berisiko, jelaskan pilihan dan konsekuensinya
  sebelum menerapkannya.

## 9. Checklist rilis

- [ ] Ambang rilis terpenuhi (minimal 5 perbaikan) atau pengguna meminta rilis.
- [ ] Perubahan sesuai permintaan, tanpa regresi yang diketahui.
- [ ] `git diff --check` bersih.
- [ ] Tidak ada secret atau artefak build yang ikut ter-commit.
- [ ] `versionCode` dan `versionName` dinaikkan.
- [ ] Heading `## Rilis <versi>` ada di `README.md` dan urutannya benar.
- [ ] Unit test CI hijau di `main`.
- [ ] Tag `v<versi>` dibuat dan job release hijau.
- [ ] APK dan `SHA256SUMS` tersedia; hash cocok; ukuran dilaporkan.
- [ ] Pengguna diberi checklist tes perangkat.

## 10. Perintah referensi

```bash
# Cek perubahan
git status
git diff --check

# Push dan tunggu test
git push origin main
gh run list --workflow=CI --branch=main --limit 3
gh run watch <run-id> --exit-status

# Rilis
git tag -a v<versi> -m "Rilis <versi>: <ringkasan>"
git push origin v<versi>

# Verifikasi rilis
gh release view v<versi> --json tagName,isPrerelease,assets
sha256sum -c SHA256SUMS
```
