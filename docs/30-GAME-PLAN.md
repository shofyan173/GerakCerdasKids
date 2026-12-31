# Rencana 30 Game GerakCerdas Kids

Dokumen ini adalah spesifikasi desain gameplay awal. **Game tidak boleh hanya berupa kumpulan tombol, kuis pilihan tombol, atau layar statis.** Setiap permainan wajib mempunyai tujuan, objek/karakter yang bergerak atau berubah, tantangan bertahap, respons langsung terhadap gerakan tubuh dari kamera HP, dan umpan balik skor/kemajuan.

## Standar interaksi wajib

- HP menjadi controller berbasis kamera depan; TV menjadi layar permainan.
- Pilih kamera depan dengan sudut pandang terlebar yang tersedia (ultra-wide bila didukung). Sediakan pilihan kamera biasa/wide jika perangkat menyediakan keduanya; fallback ke kamera depan standar.
- Deteksi pose seluruh tubuh secara real-time. Tampilkan status tubuh terdeteksi, kerangka/indikator pose, gerakan yang dikenali, dan status koneksi/pengiriman perintah ke TV.
- Layar HP harus tetap menyala selama sesi bermain.
- Gerakan inti: geser/condong kiri-kanan, lompat, jongkok, angkat tangan, rentangkan/gerakkan tangan. Gerakan harus punya ambang, cooldown, dan kalibrasi agar tidak mudah salah terpicu.
- Semua game harus playable tanpa mengandalkan tombol sebagai mekanik utama. Tombol hanya boleh untuk menu, jeda, pengaturan, aksesibilitas, atau alternatif bila kamera tidak dapat digunakan.
- Game membaca/berhitung/logika tetap memakai gerakan tubuh untuk memilih, mengambil, menghindari, menyusun, atau mengarahkan objek di arena; bukan sekadar menekan jawaban.
- Game mewarnai/kreativitas memakai gerak tangan/posisi pergelangan yang terlacak untuk menggambar atau memindahkan bentuk. Sentuhan boleh menjadi alternatif, bukan satu-satunya cara.
- Berikan tutorial gerakan singkat, indikator gerakan berhasil, efek visual/audio, skor, progres level, dan tingkat kesulitan sesuai usia.
- Mode lokal/offline untuk gameplay. Koneksi HP-TV harus menampilkan status tersambung/terputus secara jelas.

## 30 rancangan permainan

