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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
import java.net.InetSocketAddress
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
                onPoseUpdate = { visible, motion, points ->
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
    onPoseUpdate: (Boolean, String?, List<Offset>) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val detector = remember {
        PoseDetection.getClient(PoseDetectorOptions.Builder().setDetectorMode(PoseDetectorOptions.STREAM_MODE).build())
    }
    val tracker = remember { PoseMotionTracker(onMotion) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var wideSupported by remember { mutableStateOf(false) }
    var wideMode by remember { mutableStateOf(true) }
    var wideMinRatio by remember { mutableFloatStateOf(1f) }
    var posePoints by remember { mutableStateOf(emptyList<Offset>()) }

    DisposableEffect(detector, executor) {
        onDispose {
            detector.close()
            executor.shutdown()
        }
    }

    Box(modifier) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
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
                                    val points = pose.allPoseLandmarks.map {
                                        Offset(
                                            (it.position.x / media.width.toFloat()).coerceIn(0f, 1f),
                                            (it.position.y / media.height.toFloat()).coerceIn(0f, 1f)
                                        )
                                    }
                                    posePoints = points
                                    onPoseUpdate(true, tracker.currentMotion, points)
                                    onStatus("Tubuh terdeteksi. Ikuti gerakan di layar TV.")
                                } else {
                                    posePoints = emptyList()
                                    onPoseUpdate(false, null, emptyList())
                                }
                            }
                            .addOnFailureListener {
                                posePoints = emptyList()
                                onPoseUpdate(false, null, emptyList())
                                onStatus("Deteksi pose belum berhasil. Atur posisi kamera.")
                            }
                            .addOnCompleteListener { proxy.close() }
                    }
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                    activeCamera = camera
                    camera.cameraInfo.zoomState.observe(lifecycleOwner) { zoom ->
                        wideMinRatio = zoom.minZoomRatio
                        wideSupported = zoom.minZoomRatio < 0.99f
                        if (wideSupported && wideMode) camera.cameraControl.setZoomRatio(zoom.minZoomRatio)
                    }
                } catch (e: Exception) {
                    onStatus("Kamera tidak dapat dibuka: ${e.localizedMessage ?: "error"}")
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
    Canvas(Modifier.fillMaxSize()) {
        val indices = listOf(11, 12, 13, 14, 15, 16, 23, 24, 25, 26, 27, 28).map { posePoints.getOrNull(it) }
        val links = listOf(0 to 2, 2 to 4, 1 to 3, 3 to 5, 0 to 6, 1 to 7, 6 to 7, 6 to 8, 8 to 10, 7 to 9, 9 to 11, 0 to 1)
        links.forEach { (a, b) ->
            val pa = indices.getOrNull(a)
            val pb = indices.getOrNull(b)
            if (pa != null && pb != null) drawLine(Color(0xFF38E8B5), Offset(pa.x * size.width, pa.y * size.height), Offset(pb.x * size.width, pb.y * size.height), 5f)
        }
        indices.forEach { p -> if (p != null) drawCircle(Color(0xFFFFD166), 8f, Offset(p.x * size.width, p.y * size.height)) }
    }
    if (wideSupported) {
        Button(
            onClick = {
                wideMode = !wideMode
                activeCamera?.cameraControl?.setZoomRatio(if (wideMode) wideMinRatio else 1f)
            },
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd).padding(10.dp)
        ) { Text(if (wideMode) "WIDE AKTIF" else "KAMERA NORMAL") }
    }
    }
}

private class PoseMotionTracker(private val emit: (String) -> Unit) {
    private val last = AtomicLong(0)
    private var neutralCenterX: Float? = null
    private var neutralNoseY: Float? = null
    private var neutralShoulderY: Float? = null
    private var raiseLatched = false
    @Volatile var currentMotion: String = "BELUM ADA GERAKAN"
        private set

    fun process(pose: Pose, imageWidth: Int) {
        val nose = pose.getPoseLandmark(PoseLandmark.NOSE)
        val leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER)
        val rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER)
        val leftWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST)
        val rightWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST)
        if (nose == null || leftShoulder == null || rightShoulder == null) return
        if (nose.inFrameLikelihood < 0.45f || leftShoulder.inFrameLikelihood < 0.45f || rightShoulder.inFrameLikelihood < 0.45f) return

        val centerX = (leftShoulder.position.x + rightShoulder.position.x) / 2f
        val shoulderWidth = kotlin.math.abs(leftShoulder.position.x - rightShoulder.position.x).coerceAtLeast(imageWidth * 0.08f)
        val headY = nose.position.y
        val shoulderY = (leftShoulder.position.y + rightShoulder.position.y) / 2f
        if (neutralCenterX == null) neutralCenterX = centerX
        if (neutralNoseY == null) neutralNoseY = headY
        if (neutralShoulderY == null) neutralShoulderY = shoulderY

        val baselineX = neutralCenterX ?: centerX
        val baselineHeadY = neutralNoseY ?: headY
        val baselineShoulderY = neutralShoulderY ?: shoulderY
        val leftRaised = leftWrist != null && leftWrist.inFrameLikelihood > 0.45f &&
            leftWrist.position.y < leftShoulder.position.y - shoulderWidth * 0.22f
        val rightRaised = rightWrist != null && rightWrist.inFrameLikelihood > 0.45f &&
            rightWrist.position.y < rightShoulder.position.y - shoulderWidth * 0.22f

        val command = when {
            leftRaised || rightRaised -> "RAISE"
            headY < baselineHeadY - shoulderWidth * 0.28f -> "JUMP"
            shoulderY > baselineShoulderY + shoulderWidth * 0.24f -> "DUCK"
            centerX < baselineX - shoulderWidth * 0.32f -> "LEFT"
            centerX > baselineX + shoulderWidth * 0.32f -> "RIGHT"
            else -> null
        }

        if (command == null) {
            currentMotion = "SIAP"
            raiseLatched = false
            // Adapt the neutral reference slowly while the child is standing still.
            neutralCenterX = baselineX * 0.96f + centerX * 0.04f
            neutralNoseY = baselineHeadY * 0.96f + headY * 0.04f
            neutralShoulderY = baselineShoulderY * 0.96f + shoulderY * 0.04f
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
        if (command == "RAISE") {
            if (!raiseLatched) {
                raiseLatched = true
                last.set(now)
                emit(command)
            }
        } else {
            raiseLatched = false
            if (now - last.get() > 650 && last.getAndSet(now) < now) emit(command)
        }
    }
}

private class MotionSocket {
    @Volatile private var socket: Socket? = null
    @Volatile private var writer: BufferedWriter? = null
    @Synchronized fun connect(host: String): Boolean = try {
        close()
        val s = Socket()
        s.tcpNoDelay = true
        s.keepAlive = true
        s.connect(InetSocketAddress(host, 47831), 4000)
        socket = s
        writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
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
