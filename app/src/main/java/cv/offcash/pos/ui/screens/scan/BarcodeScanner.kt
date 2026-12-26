package cv.offcash.pos.ui.screens.scan

import android.content.Context
import android.animation.ValueAnimator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.StrokeCap
import android.util.Size
import android.util.Rational
import android.view.Surface
import androidx.camera.core.ViewPort
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import cv.offcash.pos.R
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import cv.offcash.pos.util.*
import java.util.concurrent.Executors

/** QR hanya untuk aktivasi. Satu grup CameraX membuat crop analisis sesuai pratinjau. */
@Composable
fun BarcodeScanner(onKode: (String) -> Unit, modifier: Modifier = Modifier,
                   onGalat: () -> Unit = {}, qr: Boolean = false) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val callback by rememberUpdatedState(onKode)
    val galat by rememberUpdatedState(onGalat)
    val view = remember(context) { PreviewView(context).apply {
        scaleType = PreviewView.ScaleType.FILL_CENTER
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    } }
    var ukuran by remember { mutableStateOf(IntSize.Zero) }
    var kamera by remember { mutableStateOf<Camera?>(null) }
    var lampu by remember { mutableStateOf(false) }
    var fokus by remember { mutableStateOf<Offset?>(null) }
    val kunci = remember { KunciBidikan() }
    val utama = remember(context) { ContextCompat.getMainExecutor(context) }

    fun fokuskan(cam: Camera, titik: Offset) {
        val point = view.meteringPointFactory.createPoint(titik.x, titik.y)
        runCatching {
            cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point,
                FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE).build())
        }
    }
    LaunchedEffect(kamera, ukuran) {
        val cam = kamera ?: return@LaunchedEffect
        kotlinx.coroutines.delay(550)
        if (fokus == null) fokuskan(cam, Offset(ukuran.width / 2f, ukuran.height / 2f))
    }
    LaunchedEffect(fokus) {
        if (fokus != null) { kotlinx.coroutines.delay(800); fokus = null }
    }
    DisposableEffect(owner, view, ukuran, qr) {
        if (ukuran.width == 0 || ukuran.height == 0) return@DisposableEffect onDispose {}
        val executor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        var aktif = true
        val preview = Preview.Builder().build()
        val analisis = ImageAnalysis.Builder()
            .setTargetResolution(Size(1280, 720))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
        future.addListener({
            if (!aktif) return@addListener
            runCatching {
                val p = future.get()
                provider = p
                val rotasi = view.display?.rotation ?: Surface.ROTATION_0
                val viewport = view.viewPort ?: ViewPort.Builder(Rational(ukuran.width, ukuran.height), rotasi)
                    .setScaleType(ViewPort.FILL_CENTER).build()
                preview.targetRotation = rotasi
                analisis.targetRotation = rotasi
                preview.setSurfaceProvider(view.surfaceProvider)
                val bingkai = BingkaiProduk(qr)
                var rusak = 0
                analisis.setAnalyzer(executor) { image ->
                    try {
                        val plane = image.planes[0]
                        val r = image.cropRect
                        val kode = bingkai.baca(plane.buffer.duplicate(), plane.rowStride, plane.pixelStride,
                            Bidang(r.left, r.top, r.width(), r.height()), image.imageInfo.rotationDegrees)
                        rusak = 0
                        utama.execute {
                            if (aktif && (qr || kunci.terima(kode)) && kode != null) callback(kode)
                        }
                    } catch (_: RuntimeException) {
                        if (++rusak == 5) utama.execute { if (aktif) galat() }
                    } finally { image.close() }
                }
                val group = UseCaseGroup.Builder().setViewPort(viewport)
                    .addUseCase(preview).addUseCase(analisis).build()
                kamera = p.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, group)
            }.onFailure { galat() }
        }, utama)
        onDispose {
            aktif = false
            analisis.clearAnalyzer()
            runCatching { provider?.unbind(preview, analisis) }
            kamera = null
            lampu = false
            executor.shutdown()
        }
    }
    // Visual-only animation: CameraX decoding keeps using the unchanged exact ROI.
    // Do not animate QR activation/pairing or when Android animation is disabled.
    val animasi = !qr && kamera != null && ValueAnimator.areAnimatorsEnabled()
    val posisiGaris = if (animasi) {
        val transition = rememberInfiniteTransition()
        val progress by transition.animateFloat(
            initialValue = .1f, targetValue = .9f,
            animationSpec = infiniteRepeatable(animation = tween(1700, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        )
        progress
    } else .5f
    Box(modifier) {
        AndroidView(factory = { view }, modifier = Modifier.fillMaxSize().onSizeChanged { ukuran = it })
        Canvas(Modifier.fillMaxSize().pointerInput(kamera) {
            detectTapGestures { titik -> kamera?.let { fokus = titik; fokuskan(it, titik) } }
        }) {
            if (!qr) {
                val b = bidik(size.width.toInt(), size.height.toInt())
                drawRect(Color.White.copy(alpha = .8f), Offset(b.x.toFloat(), b.y.toFloat()),
                    androidx.compose.ui.geometry.Size(b.w.toFloat(), b.h.toFloat()), style = Stroke(1.5.dp.toPx()))
                if (kamera != null) {
                    val margin = 6.dp.toPx()
                    if (b.w > margin * 2 && b.h > margin * 2) {
                        val y = b.y + margin + (b.h - margin * 2) * posisiGaris
                        val awal = Offset(b.x + margin, y)
                        val akhir = Offset(b.x + b.w - margin, y)
                        drawLine(Color(0xFFB8DA70).copy(alpha = .22f), awal, akhir, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(Color(0xFFB8DA70), awal, akhir, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
            fokus?.let { drawCircle(Color.Yellow, 23.dp.toPx(), it, style = Stroke(2.dp.toPx())) }
        }
        kamera?.takeIf { it.cameraInfo.hasFlashUnit() }?.let { cam ->
            Button(modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp), onClick = {
                val nyalakan = !lampu
                val hasil = cam.cameraControl.enableTorch(nyalakan)
                hasil.addListener({
                    if (cam === kamera) runCatching { hasil.get(); lampu = nyalakan }.onFailure { galat() }
                }, utama)
            }) { Text(stringResource(if (lampu) R.string.scan_senter_mati else R.string.scan_senter)) }
        }
    }
}

fun adaKamera(context: Context): Boolean =
    context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_ANY)
