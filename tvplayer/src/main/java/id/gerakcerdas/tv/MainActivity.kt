package id.gerakcerdas.tv

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.content.Context
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import id.gerakcerdas.shared.GameCatalog
import id.gerakcerdas.shared.GameDefinition
import java.net.ServerSocket
import java.io.File
import java.net.InetAddress
import java.net.NetworkInterface
import java.util.Locale
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var server: MotionServer
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        server = MotionServer { command -> runOnUiThread { motionCommand = command; if (command == "JUMP" || command == "RAISE") addScore(this@MainActivity, 1) } }
        server.start()
        score = getSharedPreferences("gerakcerdas_progress", MODE_PRIVATE).getInt("score", 0)
        setContent { MaterialTheme { TvHome(server) } }
    }
    companion object {
        var motionCommand by mutableStateOf("Menunggu gerakan")
        var score by mutableIntStateOf(0)
        fun addScore(context: Context, points: Int) {
            score += points
            context.getSharedPreferences("gerakcerdas_progress", Context.MODE_PRIVATE).edit().putInt("score", score).apply()
        }
    }
    override fun onDestroy() { server.stop(); super.onDestroy() }
}

@Composable
private fun TvHome(server: MotionServer) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("gerakcerdas_parent", Context.MODE_PRIVATE) }
    var childName by remember { mutableStateOf(prefs.getString("child_name", "Anak") ?: "Anak") }
    var ageGroup by remember { mutableStateOf(prefs.getString("age_group", "4–6 tahun") ?: "4–6 tahun") }
    var sessionMinutes by remember { mutableFloatStateOf(prefs.getInt("session_minutes", 30).toFloat()) }
    var showParent by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<GameDefinition?>(null) }
    var category by remember { mutableStateOf("Semua") }
    val categories = listOf("Semua") + GameCatalog.categories
    if (selected == null) {
        Row(Modifier.fillMaxSize().background(Color(0xFF101B35)).padding(28.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("GERAKCERDAS KIDS", color = Color.White, style = MaterialTheme.typography.headlineLarge)
                Text("Belajar sambil bergerak!", color = Color(0xFFB9D6FF), style = MaterialTheme.typography.titleMedium)
                Text("Profil: $childName ($ageGroup)", color = Color(0xFFFFD166))
                Text("IP TV: ${server.localIp()}  •  Port 47831", color = Color.White)
                OutlinedButton(onClick = { showParent = true }) { Text("Pengaturan Orang Tua") }
                Text("Hubungkan HP ke Wi-Fi yang sama, lalu masukkan IP TV di aplikasi Controller.", color = Color.LightGray)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { item ->
                        FilterChip(selected = category == item, onClick = { category = item }, label = { Text(item) })
                    }
                }
                LazyVerticalGrid(columns = GridCells.Fixed(4), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(GameCatalog.games.filter { category == "Semua" || it.category == category }) { game ->
                        Card(
                            modifier = Modifier.fillMaxWidth().height(100.dp).clickable { selected = game },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF24395F))
                        ) {
                            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                Text("%02d".format(game.id), color = Color(0xFFFFD166), style = MaterialTheme.typography.labelLarge)
                                Text(game.title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                                Text(game.category, color = Color(0xFFB9D6FF), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    } else {
        GamePlayScreen(selected!!, sessionMinutes.toInt(), onBack = { selected = null })
    }
    if (showParent) {
        AlertDialog(
            onDismissRequest = { showParent = false },
            title = { Text("Pengaturan Orang Tua") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(childName, { childName = it }, label = { Text("Nama anak") }, singleLine = true)
                    Text("Kelompok usia: $ageGroup")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("3–4 tahun", "4–6 tahun", "7–9 tahun").forEach { age ->
                            FilterChip(selected = ageGroup == age, onClick = { ageGroup = age }, label = { Text(age) })
                        }
                    }
                    Text("Batas sesi: ${sessionMinutes.toInt()} menit")
                    Slider(value = sessionMinutes, onValueChange = { sessionMinutes = it }, valueRange = 15f..90f, steps = 4)
                }
            },
            confirmButton = {
                Button(onClick = {
                    prefs.edit().putString("child_name", childName).putString("age_group", ageGroup).putInt("session_minutes", sessionMinutes.toInt()).apply()
                    showParent = false
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { showParent = false }) { Text("Batal") } }
        )
    }
}

@Composable
private fun GamePlayScreen(game: GameDefinition, sessionMinutes: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val tts = remember { TextToSpeech(context, null) }
    DisposableEffect(tts) { onDispose { tts.shutdown() } }
    LaunchedEffect(game.id) { tts.language = Locale("id", "ID"); tts.speak(game.instruction, TextToSpeech.QUEUE_FLUSH, null, "game-instruction") }
    val command = MainActivity.motionCommand
    val globalScore = MainActivity.score
    var remainingSeconds by remember(game.id) { mutableIntStateOf(sessionMinutes * 60) }
    LaunchedEffect(game.id) { while (remainingSeconds > 0) { delay(1000); remainingSeconds-- }; onBack() }
    var roundIndex by remember(game.id) { mutableIntStateOf(0) }
    var feedback by remember(game.id) { mutableStateOf("Pilih jawaban yang benar.") }
    var selectedColor by remember { mutableStateOf(Color(0xFFE85D75)) }
    val drawingStrokes = remember { androidx.compose.runtime.mutableStateListOf<DrawingStroke>() }
    var activeStroke by remember { mutableStateOf<DrawingStroke?>(null) }
    val isMovement = game.category == "Gerak"
    val isColoring = game.category == "Mewarnai" || game.id == 30
    val round = remember(game.id, roundIndex) { gameRound(game.id, roundIndex) }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF101B35)).padding(30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(game.title, color = Color.White, style = MaterialTheme.typography.headlineLarge)
            Column(horizontalAlignment = Alignment.End) {
                Text("Skor: $globalScore", color = Color(0xFFFFD166), style = MaterialTheme.typography.titleLarge)
                Text("Sisa waktu: ${remainingSeconds / 60}:${(remainingSeconds % 60).toString().padStart(2, '0')}", color = Color.White)
            }
        }
        if (isMovement) {
            Text(game.instruction, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF1D3154), RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(when (command) {
                        "JUMP" -> "🐸 MELONCAT!"
                        "LEFT" -> "⬅️ KE KIRI"
                        "RIGHT" -> "➡️ KE KANAN"
                        "DUCK" -> "🙇 MENUNDUK!"
                        "RAISE" -> "🙌 TANGAN DI ATAS!"
                        else -> "Ayo mulai bergerak!"
                    }, color = Color.White, style = MaterialTheme.typography.displayMedium)
                    Text("Gerakan terbaca: $command", color = Color(0xFFB9D6FF))
                    Text("Pastikan tubuh terlihat penuh oleh kamera HP.", color = Color.LightGray)
                }
            }
        } else if (isColoring) {
            Text("Pilih warna, lalu gambar pada bidang putih.", color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Color(0xFFE85D75), Color(0xFFFFD166), Color(0xFF06D6A0), Color(0xFF4D96FF), Color.White, Color.Black).forEach { color ->
                    Button(onClick = { selectedColor = color }, colors = ButtonDefaults.buttonColors(containerColor = color), contentPadding = PaddingValues(4.dp), modifier = Modifier.size(42.dp)) { }
                }
                OutlinedButton(onClick = { drawingStrokes.clear(); activeStroke = null }) { Text("Hapus") }
                Button(onClick = { saveDrawingPng(context, drawingStrokes) }) { Text("Simpan PNG") }
                Button(onClick = { saveDrawingPdf(context, drawingStrokes) }) { Text("Simpan PDF") }
            }
            Canvas(
                Modifier.weight(1f).fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp))
                    .pointerInput(selectedColor) {
                        detectDragGestures(
                            onDragStart = { point ->
                                val stroke = DrawingStroke(androidx.compose.runtime.mutableStateListOf(point), selectedColor)
                                drawingStrokes.add(stroke)
                                activeStroke = stroke
                            },
                            onDrag = { change, _ -> activeStroke?.points?.add(change.position) }
                        )
                    }
            ) {
                drawingStrokes.forEach { stroke ->
                    stroke.points.zipWithNext().forEach { (a, b) ->
                        drawLine(stroke.color, a, b, strokeWidth = 18f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
            Text("Gambar disimpan ke Pictures/GerakCerdasKids dan PDF ke Documents/GerakCerdasKids.", color = Color.LightGray)
        } else {
            Text(round.question, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(feedback, color = Color(0xFFFFD166), style = MaterialTheme.typography.titleMedium)
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                round.options.forEachIndexed { index, option ->
                    Button(
                        onClick = {
                            if (index == round.correctIndex) {
                                MainActivity.addScore(context, 5)
                                feedback = "Benar! Hebat sekali. +5 poin"
                            } else {
                                feedback = "Coba lagi. Perhatikan pertanyaannya."
                            }
                            roundIndex++
                        },
                        modifier = Modifier.fillMaxWidth(0.65f).height(64.dp)
                    ) { Text(option, style = MaterialTheme.typography.titleLarge) }
                }
            }
        }
        Button(onClick = onBack) { Text("Kembali ke daftar permainan") }
    }
}

private data class DrawingStroke(val points: androidx.compose.runtime.snapshots.SnapshotStateList<Offset>, val color: Color)

private fun renderDrawing(strokes: List<DrawingStroke>): Bitmap {
    val bitmap = Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    strokes.forEach { stroke ->
        if (stroke.points.size >= 2) {
            val path = Path()
            stroke.points.forEachIndexed { index, point ->
                if (index == 0) path.moveTo(point.x, point.y) else path.lineTo(point.x, point.y)
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = stroke.color.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 18f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, paint)
        }
    }
    return bitmap
}

private fun saveDrawingPng(context: Context, strokes: List<DrawingStroke>) {
    try {
        if (Build.VERSION.SDK_INT < 29) {
            val directory = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
            val file = File(directory, "GerakCerdas-${System.currentTimeMillis()}.png")
            val bitmap = renderDrawing(strokes)
            try { file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } } finally { bitmap.recycle() }
            Toast.makeText(context, "Gambar tersimpan: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "GerakCerdas-${System.currentTimeMillis()}.png")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/GerakCerdasKids")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            val bitmap = renderDrawing(strokes)
            try { context.contentResolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } } finally { bitmap.recycle() }
            Toast.makeText(context, "Gambar tersimpan di Pictures/GerakCerdasKids", Toast.LENGTH_LONG).show()
        } else Toast.makeText(context, "Gagal menyimpan gambar", Toast.LENGTH_LONG).show()
    } catch (e: Exception) { Toast.makeText(context, "Gagal: ${e.localizedMessage}", Toast.LENGTH_LONG).show() }
}

