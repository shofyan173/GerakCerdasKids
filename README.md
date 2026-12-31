# GerakCerdas Kids

Aplikasi edukasi anak berbasis gerakan tubuh untuk Android dan Android TV.

## Target
- Aplikasi Controller untuk HP Android: kamera, deteksi pose, kontrol orang tua.
- Aplikasi Player untuk Android TV: katalog permainan dan layar permainan.
- 30 aktivitas edukasi dalam bahasa Indonesia.
- Mode lokal/offline untuk permainan; koneksi HP-TV melalui Wi-Fi lokal.
- Progres tersimpan secara lokal.

## Status
Pembangunan awal. APK belum dinyatakan siap sebelum GitHub Actions berhasil dan pengujian perangkat dilakukan.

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
