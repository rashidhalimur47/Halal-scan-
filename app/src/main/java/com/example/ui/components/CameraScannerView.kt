package com.example.ui.components

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import com.example.BuildConfig
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.EmeraldLight
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.ui.draw.shadow
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

enum class ScannerMode {
    BARCODE,
    OCR_INGREDIENTS,
    DOCUMENT
}

@Composable
fun CameraScannerView(
    mode: ScannerMode,
    isTorchOn: Boolean,
    zoomRatio: Float = 1.0f,
    onBarcodeDetected: (String) -> Unit,
    onOcrTextDetected: (String) -> Unit,
    onLowLightDetected: (Boolean) -> Unit = {},
    onCaptureClick: ((ImageCapture) -> Unit)? = null,
    onGalleryClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var camera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var cameraExecutor by remember { mutableStateOf(Executors.newSingleThreadExecutor()) }
    var activeBarcodeScanner by remember { mutableStateOf<BarcodeScanner?>(null) }

    // Tap-to-focus animation state
    var tapFocusPoint by remember { mutableStateOf<Offset?>(null) }
    var showFocusRing by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        if (cameraExecutor.isShutdown) {
            cameraExecutor = Executors.newSingleThreadExecutor()
        }
        onDispose {
            try {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get()?.unbindAll()
                }
            } catch (_: Exception) {
                // Ignore if provider not initialized yet
            }
            try {
                activeBarcodeScanner?.close()
                activeBarcodeScanner = null
            } catch (_: Exception) {
                // Ignore ML Kit close errors during teardown
            }
            try {
                if (!cameraExecutor.isShutdown) {
                    cameraExecutor.shutdown()
                }
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(mode, previewView, lifecycleOwner) {
        val currentPreviewView = previewView ?: return@LaunchedEffect
        activeBarcodeScanner?.close()
        val scannerOptions = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39
            )
            .build()
        val scanner = BarcodeScanning.getClient(scannerOptions)
        activeBarcodeScanner = scanner
        bindCameraUseCases(
            context = context,
            lifecycleOwner = lifecycleOwner,
            previewView = currentPreviewView,
            cameraExecutor = cameraExecutor,
            barcodeScanner = scanner,
            onBarcodeDetected = onBarcodeDetected,
            onLowLightDetected = onLowLightDetected,
            onCameraReady = { cameraInstance, captureInstance ->
                camera = cameraInstance
                imageCapture = captureInstance
            }
        )
    }

    // Torch control
    LaunchedEffect(isTorchOn, camera) {
        try {
            camera?.cameraControl?.enableTorch(isTorchOn)
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.w("CameraScannerView", "Torch toggle failed", e)
        }
    }

    // Zoom control
    LaunchedEffect(zoomRatio, camera) {
        try {
            camera?.cameraControl?.setZoomRatio(zoomRatio)
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.w("CameraScannerView", "Zoom update failed", e)
        }
    }

    // Dismiss focus ring after 1.2s
    LaunchedEffect(tapFocusPoint) {
        if (tapFocusPoint != null) {
            showFocusRing = true
            delay(1200)
            showFocusRing = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(previewView, camera) {
                detectTapGestures { offset ->
                    val pv = previewView ?: return@detectTapGestures
                    val cam = camera ?: return@detectTapGestures

                    tapFocusPoint = offset

                    try {
                        val factory = SurfaceOrientedMeteringPointFactory(
                            pv.width.toFloat().coerceAtLeast(1f),
                            pv.height.toFloat().coerceAtLeast(1f)
                        )
                        val point = factory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                        cam.cameraControl.startFocusAndMetering(action)
                    } catch (e: Exception) {
                        if (BuildConfig.DEBUG) Log.w("CameraScannerView", "Tap-to-focus failed", e)
                    }
                }
            }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    previewView = this
                }
            }
        )

        // Ultra Modern Viewfinder & Futuristic Scanner Overlay
        ScannerOverlay(mode = mode)

        // Tap to Focus Ring Graphic (converted cleanly from raw pixels to dp)
        val focusPt = tapFocusPoint
        if (showFocusRing && focusPt != null) {
            val density = LocalDensity.current
            val focusXdp = with(density) { focusPt.x.toDp() }
            val focusYdp = with(density) { focusPt.y.toDp() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(
                        start = (focusXdp - 34.dp).coerceAtLeast(0.dp),
                        top = (focusYdp - 34.dp).coerceAtLeast(0.dp)
                    )
                    .size(68.dp)
            ) {
                FocusRingIndicator()
            }
        }

        // Shutter & Gallery Controls Overlay for OCR Mode (Ingredients)
        if (mode == ScannerMode.OCR_INGREDIENTS) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 50.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(0.85f),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Gallery Button
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A).copy(alpha = 0.85f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                            .clickable { onGalleryClick?.invoke() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Select Ingredients from Gallery",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Central Capture Shutter
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f))
                            .border(4.dp, Color.White, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                imageCapture?.let { onCaptureClick?.invoke(it) }
                            }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    }

                    // Safe symmetry spacing
                    Spacer(modifier = Modifier.size(56.dp))
                }
            }
        }
    }
}

