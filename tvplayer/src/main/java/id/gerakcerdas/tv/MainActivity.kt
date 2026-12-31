package id.gerakcerdas.tv

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import id.gerakcerdas.shared.GameCatalog
import id.gerakcerdas.shared.GameDefinition
import java.net.ServerSocket
import java.net.InetAddress
import java.net.NetworkInterface

class MainActivity : ComponentActivity() {
    private lateinit var server: MotionServer
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        server = MotionServer { command -> runOnUiThread { motionCommand = command; score += if (command == "JUMP" || command == "RAISE") 1 else 0 } }
        server.start()
        setContent { MaterialTheme { TvHome(server) } }
    }
    companion object {
        var motionCommand by mutableStateOf("Menunggu gerakan")
        var score by mutableIntStateOf(0)
    }
    override fun onDestroy() { server.stop(); super.onDestroy() }
}

@Composable
private fun TvHome(server: MotionServer) {
    var selected by remember { mutableStateOf<GameDefinition?>(null) }
    var category by remember { mutableStateOf("Semua") }
    val categories = listOf("Semua") + GameCatalog.categories
    if (selected == null) {
        Row(Modifier.fillMaxSize().background(Color(0xFF101B35)).padding(28.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("GERAKCERDAS KIDS", color = Color.White, style = MaterialTheme.typography.headlineLarge)
                Text("Belajar sambil bergerak!", color = Color(0xFFB9D6FF), style = MaterialTheme.typography.titleMedium)
                Text("IP TV: ${server.localIp()}  •  Port 47831", color = Color.White)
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
        GamePlayScreen(selected!!, onBack = { selected = null })
    }
}

@Composable
private fun GamePlayScreen(game: GameDefinition, onBack: () -> Unit) {
    val command = MainActivity.motionCommand
    val score = MainActivity.score
    Column(
        Modifier.fillMaxSize().background(Color(0xFF101B35)).padding(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(game.title, color = Color.White, style = MaterialTheme.typography.headlineLarge)
            Text("Skor: $score", color = Color(0xFFFFD166), style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(16.dp))
        Text(game.instruction, color = Color.White, style = MaterialTheme.typography.headlineMedium)
        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF1D3154), RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(when (command) {
                    "JUMP" -> "🐸 MELONCAT!"
                    "LEFT" -> "⬅️ KE KIRI"
                    "RIGHT" -> "➡️ KE KANAN"
                    "DUCK" -> "🙇 MENUNDUK!"
                    "RAISE" -> "🙌 TANGAN DI ATAS!"
                    else -> "Ayo mulai bergerak!"
                }, color = Color.White, style = MaterialTheme.typography.displayMedium)
                Text("Gerakan terbaca: $command", color = Color(0xFFB9D6FF))
            }
        }
        Button(onClick = onBack) { Text("Kembali ke daftar permainan") }
    }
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
