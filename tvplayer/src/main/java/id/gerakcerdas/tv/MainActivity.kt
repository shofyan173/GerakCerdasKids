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
        server = MotionServer { command -> runOnUiThread { motionCommand = command; motionSequence++ } }
        server.start()
        score = getSharedPreferences("gerakcerdas_progress", MODE_PRIVATE).getInt("score", 0)
        setContent { MaterialTheme { TvHome(server) } }
    }
    companion object {
        var motionCommand by mutableStateOf("Menunggu gerakan")
        var motionSequence by mutableIntStateOf(0)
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
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(12.dp).background(if (server.clientConnected) Color(0xFF06D6A0) else Color(0xFFFF6B6B), RoundedCornerShape(50)))
                    Text(if (server.clientConnected) "HP TERHUBUNG" else "MENUNGGU KONEKSI HP", color = if (server.clientConnected) Color(0xFF06D6A0) else Color(0xFFFFB4A2), style = MaterialTheme.typography.titleMedium)
                }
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
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }
    val command = MainActivity.motionCommand
    val motionSequence = MainActivity.motionSequence
    var lastProcessedSequence by remember(game.id) { mutableIntStateOf(motionSequence) }
    val globalScore = MainActivity.score
    var remainingSeconds by remember(game.id) { mutableIntStateOf(sessionMinutes * 60) }
    LaunchedEffect(game.id) { while (remainingSeconds > 0) { delay(1000); remainingSeconds-- }; onBack() }
    var roundIndex by remember(game.id) { mutableIntStateOf(0) }
    var completed by remember(game.id) { mutableStateOf(false) }
    LaunchedEffect(game.id, roundIndex, ttsReady, completed) {
        if (!ttsReady || completed) return@LaunchedEffect
        val languageResult = tts.setLanguage(Locale("id", "ID"))
        if (languageResult == TextToSpeech.LANG_MISSING_DATA ||
            languageResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.stop()
            return@LaunchedEffect
        }
        val spokenText = if (game.category == "Gerak" || game.category == "Mewarnai" || game.id == 30) {
            game.instruction
        } else {
            "${game.instruction}. ${gameRound(game.id, roundIndex).question}"
        }
        tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "game-${game.id}-round-${roundIndex}")
    }
    LaunchedEffect(completed) {
        if (completed) tts.stop()
    }
    var actionProgress by remember(game.id) { mutableIntStateOf(0) }
    var feedback by remember(game.id) { mutableStateOf("Pilih jawaban yang benar.") }
    var selectedColor by remember { mutableStateOf(Color(0xFFE85D75)) }
    var cameraCursor by remember(game.id) { mutableStateOf(Offset(800f, 450f)) }
    var cameraPenDown by remember(game.id) { mutableStateOf(false) }
    val drawingStrokes = remember { androidx.compose.runtime.mutableStateListOf<DrawingStroke>() }
    var activeStroke by remember { mutableStateOf<DrawingStroke?>(null) }
    val isMovement = game.category == "Gerak"
    val isColoring = game.category == "Mewarnai" || game.id == 30
    val round = remember(game.id, roundIndex) { gameRound(game.id, roundIndex) }
    val expectedAction = expectedMovementAction(game.id, actionProgress)
    LaunchedEffect(game.id, motionSequence) {
        if (motionSequence <= lastProcessedSequence) return@LaunchedEffect
        lastProcessedSequence = motionSequence
        if (!completed && motionSequence > 0 && isMovement) {
            if (command == expectedAction) {
                MainActivity.addScore(context, 3)
                if (actionProgress >= 9) {
                    actionProgress = 10
                    completed = true
                    feedback = "Hebat! Semua 10 misi gerak selesai."
                } else {
                    actionProgress++
                    feedback = "Gerakan benar! Misi ${actionProgress}/10"
                }
            } else if (command in setOf("LEFT", "RIGHT", "JUMP", "DUCK", "RAISE")) {
                feedback = "Coba: ${movementLabel(expectedAction)}"
            }
        } else if (!completed && motionSequence > 0 && isColoring) {
            when (command) {
                "LEFT" -> cameraCursor = cameraCursor.copy(x = (cameraCursor.x - 55f).coerceAtLeast(0f))
                "RIGHT" -> cameraCursor = cameraCursor.copy(x = (cameraCursor.x + 55f).coerceAtMost(1600f))
                "JUMP" -> cameraCursor = cameraCursor.copy(y = (cameraCursor.y - 55f).coerceAtLeast(0f))
                "DUCK" -> cameraCursor = cameraCursor.copy(y = (cameraCursor.y + 55f).coerceAtMost(900f))
                "RAISE" -> {
                    cameraPenDown = !cameraPenDown
                    if (cameraPenDown) {
                        val stroke = DrawingStroke(androidx.compose.runtime.mutableStateListOf(cameraCursor), selectedColor)
                        drawingStrokes.add(stroke)
                        activeStroke = stroke
                    } else {
                        activeStroke = null
                    }
                }
            }
            if (cameraPenDown && command != "RAISE") activeStroke?.points?.add(cameraCursor)
        }
    }

    if (completed) {
        Column(
            Modifier.fillMaxSize().background(Color(0xFF101B35)).padding(30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("HEBAT! MISI SELESAI", color = Color(0xFFFFD166), style = MaterialTheme.typography.headlineLarge)
            Text(game.title, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text("Skor terkumpul: ${MainActivity.score}", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Button(onClick = onBack) { Text("Kembali ke daftar permainan") }
        }
    } else {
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
            Text("MISI: ${movementLabel(expectedAction)}  •  PROGRES: ${actionProgress}/10", color = Color(0xFFFFD166), style = MaterialTheme.typography.titleLarge)
            Text(feedback, color = Color(0xFFB9D6FF), style = MaterialTheme.typography.bodyLarge)
            MovementArena(game.title, command, Modifier.weight(1f).fillMaxWidth(), movementLabel(expectedAction))
        } else if (isColoring) {
            Text("Pilih warna. Angkat tangan untuk mulai/berhenti melukis; geser kiri/kanan dan lompat/jongkok untuk menggerakkan kuas.", color = Color.White)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Color(0xFFE85D75), Color(0xFFFFD166), Color(0xFF06D6A0), Color(0xFF4D96FF), Color.White, Color.Black).forEach { color ->
                    Button(onClick = { selectedColor = color }, colors = ButtonDefaults.buttonColors(containerColor = color), contentPadding = PaddingValues(4.dp), modifier = Modifier.size(42.dp)) { }
                }
                OutlinedButton(onClick = { drawingStrokes.clear(); activeStroke = null; cameraPenDown = false; cameraCursor = Offset(800f, 450f) }) { Text("Hapus") }
                Button(onClick = { saveDrawingPng(context, drawingStrokes) }) { Text("Simpan PNG") }
                Button(onClick = { saveDrawingPdf(context, drawingStrokes) }) { Text("Simpan PDF") }
            }
            Canvas(
                Modifier.weight(1f).fillMaxWidth().background(Color.White, RoundedCornerShape(18.dp))
                    .pointerInput(selectedColor) {
                        val canvasWidth = size.width.toFloat().coerceAtLeast(1f)
                        val canvasHeight = size.height.toFloat().coerceAtLeast(1f)
                        fun mapPoint(point: Offset) = Offset(point.x / canvasWidth * 1600f, point.y / canvasHeight * 900f)
                        detectDragGestures(
                            onDragStart = { point ->
                                val stroke = DrawingStroke(androidx.compose.runtime.mutableStateListOf(mapPoint(point)), selectedColor)
                                drawingStrokes.add(stroke)
                                activeStroke = stroke
                            },
                            onDrag = { change, _ -> activeStroke?.points?.add(mapPoint(change.position)) }
                        )
                    }
            ) {
                val ink = Color(0xFF263238)
                when (game.id) {
                    21 -> {
                        drawCircle(ink, size.minDimension * 0.19f, Offset(size.width * 0.5f, size.height * 0.42f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                        drawCircle(ink, size.minDimension * 0.075f, Offset(size.width * 0.36f, size.height * 0.22f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                        drawCircle(ink, size.minDimension * 0.075f, Offset(size.width * 0.64f, size.height * 0.22f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                        drawCircle(ink, 7f, Offset(size.width * 0.44f, size.height * 0.40f))
                        drawCircle(ink, 7f, Offset(size.width * 0.56f, size.height * 0.40f))
                        drawLine(ink, Offset(size.width * 0.46f, size.height * 0.51f), Offset(size.width * 0.54f, size.height * 0.51f), 5f)
                    }
                    22 -> {
                        drawRoundRect(ink, Offset(size.width * 0.2f, size.height * 0.42f), androidx.compose.ui.geometry.Size(size.width * 0.6f, size.height * 0.24f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f), style = androidx.compose.ui.graphics.drawscope.Stroke(6f))
                        drawLine(ink, Offset(size.width * 0.34f, size.height * 0.42f), Offset(size.width * 0.46f, size.height * 0.25f), 6f)
                        drawLine(ink, Offset(size.width * 0.46f, size.height * 0.25f), Offset(size.width * 0.67f, size.height * 0.25f), 6f)
                        drawCircle(ink, size.minDimension * 0.07f, Offset(size.width * 0.34f, size.height * 0.68f), style = androidx.compose.ui.graphics.drawscope.Stroke(6f))
                        drawCircle(ink, size.minDimension * 0.07f, Offset(size.width * 0.68f, size.height * 0.68f), style = androidx.compose.ui.graphics.drawscope.Stroke(6f))
                    }
                    23 -> {
                        drawCircle(ink, size.minDimension * 0.2f, Offset(size.width * 0.5f, size.height * 0.5f), style = androidx.compose.ui.graphics.drawscope.Stroke(6f))
                        drawLine(ink, Offset(size.width * 0.5f, size.height * 0.28f), Offset(size.width * 0.54f, size.height * 0.15f), 7f)
                        drawOval(ink, Offset(size.width * 0.52f, size.height * 0.12f), androidx.compose.ui.geometry.Size(size.width * 0.15f, size.height * 0.08f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                    }
                    24 -> {
                        drawCircle(ink, size.minDimension * 0.08f, Offset(size.width * 0.78f, size.height * 0.2f), style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                        drawLine(ink, Offset(size.width * 0.12f, size.height * 0.72f), Offset(size.width * 0.38f, size.height * 0.34f), 7f)
                        drawLine(ink, Offset(size.width * 0.38f, size.height * 0.34f), Offset(size.width * 0.63f, size.height * 0.72f), 7f)
                        drawLine(ink, Offset(size.width * 0.48f, size.height * 0.72f), Offset(size.width * 0.72f, size.height * 0.42f), 7f)
                        drawLine(ink, Offset(size.width * 0.72f, size.height * 0.42f), Offset(size.width * 0.94f, size.height * 0.72f), 7f)
                        drawLine(ink, Offset(size.width * 0.08f, size.height * 0.76f), Offset(size.width * 0.94f, size.height * 0.76f), 6f)
                    }
                    30 -> {
                        drawCircle(ink, size.minDimension * 0.13f, Offset(size.width * 0.3f, size.height * 0.35f), style = androidx.compose.ui.graphics.drawscope.Stroke(6f))
                        drawRoundRect(ink, Offset(size.width * 0.55f, size.height * 0.2f), androidx.compose.ui.geometry.Size(size.width * 0.22f, size.height * 0.25f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(16f), style = androidx.compose.ui.graphics.drawscope.Stroke(6f))
                        drawLine(ink, Offset(size.width * 0.25f, size.height * 0.7f), Offset(size.width * 0.75f, size.height * 0.7f), 6f)
                    }
                }
                drawingStrokes.forEach { stroke ->
                    stroke.points.zipWithNext().forEach { (a, b) ->
                        drawLine(stroke.color, Offset(a.x / 1600f * size.width, a.y / 900f * size.height), Offset(b.x / 1600f * size.width, b.y / 900f * size.height), strokeWidth = 18f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
                drawCircle(Color(0xFF263238), 16f, Offset(cameraCursor.x / 1600f * size.width, cameraCursor.y / 900f * size.height))
                drawCircle(Color.White, 7f, Offset(cameraCursor.x / 1600f * size.width, cameraCursor.y / 900f * size.height))
            }
            Text("Gambar disimpan ke Pictures/GerakCerdasKids dan PDF ke Documents/GerakCerdasKids.", color = Color.LightGray)
        } else {
            Text(round.question, color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text(feedback, color = Color(0xFFFFD166), style = MaterialTheme.typography.titleMedium)
            Text("GERAKKAN TUBUH: GESER KIRI/KANAN UNTUK MEMILIH, LALU LOMPAT UNTUK MENJAWAB", color = Color(0xFFB9D6FF), style = MaterialTheme.typography.labelLarge)
            MotionChoiceArena(
                game = game,
                round = round,
                command = command,
                sequence = motionSequence,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onResult = { correct ->
                    if (correct && !completed) {
                        MainActivity.addScore(context, 5)
                        feedback = "Benar! Jawaban dipilih dengan gerakan tubuh. +5 poin"
                        if (roundIndex >= 4) {
                            roundIndex = 5
                            completed = true
                        } else {
                            roundIndex++
                        }
                    } else if (!correct) {
                        feedback = "Belum tepat. Geser ke pilihan lain lalu lompat."
                    }
                }
            )
        }
        Button(onClick = onBack) { Text("Kembali ke daftar permainan") }
    }
    }
}

private fun gameOptionEmoji(gameId: Int, option: String): String {
    val value = option.lowercase(Locale("id", "ID"))
    return when (gameId) {
        11, 12, 13 -> "🔤"
        14 -> when {
            "apel" in value -> "🍎"
            "ikan" in value -> "🐟"
            "rumah" in value -> "🏠"
            "mobil" in value -> "🚗"
            "pisang" in value -> "🍌"
            else -> "🖼️"
        }
        15 -> when {
            "wortel" in value -> "🥕"
            "air" in value -> "💧"
            "payung" in value -> "☂️"
            "sayap" in value -> "🪽"
            "siang" in value -> "☀️"
            else -> "📖"
        }
        16, 17, 18 -> "🔢"
        19, 27 -> when {
            "lingkaran" in value || "bulat" in value -> "⚪"
            "segitiga" in value -> "🔺"
            "persegi" in value || "kotak" in value -> "🟦"
            "oval" in value -> "🥚"
            "bintang" in value -> "⭐"
            else -> "🔷"
        }
        20 -> when {
            "hijau" in value -> "🟢"
            "biru" in value -> "🔵"
            "merah" in value -> "🔴"
            "kuning" in value -> "🟡"
            "hitam" in value -> "⚫"
            else -> "🎨"
        }
        26 -> when {
            "gajah" in value -> "🐘"
            "sapi" in value -> "🐄"
            "burung" in value -> "🐦"
            "ikan" in value -> "🐟"
            "kelinci" in value -> "🐰"
            "kucing" in value -> "🐱"
            "ular" in value -> "🐍"
            else -> "🐾"
        }
        28 -> when {
            "kucing" in value -> "🐱"
            "sapi" in value -> "🐄"
            "bebek" in value -> "🦆"
            "anjing" in value -> "🐶"
            "ayam" in value -> "🐓"
            else -> "🔊"
        }
        29 -> when {
            "mata" in value -> "👀"
            "telinga" in value -> "👂"
            "kaki" in value -> "🦶"
            "hidung" in value -> "👃"
            "tangan" in value -> "✋"
            else -> "🧍"
        }
        else -> "✨"
    }
}

@Composable
private fun MotionChoiceArena(
    game: GameDefinition,
    round: GameRound,
    command: String,
    sequence: Int,
    modifier: Modifier = Modifier,
    onResult: (Boolean) -> Unit
) {
    var lane by remember(game.id, round.question) { mutableIntStateOf(1) }
    var lastHandledSequence by remember(game.id, round.question) { mutableIntStateOf(sequence) }
    LaunchedEffect(sequence) {
        if (sequence <= lastHandledSequence) return@LaunchedEffect
        lastHandledSequence = sequence
        when (command) {
            "LEFT" -> lane = (lane - 1).coerceAtLeast(0)
            "RIGHT" -> lane = (lane + 1).coerceAtMost(round.options.lastIndex)
            "JUMP", "RAISE" -> onResult(lane == round.correctIndex)
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            round.options.forEachIndexed { index, option ->
                val selected = lane == index
                Card(
                    modifier = Modifier.weight(1f).height(150.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) Color(0xFF176B87) else Color(0xFF24395F)
                    ),
                    border = if (selected) androidx.compose.foundation.BorderStroke(4.dp, Color(0xFFFFD166)) else null
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(gameOptionEmoji(game.id, option), style = MaterialTheme.typography.headlineMedium)
                            Text(option, color = Color.White, style = MaterialTheme.typography.titleLarge)
                            if (selected) Text("PILIHAN AKTIF", color = Color(0xFFFFD166), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        Canvas(Modifier.fillMaxWidth().weight(1f).background(Color(0xFF1D3154), RoundedCornerShape(24.dp))) {
            val x = size.width * ((lane + 0.5f) / round.options.size)
            val y = size.height * 0.72f
            drawLine(Color(0xFF8BD3FF), Offset(0f, y + 34f), Offset(size.width, y + 34f), 7f)
            drawCircle(Color(0xFFFFD166), 30f, Offset(x, y - 38f))
            drawRoundRect(Color(0xFF06D6A0), Offset(x - 27f, y, ), androidx.compose.ui.geometry.Size(54f, 70f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f))
            drawLine(Color.White, Offset(x - 12f, y + 65f), Offset(x - 28f, y + 105f), 9f)
            drawLine(Color.White, Offset(x + 12f, y + 65f), Offset(x + 28f, y + 105f), 9f)
        }
        Text("Posisi pemain: jalur ${lane + 1} dari ${round.options.size}. LOMPAT untuk konfirmasi.", color = Color.White, style = MaterialTheme.typography.titleMedium)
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
        11 -> listOf(
            GameRound("Kenali huruf A", listOf("A", "B", "C"), 0),
            GameRound("Kenali huruf B", listOf("D", "B", "P"), 1),
            GameRound("Kenali huruf C", listOf("C", "G", "O"), 0),
            GameRound("Kenali huruf D", listOf("B", "D", "O"), 1),
            GameRound("Kenali huruf E", listOf("F", "E", "P"), 1)
        )
        12 -> listOf(
            GameRound("Susun huruf: B - U - K - U", listOf("BUKU", "KUBU", "UBUK"), 0),
            GameRound("Susun huruf: B - O - L - A", listOf("BOLA", "LOBA", "ABOL"), 0),
            GameRound("Susun huruf: S - A - P - I", listOf("SAPI", "APIS", "PISA"), 0),
            GameRound("Susun huruf: M - A - T - A", listOf("MATA", "TAMA", "ATAM"), 0),
            GameRound("Susun huruf: B - A - J - U", listOf("BAJU", "JUBA", "ABUJ"), 0)
        )
        13 -> listOf(
            GameRound("Ejaan yang benar untuk MATA?", listOf("M-A-T-A", "M-T-A-A", "A-M-T-A"), 0),
            GameRound("Ejaan yang benar untuk BUKU?", listOf("B-U-K-U", "B-K-U-U", "U-B-K-U"), 0),
            GameRound("Ejaan yang benar untuk SAPI?", listOf("S-A-P-I", "S-P-A-I", "A-S-I-P"), 0),
            GameRound("Ejaan yang benar untuk BOLA?", listOf("B-O-L-A", "B-L-O-A", "O-B-A-L"), 0),
            GameRound("Ejaan yang benar untuk KAKI?", listOf("K-A-K-I", "K-K-A-I", "A-K-I-K"), 0)
        )
        14 -> listOf(
            GameRound("Gambar apel cocok dengan kata ...", listOf("APEL", "BOLA", "IKAN"), 0),
            GameRound("Gambar ikan cocok dengan kata ...", listOf("KUCING", "IKAN", "TOPI"), 1),
            GameRound("Gambar rumah cocok dengan kata ...", listOf("RUMAH", "ROTI", "RODA"), 0),
            GameRound("Gambar mobil cocok dengan kata ...", listOf("MEJA", "MOBIL", "MATA"), 1),
            GameRound("Gambar pisang cocok dengan kata ...", listOf("PISANG", "PIRING", "PENSIL"), 0)
        )
        15 -> listOf(
            GameRound("Kelinci suka makan ...", listOf("Wortel", "Batu", "Sepatu"), 0),
            GameRound("Ikan hidup di ...", listOf("Air", "Pohon", "Awan"), 0),
            GameRound("Saat hujan kita memakai ...", listOf("Payung", "Kacamata", "Sendok"), 0),
            GameRound("Burung bergerak dengan ...", listOf("Sayap", "Roda", "Sirip"), 0),
            GameRound("Matahari terlihat pada ...", listOf("Siang", "Tengah malam", "Di bawah laut"), 0)
        )
        16 -> listOf(
            GameRound("Tangkap angka DELAPAN", listOf("6", "8", "9"), 1),
            GameRound("Tangkap angka TIGA", listOf("3", "5", "7"), 0),
            GameRound("Tangkap angka LIMA", listOf("2", "5", "8"), 1),
            GameRound("Tangkap angka SEMBILAN", listOf("6", "9", "4"), 1),
            GameRound("Tangkap angka DUA", listOf("1", "2", "3"), 1)
        )
        17 -> listOf(
            GameRound("Berapakah 2 + 3?", listOf("4", "5", "6"), 1),
            GameRound("Berapakah 4 + 1?", listOf("5", "6", "7"), 0),
            GameRound("Berapakah 3 + 4?", listOf("6", "7", "8"), 1),
            GameRound("Berapakah 5 + 2?", listOf("8", "6", "7"), 2),
            GameRound("Berapakah 6 + 3?", listOf("8", "9", "10"), 1)
        )
        18 -> listOf(
            GameRound("Berapakah 5 - 2?", listOf("2", "3", "4"), 1),
            GameRound("Berapakah 8 - 3?", listOf("4", "5", "6"), 1),
            GameRound("Berapakah 7 - 4?", listOf("2", "3", "4"), 1),
            GameRound("Berapakah 9 - 5?", listOf("3", "4", "5"), 1),
            GameRound("Berapakah 6 - 1?", listOf("4", "5", "6"), 1)
        )
        19 -> listOf(
            GameRound("Bentuk dengan tiga sisi?", listOf("Lingkaran", "Segitiga", "Persegi"), 1),
            GameRound("Bentuk tanpa sudut?", listOf("Lingkaran", "Persegi", "Segitiga"), 0),
            GameRound("Bentuk dengan empat sisi sama?", listOf("Segitiga", "Persegi", "Oval"), 1),
            GameRound("Bentuk seperti telur?", listOf("Oval", "Persegi", "Bintang"), 0),
            GameRound("Bentuk dengan lima sudut?", listOf("Lingkaran", "Segilima", "Persegi"), 1)
        )
        20 -> listOf(
            GameRound("Warna daun biasanya ...", listOf("Hijau", "Ungu", "Biru"), 0),
            GameRound("Warna langit cerah ...", listOf("Merah", "Biru", "Hitam"), 1),
            GameRound("Warna pisang matang ...", listOf("Kuning", "Biru", "Abu-abu"), 0),
            GameRound("Warna tomat matang ...", listOf("Putih", "Merah", "Ungu"), 1),
            GameRound("Warna arang ...", listOf("Hitam", "Kuning", "Hijau"), 0)
        )
        26 -> listOf(
            GameRound("Hewan yang memiliki belalai?", listOf("Gajah", "Kucing", "Ayam"), 0),
            GameRound("Hewan yang menghasilkan susu?", listOf("Sapi", "Ikan", "Ular"), 0),
            GameRound("Hewan yang bisa terbang?", listOf("Burung", "Kambing", "Kelinci"), 0),
            GameRound("Hewan yang hidup di air?", listOf("Ikan", "Kuda", "Kucing"), 0),
            GameRound("Hewan yang suka wortel?", listOf("Kelinci", "Singa", "Buaya"), 0)
        )
        27 -> listOf(
            GameRound("Bayangan bola cocok dengan ...", listOf("Bulat", "Kotak", "Segitiga"), 0),
            GameRound("Bayangan buku cocok dengan ...", listOf("Persegi panjang", "Lingkaran", "Bintang"), 0),
            GameRound("Bayangan roda cocok dengan ...", listOf("Lingkaran", "Segitiga", "Persegi"), 0),
            GameRound("Bayangan atap rumah cocok dengan ...", listOf("Segitiga", "Oval", "Lingkaran"), 0),
            GameRound("Bayangan dadu cocok dengan ...", listOf("Persegi", "Bulat", "Oval"), 0)
        )
        28 -> listOf(
            GameRound("Suara 'meong' berasal dari ...", listOf("Kucing", "Sapi", "Bebek"), 0),
            GameRound("Suara 'moo' berasal dari ...", listOf("Sapi", "Ayam", "Kuda"), 0),
            GameRound("Suara 'kwek-kwek' berasal dari ...", listOf("Bebek", "Kucing", "Kambing"), 0),
            GameRound("Suara 'guk-guk' berasal dari ...", listOf("Anjing", "Ikan", "Burung"), 0),
            GameRound("Suara 'kukuruyuk' berasal dari ...", listOf("Ayam jantan", "Sapi", "Kelinci"), 0)
        )
        29 -> listOf(
            GameRound("Bagian tubuh untuk melihat?", listOf("Mata", "Telinga", "Kaki"), 0),
            GameRound("Bagian tubuh untuk mendengar?", listOf("Hidung", "Telinga", "Tangan"), 1),
            GameRound("Bagian tubuh untuk berjalan?", listOf("Kaki", "Mata", "Mulut"), 0),
            GameRound("Bagian tubuh untuk mencium?", listOf("Hidung", "Lutut", "Siku"), 0),
            GameRound("Bagian tubuh untuk memegang?", listOf("Tangan", "Rambut", "Gigi"), 0)
        )
        else -> listOf(GameRound("Pilih jawaban yang benar: 1 + 1 = ...", listOf("1", "2", "3"), 1))
    }
    return rounds[step % rounds.size]
}

@Composable
private fun MovementArena(title: String, command: String, modifier: Modifier = Modifier, objective: String = "") {
    val targetX = when (command) { "LEFT" -> -0.28f; "RIGHT" -> 0.28f; else -> 0f }
    val playerX by androidx.compose.animation.core.animateFloatAsState(targetX, androidx.compose.animation.core.tween(220), label = "player-x")
    val jump by androidx.compose.animation.core.animateFloatAsState(if (command == "JUMP" || command == "RAISE") 1f else 0f, androidx.compose.animation.core.tween(260), label = "player-jump")
    val duck by androidx.compose.animation.core.animateFloatAsState(if (command == "DUCK") 1f else 0f, androidx.compose.animation.core.tween(180), label = "player-duck")
    Canvas(modifier.background(Color(0xFF1D3154), RoundedCornerShape(28.dp))) {
        val groundY = size.height * 0.78f
        drawLine(Color(0xFF8BD3FF), Offset(0f, groundY), Offset(size.width, groundY), 8f)
        val centerX = size.width * (0.5f + playerX)
        val baseY = groundY - size.height * 0.13f - jump * size.height * 0.22f + duck * size.height * 0.08f
        val bodyHeight = size.height * (0.18f - duck * 0.06f)
        drawCircle(Color(0xFFFFD166), size.minDimension * 0.055f, Offset(centerX, baseY - bodyHeight * 0.72f))
        drawRoundRect(Color(0xFF06D6A0), Offset(centerX - size.width * 0.055f, baseY - bodyHeight * 0.55f), androidx.compose.ui.geometry.Size(size.width * 0.11f, bodyHeight), cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f))
        drawLine(Color.White, Offset(centerX - size.width * 0.035f, baseY + bodyHeight * 0.4f), Offset(centerX - size.width * 0.07f, groundY), 12f)
        drawLine(Color.White, Offset(centerX + size.width * 0.035f, baseY + bodyHeight * 0.4f), Offset(centerX + size.width * 0.07f, groundY), 12f)
        drawCircle(Color(0xFFFFD166), size.minDimension * 0.025f, Offset(size.width * 0.18f, size.height * 0.22f))
        drawCircle(Color(0xFFFFD166), size.minDimension * 0.025f, Offset(size.width * 0.82f, size.height * 0.16f))
    }
    Text("Target gerakan: $objective", color = Color(0xFFFFD166), style = MaterialTheme.typography.titleLarge)
    Text(when (command) { "JUMP" -> "LOMPAT!"; "LEFT" -> "KE KIRI"; "RIGHT" -> "KE KANAN"; "DUCK" -> "MENUNDUK!"; "RAISE" -> "ANGKAT TANGAN!"; else -> "Berdiri di depan kamera dan mulai bergerak" }, color = Color.White, style = MaterialTheme.typography.titleLarge)
}

private fun expectedMovementAction(gameId: Int, progress: Int): String {
    val pattern = when (gameId) {
        1 -> listOf("JUMP", "JUMP", "DUCK", "JUMP")
        2 -> listOf("LEFT", "RIGHT", "LEFT", "RIGHT")
        3 -> listOf("DUCK", "LEFT", "RIGHT", "DUCK")
        4 -> listOf("RAISE", "LEFT", "RAISE", "RIGHT")
        5 -> listOf("JUMP", "LEFT", "JUMP", "RIGHT")
        6 -> listOf("LEFT", "RIGHT", "JUMP", "DUCK")
        7 -> listOf("RAISE", "RAISE", "LEFT", "RIGHT")
        8 -> listOf("LEFT", "RAISE", "RIGHT", "RAISE")
        9 -> listOf("RAISE", "LEFT", "RIGHT", "RAISE")
        else -> listOf("DUCK", "JUMP", "RAISE", "LEFT", "RIGHT")
    }
    return pattern[progress % pattern.size]
}

private fun movementLabel(command: String): String = when (command) {
    "LEFT" -> "GESER KE KIRI"
    "RIGHT" -> "GESER KE KANAN"
    "JUMP" -> "LOMPAT"
    "DUCK" -> "JONGKOK"
    "RAISE" -> "ANGKAT KEDUA TANGAN"
    else -> "MULAI BERGERAK"
}

private class MotionServer(private val onCommand: (String) -> Unit) {
    var clientConnected by mutableStateOf(false)
        private set
    private val activeClients = java.util.concurrent.atomic.AtomicInteger(0)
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
                    activeClients.incrementAndGet()
                    Handler(Looper.getMainLooper()).post { clientConnected = activeClients.get() > 0 }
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
                        } finally {
                            try { client.close() } catch (_: Exception) {}
                            activeClients.updateAndGet { count -> (count - 1).coerceAtLeast(0) }
                            Handler(Looper.getMainLooper()).post { clientConnected = activeClients.get() > 0 }
                        }
                    }.start()
                }
            } catch (_: Exception) { running = false }
        }.start()
    }
    fun stop() { running = false; try { server?.close() } catch (_: Exception) {} }
    fun localIp(): String = try {
        val interfaces = NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback && !it.isVirtual }
            .sortedBy {
                val name = it.name.lowercase(Locale.ROOT)
                if (name.startsWith("wlan") || name.startsWith("eth")) 0 else 1
            }
        interfaces.asSequence()
            .flatMap { it.inetAddresses.toList().asSequence() }
            .firstOrNull {
                !it.isLoopbackAddress && it is InetAddress && it.hostAddress?.contains(':') == false
            }
            ?.hostAddress ?: "Periksa Wi-Fi TV"
    } catch (_: Exception) { "Periksa Wi-Fi TV" }
}