@Composable
private fun FocusRingIndicator() {
    val transition = rememberInfiniteTransition(label = "focus_pulse")
    val scale by transition.animateFloat(
        initialValue = 1.15f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_scale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .border(2.5.dp, EmeraldLight.copy(alpha = alpha), CircleShape)
    )
}

private fun bindCameraUseCases(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    cameraExecutor: java.util.concurrent.ExecutorService,
    barcodeScanner: BarcodeScanner,
    onBarcodeDetected: (String) -> Unit,
    onLowLightDetected: (Boolean) -> Unit,
    onCameraReady: (Camera, ImageCapture?) -> Unit
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
    cameraProviderFuture.addListener({
        try {
            if (lifecycleOwner.lifecycle.currentState == androidx.lifecycle.Lifecycle.State.DESTROYED || cameraExecutor.isShutdown) {
                return@addListener
            }
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            var frameCount = 0

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                try {
                    frameCount++
                    if (frameCount % 15 == 0) {
                        checkLuminance(imageProxy, onLowLightDetected)
                    }
                    // Strictly process only retail product barcodes during live preview.
                    processBarcodeImage(imageProxy, barcodeScanner, onBarcodeDetected)
                } catch (e: Exception) {
                    try {
                        imageProxy.close()
                    } catch (_: Exception) {}
                }
            }

            cameraProvider.unbindAll()
            var activeCapture: ImageCapture? = imageCapture
            val cam = try {
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis,
                    imageCapture
                )
            } catch (e: Exception) {
                // Low-end / legacy camera hardware might not support simultaneous ImageCapture + ImageAnalysis
                try {
                    cameraProvider.unbindAll()
                    activeCapture = null
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                } catch (fallbackExc: Exception) {
                    if (BuildConfig.DEBUG) Log.w("CameraScannerView", "Camera fallback bind failed", fallbackExc)
                    null
                }
            }
            if (cam != null) {
                onCameraReady(cam, activeCapture)
            }
        } catch (exc: Exception) {
            if (BuildConfig.DEBUG) Log.w("CameraScannerView", "Camera provider listener failed", exc)
        }
    }, ContextCompat.getMainExecutor(context))
}

