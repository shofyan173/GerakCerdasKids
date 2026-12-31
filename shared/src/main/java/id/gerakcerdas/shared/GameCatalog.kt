package id.gerakcerdas.shared

data class GameDefinition(
    val id: Int,
    val title: String,
    val category: String,
    val instruction: String,
    val action: String
)

object GameCatalog {
    val games = listOf(
        GameDefinition(1, "Lompat Katak", "Gerak", "Lompat untuk membantu katak melewati batu.", "JUMP"),
        GameDefinition(2, "Tangkap Buah", "Gerak", "Gerakkan badan ke kiri dan kanan untuk menangkap buah.", "MOVE"),
        GameDefinition(3, "Hindari Rintangan", "Gerak", "Jongkok atau geser badan untuk menghindari rintangan.", "DUCK"),
        GameDefinition(4, "Tari Ceria", "Gerak", "Ikuti instruksi gerakan sederhana.", "POSE"),
        GameDefinition(5, "Lompat Angka", "Gerak", "Lompat pada angka yang disebutkan.", "JUMP"),
        GameDefinition(6, "Petualangan Kelinci", "Gerak", "Bantu kelinci bergerak melewati jalur.", "MOVE"),
        GameDefinition(7, "Tangkap Bintang", "Gerak", "Raih bintang dengan mengangkat tangan.", "RAISE"),
        GameDefinition(8, "Bersihkan Laut", "Gerak", "Ambil sampah dengan gerakan tangan.", "RAISE"),
        GameDefinition(9, "Terbang Bersama", "Gerak", "Rentangkan tangan untuk terbang.", "POSE"),
        GameDefinition(10, "Senam Hewan", "Gerak", "Tirukan gerakan hewan.", "POSE"),
        GameDefinition(11, "Kenal Huruf", "Membaca", "Pilih huruf yang sesuai dengan suara.", "SELECT"),
        GameDefinition(12, "Susun Kata", "Membaca", "Susun huruf menjadi sebuah kata.", "SELECT"),
        GameDefinition(13, "Belajar Mengeja", "Membaca", "Dengarkan lalu eja kata.", "SELECT"),
        GameDefinition(14, "Baca Gambar", "Membaca", "Cocokkan gambar dengan kata.", "SELECT"),
        GameDefinition(15, "Cerita Interaktif", "Membaca", "Ikuti cerita dan pilih jawabannya.", "SELECT"),
        GameDefinition(16, "Berburu Angka", "Berhitung", "Cari angka yang diminta.", "SELECT"),
        GameDefinition(17, "Penjumlahan", "Berhitung", "Hitung hasil penjumlahan.", "SELECT"),
        GameDefinition(18, "Pengurangan", "Berhitung", "Hitung hasil pengurangan.", "SELECT"),
        GameDefinition(19, "Cocokkan Bentuk", "Logika", "Pasangkan bentuk yang sama.", "SELECT"),
        GameDefinition(20, "Berburu Warna", "Logika", "Temukan warna yang disebutkan.", "SELECT"),
        GameDefinition(21, "Mewarnai Hewan", "Mewarnai", "Pilih warna lalu warnai gambar hewan.", "DRAW"),
        GameDefinition(22, "Mewarnai Kendaraan", "Mewarnai", "Warnai kendaraan favoritmu.", "DRAW"),
        GameDefinition(23, "Mewarnai Buah", "Mewarnai", "Warnai aneka buah.", "DRAW"),
        GameDefinition(24, "Mewarnai Pemandangan", "Mewarnai", "Warnai pemandangan alam.", "DRAW"),
        GameDefinition(25, "Mewarnai Bebas", "Mewarnai", "Buat gambar dan pilih warnamu sendiri.", "DRAW"),
        GameDefinition(26, "Puzzle Hewan", "Kreativitas", "Susun potongan gambar hewan.", "SELECT"),
        GameDefinition(27, "Pasangkan Bayangan", "Kreativitas", "Cari bayangan yang cocok.", "SELECT"),
        GameDefinition(28, "Tebak Suara", "Kreativitas", "Tebak sumber suara.", "SELECT"),
        GameDefinition(29, "Susun Gambar", "Kreativitas", "Susun gambar hingga lengkap.", "SELECT"),
        GameDefinition(30, "Dunia Kreatif", "Kreativitas", "Berkreasi dengan bentuk dan warna.", "DRAW")
    )
    val categories = games.map { it.category }.distinct()
}
