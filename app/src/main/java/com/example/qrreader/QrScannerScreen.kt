package com.example.qrreader

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Patterns
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

@Composable
fun QrScannerScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var scannedText by remember { mutableStateOf<String?>(null) }
    var lastScanTime by remember { mutableLongStateOf(0L) }

    val previewView = remember { PreviewView(context) }

    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(context)) { imageProxy ->
                val now = System.currentTimeMillis()
                if (now - lastScanTime < 3000L) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val mediaImage = imageProxy.image
                if (mediaImage == null) {
                    imageProxy.close()
                    return@setAnalyzer
                }

                val inputImage = InputImage.fromMediaImage(
                    mediaImage,
                    imageProxy.imageInfo.rotationDegrees
                )

                barcodeScanner.process(inputImage)
                    .addOnSuccessListener { barcodes ->
                        barcodes.firstOrNull()?.rawValue?.let { value ->
                            lastScanTime = System.currentTimeMillis()
                            scannedText = value
                            openUrl(context, value)
                        }
                    }
                    .addOnCompleteListener {
                        imageProxy.close()
                    }
            }

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageAnalysis
            )
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            barcodeScanner.close()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Camera preview
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // Scanning overlay with animated scan line
        ScannerOverlay()

        // Instruction text
        Text(
            text = "QRコードを枠内にかざしてください",
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 64.dp)
        )

        // Show last scanned value
        scannedText?.let { text ->
            Text(
                text = text,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 48.dp, start = 24.dp, end = 24.dp)
            )
        }
    }
}

@Composable
private fun ScannerOverlay() {
    // Animated scan line
    val infiniteTransition = rememberInfiniteTransition(label = "scanLine")
    val scanLineProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanLineProgress"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val scannerSize = size.minDimension * 0.65f
        val left = (size.width - scannerSize) / 2
        val top = (size.height - scannerSize) / 2
        val cornerRadius = 16.dp.toPx()
        val rect = Rect(left, top, left + scannerSize, top + scannerSize)

        // Semi-transparent overlay outside scanning area
        val overlayPath = Path().apply {
            addRect(Rect(0f, 0f, size.width, size.height))
            addRoundRect(RoundRect(rect, CornerRadius(cornerRadius)))
            fillType = PathFillType.EvenOdd
        }
        drawPath(overlayPath, Color.Black.copy(alpha = 0.6f))

        // Scanning area border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.2f),
            topLeft = Offset(rect.left, rect.top),
            size = Size(scannerSize, scannerSize),
            cornerRadius = CornerRadius(cornerRadius),
            style = Stroke(width = 1.dp.toPx())
        )

        // Corner accents
        val cornerLength = 28.dp.toPx()
        val strokeWidth = 3.dp.toPx()
        val accentColor = Color(0xFF4FC3F7) // Light blue accent

        // Top-left
        drawLine(accentColor, Offset(rect.left, rect.top + cornerRadius / 2), Offset(rect.left, rect.top + cornerLength), strokeWidth, StrokeCap.Round)
        drawLine(accentColor, Offset(rect.left + cornerRadius / 2, rect.top), Offset(rect.left + cornerLength, rect.top), strokeWidth, StrokeCap.Round)

        // Top-right
        drawLine(accentColor, Offset(rect.right, rect.top + cornerRadius / 2), Offset(rect.right, rect.top + cornerLength), strokeWidth, StrokeCap.Round)
        drawLine(accentColor, Offset(rect.right - cornerRadius / 2, rect.top), Offset(rect.right - cornerLength, rect.top), strokeWidth, StrokeCap.Round)

        // Bottom-left
        drawLine(accentColor, Offset(rect.left, rect.bottom - cornerRadius / 2), Offset(rect.left, rect.bottom - cornerLength), strokeWidth, StrokeCap.Round)
        drawLine(accentColor, Offset(rect.left + cornerRadius / 2, rect.bottom), Offset(rect.left + cornerLength, rect.bottom), strokeWidth, StrokeCap.Round)

        // Bottom-right
        drawLine(accentColor, Offset(rect.right, rect.bottom - cornerRadius / 2), Offset(rect.right, rect.bottom - cornerLength), strokeWidth, StrokeCap.Round)
        drawLine(accentColor, Offset(rect.right - cornerRadius / 2, rect.bottom), Offset(rect.right - cornerLength, rect.bottom), strokeWidth, StrokeCap.Round)

        // Animated scan line
        val scanLineY = rect.top + (rect.height * scanLineProgress)
        drawLine(
            color = accentColor.copy(alpha = 0.6f),
            start = Offset(rect.left + 8.dp.toPx(), scanLineY),
            end = Offset(rect.right - 8.dp.toPx(), scanLineY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun openUrl(context: Context, value: String) {
    val urlString = when {
        Patterns.WEB_URL.matcher(value).matches() -> {
            if (value.startsWith("http://") || value.startsWith("https://")) value
            else "https://$value"
        }
        else -> {
            // QRコードの中身がURLでない場合はトーストで表示
            Toast.makeText(context, value, Toast.LENGTH_LONG).show()
            return
        }
    }

    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(urlString))
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "URLを開けませんでした: $urlString", Toast.LENGTH_SHORT).show()
    }
}
