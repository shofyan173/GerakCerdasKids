# GerakCerdas Kids

Aplikasi edukasi anak berbasis gerakan tubuh untuk Android dan Android TV.

## Target
- Aplikasi Controller untuk HP Android: kamera, deteksi pose, kontrol orang tua.
- Aplikasi Player untuk Android TV: katalog permainan dan layar permainan.
- 30 aktivitas edukasi dalam bahasa Indonesia.
- Mode lokal/offline untuk permainan; koneksi HP-TV melalui Wi-Fi lokal.
- Progres tersimpan secara lokal.

## Status
Pembangunan awal. APK belum dinyatakan siap sebelum GitHub Actions berhasil dan pengujian perangkat dilakukan. Rincian spesifikasi 30 gameplay ada di [docs/30-GAME-PLAN.md](docs/30-GAME-PLAN.md).

## Persyaratan Controller HP
- Layar HP tetap menyala selama sesi bermain.
- Kamera depan memilih sudut pandang terlebar yang tersedia (ultra-wide jika didukung), dengan pilihan lensa biasa/wide bila tersedia dan fallback ke kamera depan standar.
- Deteksi pose seluruh tubuh secara real-time dengan indikator visual tubuh terdeteksi, gerakan yang dikenali, dan status koneksi/pengiriman perintah ke TV.
- Gerakan tubuh harus menjadi mekanik utama permainan; tombol bukan pengganti gameplay.

## Modul
- `controller`: aplikasi HP Android.
- `tvplayer`: aplikasi Android TV.
- `shared`: katalog permainan dan protokol komunikasi.

## Build
Buka proyek ini di Android Studio atau jalankan:
```bash
./gradlew :controller:assembleDebug :tvplayer:assembleDebug
```

APK akan berada di:
- `controller/build/outputs/apk/debug/controller-debug.apk`
- `tvplayer/build/outputs/apk/debug/tvplayer-debug.apk`

## Koneksi
TV menjalankan penerima TCP lokal pada port 47831. Controller memasukkan alamat IP TV yang terlihat pada layar TV. Kedua perangkat harus berada pada jaringan Wi-Fi lokal yang sama.

## Catatan kompatibilitas
Deteksi pose memakai Google ML Kit Pose Detection. Kamera harus mendapat izin dan pencahayaan cukup. Dukungan TV dan jaringan bergantung pada perangkat serta konfigurasi router.
