# System Cleaner — Android Studio Project

Starter project aplikasi Android **System Cleaner** menggunakan Kotlin dan Jetpack Compose.

## Fitur UI yang sudah disiapkan
- Dashboard
- Pembersih penyimpanan
- WhatsApp Cleaner
- RAM Booster / monitor memori
- Tes jaringan
- Monitor perangkat
- Pengelola aplikasi

## Cara membuka
1. Ekstrak ZIP.
2. Buka Android Studio.
3. Pilih **Open** lalu pilih folder `SystemCleanerAndroid`.
4. Tunggu Gradle Sync selesai.
5. Jalankan pada emulator atau perangkat Android.

## Konfigurasi
- Package: `com.example.systemcleaner`
- Minimum Android: API 23 (Android 6.0)
- Compile/Target SDK: 35
- Bahasa: Kotlin
- UI: Jetpack Compose

## Status implementasi
Ini adalah **starter project UI**, bukan APK final. Tombol fitur saat ini menampilkan status kerangka. Integrasi pemindaian MediaStore/SAF, pengelolaan izin runtime, tes jaringan sungguhan, statistik perangkat, serta daftar aplikasi masih perlu diimplementasikan dan diuji pada perangkat.

## Catatan keamanan dan batasan Android
- RAM dikelola Android; aplikasi biasa tidak dapat menjamin “menambah RAM” dengan membunuh proses lain.
- WhatsApp Cleaner hanya boleh menghapus media yang dapat diakses melalui MediaStore/SAF setelah pengguna meninjau dan mengonfirmasi.
- Jangan mengakses atau mengubah database privat/chat WhatsApp.
- Penghapusan aplikasi harus melalui dialog/halaman sistem Android.
- Tes jaringan dapat memakai kuota; tampilkan persetujuan dan estimasi penggunaan data.
- Akses suhu baterai dan sensor perangkat bergantung pada API dan model perangkat.

## Rilis 1.0.0-beta.1

Rilis beta pertama System Cleaner untuk uji coba di perangkat.

- Kerangka UI Jetpack Compose untuk Beranda, Pembersih Penyimpanan, WhatsApp Cleaner, RAM Booster, Tes Jaringan, Monitor Perangkat, dan Pengelola Aplikasi.
- Tombol fitur masih berupa kerangka; pemindaian media, informasi perangkat, dan tes jaringan sungguhan belum diimplementasikan.
- APK rilis ditandatangani dan dipublikasikan sebagai pre-release beta.