private fun saveDrawingPdf(context: Context, strokes: List<DrawingStroke>) {
    val document = PdfDocument()
    try {
        val pageInfo = PdfDocument.PageInfo.Builder(1600, 900, 1).create()
        val page = document.startPage(pageInfo)
        page.canvas.drawColor(android.graphics.Color.WHITE)
        val bitmap = renderDrawing(strokes)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        document.finishPage(page)
        val pdfName = "GerakCerdas-${System.currentTimeMillis()}.pdf"
        if (Build.VERSION.SDK_INT < 29) {
            val directory = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
            val file = File(directory, pdfName)
            file.outputStream().use { document.writeTo(it) }
            Toast.makeText(context, "PDF tersimpan: ${file.absolutePath}", Toast.LENGTH_LONG).show()
            bitmap.recycle()
            return
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, pdfName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOCUMENTS + "/GerakCerdasKids")
        }
        val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { document.writeTo(it) }
            Toast.makeText(context, "PDF tersimpan di Documents/GerakCerdasKids", Toast.LENGTH_LONG).show()
        } else Toast.makeText(context, "Gagal menyimpan PDF", Toast.LENGTH_LONG).show()
        bitmap.recycle()
    } catch (e: Exception) { Toast.makeText(context, "Gagal membuat PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show() }
    finally { document.close() }
}

private data class GameRound(val question: String, val options: List<String>, val correctIndex: Int)

private fun gameRound(id: Int, step: Int): GameRound {
    val rounds = when (id) {
        11 -> listOf(GameRound("Huruf apakah ini?  A", listOf("A", "B", "C"), 0), GameRound("Huruf apakah ini?  B", listOf("D", "B", "P"), 1))
        12 -> listOf(GameRound("Susun kata: B - U - K - U", listOf("BUKU", "KUBU", "UBUK"), 0))
        13 -> listOf(GameRound("Ejaan yang benar untuk kata MATA?", listOf("M-A-T-A", "M-T-A-A", "A-M-T-A"), 0))
        14 -> listOf(GameRound("Gambar apel cocok dengan kata ...", listOf("APEL", "BOLA", "IKAN"), 0))
        15 -> listOf(GameRound("Kelinci suka makan ...", listOf("Wortel", "Batu", "Sepatu"), 0))
        16 -> listOf(GameRound("Pilih angka DELAPAN", listOf("6", "8", "9"), 1))
        17 -> listOf(GameRound("Berapakah 2 + 3?", listOf("4", "5", "6"), 1), GameRound("Berapakah 4 + 1?", listOf("5", "6", "7"), 0))
        18 -> listOf(GameRound("Berapakah 5 - 2?", listOf("2", "3", "4"), 1))
        19 -> listOf(GameRound("Bentuk apa yang memiliki tiga sisi?", listOf("Lingkaran", "Segitiga", "Persegi"), 1))
        20 -> listOf(GameRound("Warna daun biasanya ...", listOf("Hijau", "Ungu", "Biru"), 0))
        26 -> listOf(GameRound("Hewan yang memiliki belalai adalah ...", listOf("Gajah", "Kucing", "Ayam"), 0))
        27 -> listOf(GameRound("Bayangan yang cocok untuk bola adalah ...", listOf("Bulat", "Kotak", "Segitiga"), 0))
        28 -> listOf(GameRound("Suara 'meong' berasal dari ...", listOf("Kucing", "Sapi", "Bebek"), 0))
        29 -> listOf(GameRound("Bagian tubuh untuk melihat adalah ...", listOf("Mata", "Telinga", "Kaki"), 0))
        else -> listOf(GameRound("Pilih jawaban yang benar: 1 + 1 = ...", listOf("1", "2", "3"), 1))
    }
    return rounds[step % rounds.size]
}

private class MotionServer(private val onCommand: (String) -> Unit) {
    @Volatile private var running = false
    private var server: ServerSocket? = null
    fun start() {
        if (running) return
        running = true
        Thread {
            try {
                server = ServerSocket(47831)
                while (running) {
                    val client = server?.accept() ?: break
                    Thread {
                        try {
                            client.getInputStream().bufferedReader().useLines { lines ->
                                lines.forEach { line ->
                                    if (line in setOf("JUMP", "LEFT", "RIGHT", "DUCK", "RAISE", "POSE")) {
                                        Handler(Looper.getMainLooper()).post { onCommand(line) }
                                    }
                                }
                            }
                        } catch (_: Exception) {
                        } finally { try { client.close() } catch (_: Exception) {} }
                    }.start()
                }
            } catch (_: Exception) { running = false }
        }.start()
    }
    fun stop() { running = false; try { server?.close() } catch (_: Exception) {} }
    fun localIp(): String = try {
        NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .firstOrNull { !it.isLoopbackAddress && it is InetAddress && it.hostAddress?.contains(':') == false }
            ?.hostAddress ?: "Periksa Wi-Fi TV"
    } catch (_: Exception) { "Periksa Wi-Fi TV" }
}