@OptIn(ExperimentalGetImage::class)
private fun checkLuminance(imageProxy: ImageProxy, onLowLightDetected: (Boolean) -> Unit) {
    try {
        val plane = imageProxy.planes.firstOrNull() ?: return
        val buffer = plane.buffer
        val data = ByteArray(buffer.remaining().coerceAtMost(1024))
        buffer.get(data)
        var total = 0L
        for (b in data) {
            total += (b.toInt() and 0xFF)
        }
        val avg = total / data.size.coerceAtLeast(1)
        onLowLightDetected(avg < 45)
    } catch (e: Exception) {
        // Ignored
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processBarcodeImage(
    imageProxy: ImageProxy,
    scanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    onDetected: (String) -> Unit
) {
    try {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
            val image = InputImage.fromMediaImage(mediaImage, rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    for (barcode in barcodes) {
                        val rawValue = barcode.rawValue
                        if (!rawValue.isNullOrBlank()) {
                            // FILTER: Only detect barcode if it is inside the viewfinder zone
                            val rect = barcode.boundingBox
                            val shouldScan = if (rect != null) {
                                val w = imageProxy.width
                                val h = imageProxy.height
                                val cx = rect.centerX()
                                val cy = rect.centerY()
                                
                                val (userX, userY) = when (rotationDegrees) {
                                    90 -> Pair(cy.toFloat(), (w - cx).toFloat())
                                    270 -> Pair((h - cy).toFloat(), cx.toFloat())
                                    180 -> Pair((w - cx).toFloat(), (h - cy).toFloat())
                                    else -> Pair(cx.toFloat(), cy.toFloat())
                                }
                                
                                val userWidth = if (rotationDegrees == 90 || rotationDegrees == 270) h else w
                                val userHeight = if (rotationDegrees == 90 || rotationDegrees == 270) w else h
                                
                                val vWidth = userWidth * 0.85f
                                val vHeight = userHeight * 0.35f
                                val vLeft = (userWidth - vWidth) / 2f
                                val vTop = (userHeight - vHeight) / 2.30f
                                val vRight = vLeft + vWidth
                                val vBottom = vTop + vHeight
                                
                                userX in vLeft..vRight && userY in vTop..vBottom
                            } else {
                                true
                            }

                            if (shouldScan) {
                                onDetected(rawValue)
                                break
                            }
                        }
                    }
                }
                .addOnFailureListener {
                    // Ignore frame failure
                }
                .addOnCompleteListener {
                    try {
                        imageProxy.close()
                    } catch (e: Exception) {
                        // ignore
                    }
                }
        } else {
            imageProxy.close()
        }
    } catch (e: Exception) {
        try {
            imageProxy.close()
        } catch (_: Exception) {}
    }
}

@Composable
private fun ScannerOverlay(
    mode: ScannerMode
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cyber_islamic_scanner_anim")
    
    // Dynamic Spring Animations for Adaptive Viewfinder Frame
    val targetWidthRatio = 0.85f
    val targetHeightRatio = 0.35f
    val targetTopRatio = 2.30f
    val targetCornerRadius = 20.dp

    val animatedWidthRatio by animateFloatAsState(
        targetValue = targetWidthRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "adaptive_width"
    )
    val animatedHeightRatio by animateFloatAsState(
        targetValue = targetHeightRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "adaptive_height"
    )
    val animatedTopRatio by animateFloatAsState(
        targetValue = targetTopRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "adaptive_top"
    )
    val animatedCornerDp by animateDpAsState(
        targetValue = targetCornerRadius,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "adaptive_corner"
    )

    // Primary Emerald Laser Motion
    val laserPositionPrimary by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_primary"
    )

    // Secondary Gold Laser Harmonic Phase (Offset for depth)
    val laserPositionSecondary by infiniteTransition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(2300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_secondary"
    )

    // Magnetic Corner Breathing Pulse
    val cornerPulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "corner_pulse"
    )

    // Subtle Corner Glow Aura Breathing
    val cornerGlow by infiniteTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "corner_glow"
    )

    // Emitter particle sparkle
    val sparklePulse by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_pulse"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            // 1. FULL-SCREEN OPEN CAMERA: Only subtle gradient at top and bottom for UI legibility
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF030712).copy(alpha = 0.55f),
                        Color.Transparent,
                        Color.Transparent,
                        Color(0xFF030712).copy(alpha = 0.65f)
                    ),
                    startY = 0f,
                    endY = canvasHeight
                ),
                size = Size(canvasWidth, canvasHeight)
            )

            // Calculate Smooth Spring-Interpolated 4-Corner Dimensions
            val rectWidth = canvasWidth * animatedWidthRatio
            val rectHeight = canvasHeight * animatedHeightRatio

            val left = (canvasWidth - rectWidth) / 2f
            val top = (canvasHeight - rectHeight) / animatedTopRatio
            val right = left + rectWidth
            val bottom = top + rectHeight
            val cornerRadiusPx = animatedCornerDp.toPx()

            val goldColor = Color(0xFFF59E0B) // Warm elegant Gold
            val whiteColor = Color.White.copy(alpha = 0.85f)

            // 2. SMART 4-CORNER FLOATING RETICLE LINES [   ]
            val cornerArmLength = (30 * cornerPulse).dp.toPx()
            val bracketThickness = 2.5.dp.toPx()

            // Soft golden outer halo glow around the scanning box frame
            drawRoundRect(
                color = goldColor.copy(alpha = cornerGlow * 0.15f),
                topLeft = Offset(left - 4.dp.toPx(), top - 4.dp.toPx()),
                size = Size(rectWidth + 8.dp.toPx(), rectHeight + 8.dp.toPx()),
                cornerRadius = CornerRadius(cornerRadiusPx + 4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            // --- TOP-LEFT CORNER (Warm Gold) ---
            val pathTopLeft = Path().apply {
                moveTo(left, top + cornerArmLength)
                lineTo(left, top + cornerRadiusPx)
                quadraticBezierTo(left, top, left + cornerRadiusPx, top)
                lineTo(left + cornerArmLength, top)
            }
            drawPath(pathTopLeft, goldColor, style = Stroke(width = bracketThickness, cap = StrokeCap.Round))

            // --- TOP-RIGHT CORNER (Warm Gold) ---
            val pathTopRight = Path().apply {
                moveTo(right, top + cornerArmLength)
                lineTo(right, top + cornerRadiusPx)
                quadraticBezierTo(right, top, right - cornerRadiusPx, top)
                lineTo(right - cornerArmLength, top)
            }
            drawPath(pathTopRight, goldColor, style = Stroke(width = bracketThickness, cap = StrokeCap.Round))

            // --- BOTTOM-LEFT CORNER (Warm Gold) ---
            val pathBottomLeft = Path().apply {
                moveTo(left, bottom - cornerArmLength)
                lineTo(left, bottom - cornerRadiusPx)
                quadraticBezierTo(left, bottom, left + cornerRadiusPx, bottom)
                lineTo(left + cornerArmLength, bottom)
            }
            drawPath(pathBottomLeft, goldColor, style = Stroke(width = bracketThickness, cap = StrokeCap.Round))

            // --- BOTTOM-RIGHT CORNER (Warm Gold) ---
            val pathBottomRight = Path().apply {
                moveTo(right, bottom - cornerArmLength)
                lineTo(right, bottom - cornerRadiusPx)
                quadraticBezierTo(right, bottom, right - cornerRadiusPx, bottom)
                lineTo(right - cornerArmLength, bottom)
            }
            drawPath(pathBottomRight, goldColor, style = Stroke(width = bracketThickness, cap = StrokeCap.Round))

            // Thin white frame line connecting them at lower opacity
            drawRoundRect(
                color = Color.White.copy(alpha = 0.12f),
                topLeft = Offset(left, top),
                size = Size(rectWidth, rectHeight),
                cornerRadius = CornerRadius(cornerRadiusPx),
                style = Stroke(width = 1.dp.toPx())
            )

            // 3. PRECISION CENTER CROSSHAIR
            val centerX = left + rectWidth / 2f
            val centerY = top + rectHeight / 2f
            val crosshairSize = 8.dp.toPx()
            drawLine(Color.White.copy(alpha = 0.25f), Offset(centerX - crosshairSize, centerY), Offset(centerX + crosshairSize, centerY), 1.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.25f), Offset(centerX, centerY - crosshairSize), Offset(centerX, centerY + crosshairSize), 1.dp.toPx(), StrokeCap.Round)

            // 4. FLOATING SINGLE ULTRA-THIN ELEGANT WARM GOLDEN LASER THREAD SWEEP
            val laserY = top + (rectHeight * laserPositionPrimary)

            // Faint, ambient trailing golden light plume
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        goldColor.copy(alpha = 0.0f),
                        goldColor.copy(alpha = 0.10f),
                        goldColor.copy(alpha = 0.0f)
                    ),
                    startY = laserY - 14.dp.toPx(),
                    endY = laserY + 14.dp.toPx()
                ),
                topLeft = Offset(left + 8.dp.toPx(), laserY - 14.dp.toPx()),
                size = Size(rectWidth - 16.dp.toPx(), 28.dp.toPx())
            )

            // Radiant Ultra-Thin Thread Core
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        goldColor.copy(alpha = 0.55f),
                        Color.White,
                        goldColor.copy(alpha = 0.55f),
                        Color.Transparent
                    )
                ),
                start = Offset(left + 12.dp.toPx(), laserY),
                end = Offset(right - 12.dp.toPx(), laserY),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
