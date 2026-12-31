package id.gerakcerdas.controller

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.Socket
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { MaterialTheme { ControllerHome() } }
    }
}

@Composable
private fun ControllerHome() {
    val context = LocalContext.current
    var ip by remember { mutableStateOf("") }
    var connected by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Masukkan alamat IP Android TV.") }
    var poseDetected by remember { mutableStateOf(false) }
    var detectedMotion by remember { mutableStateOf("BELUM ADA GERAKAN") }
    var permission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    val client = remember { MotionSocket() }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { permission = it }

    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("GerakCerdas Kids", style = MaterialTheme.typography.headlineMedium)
        Text("CONTROLLER HP", style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(ip, { ip = it }, label = { Text("IP Android TV") }, placeholder = { Text("Contoh: 192.168.1.10") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                Thread {
                    val ok = client.connect(ip.trim())
                    Handler(Looper.getMainLooper()).post {
                        connected = ok
                        status = if (ok) "Terhubung ke TV." else "Gagal terhubung. Periksa IP dan Wi-Fi."
                    }
                }.start()
            }, enabled = ip.isNotBlank()) { Text("Hubungkan") }
            OutlinedButton(onClick = { client.close(); connected = false; status = "Koneksi diputus." }) { Text("Putus") }
        }
        Text(status, style = MaterialTheme.typography.bodyMedium)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (poseDetected) "● TUBUH TERDETEKSI" else "○ MENDETEKSI TUBUH", color = if (poseDetected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                Text("GERAKAN: $detectedMotion", style = MaterialTheme.typography.titleMedium)
                Text(if (connected) "Perintah gerakan dikirim ke TV" else "Hubungkan ke TV untuk mengirim gerakan", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (permission) {
            CameraPoseView(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onMotion = { if (connected) client.send(it) },
                onStatus = { status = it },
                onPoseUpdate = { visible, motion ->
                    poseDetected = visible
                    if (motion != null) detectedMotion = motion
                }
            )
        } else {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Kamera diperlukan untuk membaca gerakan tubuh.")
                    Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Izinkan kamera") }
                }
            }
        }
        Text("Letakkan HP menghadap seluruh tubuh anak. Pastikan ruangan cukup terang.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CameraPoseView(
    modifier: Modifier,
    onMotion: (String) -> Unit,
    onStatus: (String) -> Unit,
    onPoseUpdate: (Boolean, String?) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val detector = remember {
        PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
    }
    val tracker = remember { PoseMotionTracker(onMotion) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(executor) { proxy ->
                        val media = proxy.image
                        if (media == null) { proxy.close(); return@setAnalyzer }
                        val image = InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees)
                        detector.process(image)
                            .addOnSuccessListener { pose ->
                                if (pose.allPoseLandmarks.isNotEmpty()) {
                                    tracker.process(pose, media.width)
                                    onPoseUpdate(true, tracker.currentMotion)
                                    onStatus("Tubuh terdeteksi. Ikuti gerakan di layar TV.")
                                } else {
                                    onPoseUpdate(false, null)
                                }
                            }
                            .addOnFailureListener {
                                onPoseUpdate(false, null)
                                onStatus("Deteksi pose belum berhasil. Atur posisi kamera.")
                            }
                            .addOnCompleteListener { proxy.close() }
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                } catch (e: Exception) {
                    onStatus("Kamera tidak dapat dibuka: ${e.localizedMessage ?: "error"}")
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

private class PoseMotionTracker(private val emit: (String) -> Unit) {
    private val last = AtomicLong(0)
    private var baselineHeadY: Float? = null
    @Volatile var currentMotion: String = "BELUM ADA GERAKAN"
        private set
    fun process(pose: Pose, imageWidth: Int) {
        val nose = pose.getPoseLandmark(PoseLandmark.NOSE)?.position
        val leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)?.position
        val rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)?.position
        val leftWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST)?.position
        val rightWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST)?.position
        if (nose == null || leftShoulder == null || rightShoulder == null) return
        if (baselineHeadY == null) baselineHeadY = nose.y
        val baseline = baselineHeadY ?: nose.y
        val command = when {
            (leftWrist?.y ?: 1f) < leftShoulder.y - 35f || (rightWrist?.y ?: 1f) < rightShoulder.y - 35f -> "RAISE"
            nose.y < baseline - 35f -> "JUMP"
            nose.y > baseline + 55f -> "DUCK"
            else -> {
                val centerX = (leftShoulder.x + rightShoulder.x) / 2f
                when {
                    centerX < 0.42f * imageWidth -> "LEFT"
                    centerX > 0.58f * imageWidth -> "RIGHT"
                    else -> null
                }
            }
        } ?: run {
            currentMotion = "SIAP"
            return
        }
        currentMotion = when (command) {
            "JUMP" -> "LOMPAT"
            "LEFT" -> "GESER KIRI"
            "RIGHT" -> "GESER KANAN"
            "DUCK" -> "JONGKOK"
            "RAISE" -> "ANGKAT TANGAN"
            else -> command
        }
        val now = System.currentTimeMillis()
        if (now - last.get() > 650 && last.getAndSet(now) < now) {
            emit(command)
        }
    }
}

private class MotionSocket {
    @Volatile private var socket: Socket? = null
    @Volatile private var writer: BufferedWriter? = null
    @Synchronized fun connect(host: String): Boolean = try {
        close()
        val s = Socket(host, 47831)
        s.soTimeout = 2500
        socket = s
        writer = BufferedWriter(OutputStreamWriter(s.getOutputStream()))
        true
    } catch (_: Exception) { close(); false }
    @Synchronized fun send(command: String) {
        try { writer?.apply { write(command); newLine(); flush() } } catch (_: Exception) { close() }
    }
    @Synchronized fun close() {
        try { writer?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        writer = null; socket = null
    }
}