| No. | Game | Gameplay nyata dan interaksi gerak |
|---:|---|---|
| 1 | Lompat Katak | Katak otomatis bergerak di lintasan; anak melompat untuk melewati batu, menghindari air, dan mengumpulkan serangga. Kecepatan serta jarak rintangan meningkat per level. |
| 2 | Tangkap Buah | Buah jatuh dari beberapa sisi; anak menggeser badan kiri/kanan untuk menggerakkan keranjang dan menangkap buah target sambil menghindari benda pengganggu. |
| 3 | Hindari Rintangan | Karakter berlari otomatis; anak jongkok untuk melewati palang atas dan geser kiri/kanan untuk menghindari rintangan jalur. |
| 4 | Tari Ceria | Ikuti rangkaian pose/gerak yang tampil dan terdengar; sistem menilai kecocokan pose dan ritme, memberi bintang dan membuka rangkaian tarian berikutnya. |
| 5 | Lompat Angka | Angka target muncul pada platform; anak melompat saat karakter berada di jalur angka yang benar dan menghindari platform angka lain. |
| 6 | Petualangan Kelinci | Anak mengarahkan kelinci melalui labirin dengan condong kiri/kanan, melompat melewati celah, dan jongkok di terowongan untuk mencapai wortel. |
| 7 | Tangkap Bintang | Bintang bergerak di ketinggian berbeda; anak mengangkat tangan/meraih ke arah target untuk menangkapnya. Target khusus memberi bonus. |
| 8 | Bersihkan Laut | Sampah bergerak di bawah laut; anak meraih/menyapu dengan tangan untuk mengambil sampah dan memasukkannya ke tempat daur ulang, sambil menghindari biota laut. |
| 9 | Terbang Bersama | Karakter terbang mengikuti posisi dan rentangan tangan; anak mengatur arah/tinggi, melewati cincin, dan menghindari awan badai. |
| 10 | Senam Hewan | Anak meniru pose hewan (sayap, telinga, jongkok, lompat); pose dikenali dan menghidupkan animasi hewan serta membuka tantangan baru. |
| 11 | Kenal Huruf | Huruf melayang di arena; anak bergerak ke kiri/kanan atau mengangkat tangan untuk menyentuh huruf yang disebut narator, lalu huruf membentuk kata sederhana. |
| 12 | Susun Kata | Huruf-huruf tersebar dan bergerak; anak mengarahkan avatar untuk mengambil huruf dalam urutan benar dan menaruhnya pada slot kata. |
| 13 | Belajar Mengeja | Objek dan huruf muncul dalam adegan; anak mengambil huruf bunyi awal/berikutnya dengan gerakan tubuh untuk menyelesaikan ejaan, lalu mendengar pelafalan. |
| 14 | Baca Gambar | Gambar bergerak melintasi arena; anak menangkap gambar yang sesuai kata/narasi dan menghindari pengecoh. |
| 15 | Cerita Interaktif | Cerita animasi bercabang; anak bergerak menuju jalur/objek pilihan dalam adegan untuk memengaruhi kelanjutan cerita, bukan memilih tombol jawaban. |
| 16 | Berburu Angka | Angka target muncul pada benda bergerak; anak mengejar dan menangkap angka yang diminta sambil menghindari angka pengecoh. |
| 17 | Penjumlahan | Dua kelompok benda muncul; anak menghitung lalu menggerakkan karakter untuk mengambil sejumlah benda hasil penjumlahan dan memasukkannya ke keranjang. |
| 18 | Pengurangan | Benda ditampilkan lalu sebagian keluar/diambil; anak mengarahkan karakter mengambil sisa yang benar dan melihat visual pengurangan secara langsung. |
| 19 | Cocokkan Bentuk | Bentuk jatuh/bergerak menuju arena; anak menggeser badan untuk menempatkannya ke siluet/celah yang cocok. |
| 20 | Berburu Warna | Objek berbagai warna bergerak; narator menyebut warna, anak menangkap objek warna yang tepat dan menghindari warna lain. |
| 21 | Mewarnai Hewan | Gambar hewan memiliki area tertutup; gerak pergelangan/tangan yang terlacak mengarahkan kuas untuk mewarnai area, dengan palet warna dan simpan/ekspor/print. |
| 22 | Mewarnai Kendaraan | Anak menggerakkan kuas dengan tangan untuk mewarnai bagian kendaraan; area yang selesai diberi animasi dan hasil dapat disimpan/dicetak. |
| 23 | Mewarnai Buah | Anak memilih warna melalui gerakan meraih palet lalu menggerakkan tangan untuk mengisi bagian buah; tersedia undo dan simpan hasil. |
| 24 | Mewarnai Pemandangan | Kanvas pemandangan berlapis; gerak tangan mengarahkan kuas untuk mewarnai langit, gunung, pohon, dan objek lain. |
| 25 | Mewarnai Bebas | Kanvas kosong; tangan terlacak sebagai kuas untuk menggambar bebas, memilih warna/ukuran kuas lewat gestur, dan ekspor hasil. |
| 26 | Puzzle Hewan | Potongan puzzle bergerak di arena; anak mengarahkan avatar untuk mengambil dan menempatkan potongan ke posisi yang tepat. |
| 27 | Pasangkan Bayangan | Objek dan bayangan tampil di posisi berbeda; anak menggerakkan objek menuju bayangan yang cocok dan mendapat umpan balik bentuk. |
| 28 | Tebak Suara | Suara diputar tanpa langsung menampilkan jawabannya; anak bergerak mendekati/menangkap gambar sumber suara yang benar di arena. |
| 29 | Susun Gambar | Potongan gambar tersebar dan dapat digeser dengan gestur; anak menyusun potongan hingga gambar utuh, dengan level mudah hingga sulit. |
| 30 | Dunia Kreatif | Anak menggunakan gerak tangan untuk mengambil, memindah, memutar, dan menggabungkan bentuk/objek menjadi kreasi; hasil dapat disimpan sebagai karya. |

## Kriteria penerimaan sebelum disebut selesai

1. Seluruh 30 game mempunyai scene/gameplay interaktif masing-masing, bukan hanya nama di katalog.
2. Gerakan kamera benar-benar mengubah posisi/aksi objek di TV dan mendapat respons visual langsung.
3. Tiap game mempunyai tujuan, kondisi berhasil/gagal atau penyelesaian, skor/progres, dan setidaknya beberapa variasi tantangan.
4. Controller memperlihatkan deteksi tubuh/gerakan dan status koneksi; layar tetap menyala.
5. Uji kamera depan standar dan ultra-wide (bila tersedia), kondisi pencahayaan berbeda, serta koneksi HP-TV pada perangkat nyata.
6. Fallback tombol hanya untuk aksesibilitas atau kendali menu, bukan pengganti gameplay gerak.
7. Jangan menyatakan seluruh 30 game selesai sebelum tiap game lulus uji fungsional di TV dan controller.

