package com.example.ui.screens.scanner

import android.Manifest
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dangerous
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import com.example.ui.components.SkeuoButton
import com.example.ui.components.SkeuoIconButton
import com.example.ui.components.SkeuoOutlinedButton
import com.example.ui.components.SkeuoTextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import kotlinx.coroutines.delay
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.ui.components.CameraScannerView
import com.example.ui.components.ScannerMode
import com.example.ui.screens.premium.PremiumPaywallScreen
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.viewmodel.ScanUiState
import com.example.ui.viewmodel.ScanViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.core.content.ContextCompat
import java.io.File
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ScannerScreen(
    viewModel: ScanViewModel,
    onNavigateToResult: (ProductAnalysisResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scannerMode by viewModel.scannerMode.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val remainingDailyScans by viewModel.remainingDailyScans.collectAsStateWithLifecycle()

    val showSettingsPage by viewModel.showSettings.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshScanQuota()
    }

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var isLowLightDetected by remember { mutableStateOf(false) }
    var quickPreviewResult by remember { mutableStateOf<ProductAnalysisResult?>(null) }
    var isCameraActive by rememberSaveable { mutableStateOf(false) }

    var showManualInputDialog by remember { mutableStateOf(false) }
    var manualInputBarcode by remember { mutableStateOf("") }
    var manualInputIngredients by remember { mutableStateOf("") }

    val cameraPermissionState = rememberPermissionState(permission = Manifest.permission.CAMERA)

    // Android Photo Picker for Gallery Upload Scan (zero broad storage permissions)
    val galleryImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            if (!viewModel.canUserScan()) {
                viewModel.openQuotaDialog()
            } else {
                viewModel.analyzeGalleryImage(context, uri)
            }
        }
    }

    // Android Photo Picker for Ingredients Gallery OCR Analysis
    val ingredientsGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            if (!viewModel.canUserScan()) {
                viewModel.openQuotaDialog()
            } else {
                viewModel.analyzeImageForIngredients(context, uri)
            }
        }
    }

    // Camera launcher for taking a photo of ingredients list
    var tempPhotoUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val tempPhotoUri = tempPhotoUriString?.let { Uri.parse(it) }
    val takeIngredientsPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        if (success) {
            tempPhotoUri?.let { uri ->
                if (!viewModel.canUserScan()) {
                    viewModel.openQuotaDialog()
                } else {
                    viewModel.analyzeImageForIngredients(context, uri)
                }
            }
        }
    }

    fun createTempPhotoUri(): Uri {
        val cameraTempDir = File(context.cacheDir, "camera_temp").apply { mkdirs() }
        cameraTempDir.listFiles()?.forEach { staleFile ->
            if (System.currentTimeMillis() - staleFile.lastModified() > 10 * 60 * 1000L) {
                staleFile.delete()
            }
        }
        val tempFile = File.createTempFile("temp_ing_", ".jpg", cameraTempDir)
        return androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    // Trigger Haptic/Sound Feedback based on user preferences & Show Quick Preview on Success
    LaunchedEffect(uiState) {
        if (uiState is ScanUiState.Success) {
            val result = (uiState as ScanUiState.Success).result
            if (userProfile.vibrationOnScan) {
                try {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                } catch (_: Exception) {
                    // Ignore if haptic not supported
                }
            }
            if (userProfile.soundOnScan) {
                try {
                    val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
                    toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 90)
                    kotlinx.coroutines.delay(140)
                    toneGen.release()
                } catch (_: Exception) {
                    // Ignore if audio device unavailable
                }
            }
            quickPreviewResult = result
        } else if (uiState is ScanUiState.Error) {
            val error = (uiState as ScanUiState.Error)
            if (error.message.contains("limit", ignoreCase = true)) {
                viewModel.resetState()
                viewModel.openQuotaDialog()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        if (cameraPermissionState.status.isGranted && isCameraActive) {
            CameraScannerView(
                mode = scannerMode,
                isTorchOn = isTorchOn,
                zoomRatio = zoomRatio,
                onBarcodeDetected = { barcode ->
                    if (uiState is ScanUiState.Idle && quickPreviewResult == null) {
                        if (!viewModel.canUserScan()) {
                            isCameraActive = false
                            viewModel.openQuotaDialog()
                        } else {
                            viewModel.onBarcodeScanned(barcode)
                        }
                    }
                },
                onOcrTextDetected = { ocrText ->
                    if (uiState is ScanUiState.Idle && quickPreviewResult == null) {
                        if (!viewModel.canUserScan()) {
                            isCameraActive = false
                            viewModel.openQuotaDialog()
                        } else {
                            viewModel.onOcrTextCaptured(ocrText)
                        }
                    }
                },
                onLowLightDetected = { lowLight ->
                    isLowLightDetected = lowLight
                },
                onCaptureClick = { captureUseCase ->
                    if (!viewModel.canUserScan()) {
                        isCameraActive = false
                        viewModel.openQuotaDialog()
                    } else {
                        val cameraTempDir = File(context.cacheDir, "camera_temp").apply { mkdirs() }
                        val cacheFile = File(cameraTempDir, "captured_ingredients_${System.currentTimeMillis()}.jpg")
                        val outputOptions = ImageCapture.OutputFileOptions.Builder(cacheFile).build()
                        viewModel.setUiState(ScanUiState.Loading("Capturing ingredients image..."))
                        captureUseCase.takePicture(
                            outputOptions,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    val savedUri = Uri.fromFile(cacheFile)
                                    viewModel.analyzeImageForIngredients(context, savedUri)
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    cacheFile.delete()
                                    viewModel.setUiState(ScanUiState.Error("Failed to capture image: ${exception.message}"))
                                }
                            }
                        )
                    }
                },
                onGalleryClick = {
                    if (!viewModel.canUserScan()) {
                        viewModel.openQuotaDialog()
                    } else {
                        ingredientsGalleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Permission Request or Welcome Landing State with modern glass layout
            CameraPermissionRequestView(
                isPermissionGranted = cameraPermissionState.status.isGranted,
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                onStartScannerClick = {
                    if (viewModel.canUserScan()) {
                        isCameraActive = true
                    } else {
                        viewModel.openQuotaDialog()
                    }
                },
                onManualInputClick = {
                    if (!viewModel.canUserScan()) {
                        viewModel.openQuotaDialog()
                    } else {
                        showManualInputDialog = true
                    }
                },
                onGalleryPickClick = {
                    if (!viewModel.canUserScan()) {
                        viewModel.openQuotaDialog()
                    } else {
                        galleryImagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                },
                onOpenPremium = { viewModel.openPaywall() }
            )
        }

        // --- TOP FLOATING GLASS HEADER ---
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Main Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand Badge / Back Button
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF0E1A22).copy(alpha = 0.90f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable {
                                if (isCameraActive) {
                                    isCameraActive = false
                                } else if (!isPremium) {
                                    viewModel.openPaywall()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        if (isCameraActive) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Exit Scanner",
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isCameraActive) "Exit Scanner" else "Halal Scanner",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.1.sp
                        )

                        if (!isPremium && !isCameraActive) {
                            Spacer(modifier = Modifier.width(7.dp))
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (remainingDailyScans > 0) Color(0xFF10B981) else Color(0xFFEF4444))
                                    .clickable { viewModel.openQuotaDialog() }
                                    .testTag("free_scan_counter_badge"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$remainingDailyScans",
                                    color = if (remainingDailyScans > 0) Color(0xFF032216) else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 12.sp
                                )
                            }
                        }
                    }
                }

                // Action Controls Group
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Matte Pro Upgrade Button - hidden when premium
                    if (!isPremium) {
                        SkeuoIconButton(
                            onClick = { viewModel.openPaywall() },
                            isDarkSurface = true,
                            containerColor = Color(0xFF1F2B24),
                            contentColor = Color(0xFFF59E0B),
                            capSize = 40.dp,
                            modifier = Modifier.testTag("diamond_pro_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WorkspacePremium,
                                contentDescription = "Upgrade to Pro",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Torch
                    if (isCameraActive) {
                        GlassActionButton(
                            icon = if (isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flashlight",
                            isActive = isTorchOn,
                            activeTint = GoldLight,
                            onClick = { viewModel.toggleTorch() }
                        )
                    }

                    // Manual Search
                    GlassActionButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Manual Search",
                        testTag = "manual_input_button",
                        onClick = {
                            if (!viewModel.canUserScan()) {
                                viewModel.openQuotaDialog()
                            } else {
                                showManualInputDialog = true
                            }
                        }
                    )

                    // Settings Page
                    GlassActionButton(
                        icon = Icons.Default.Settings,
                        contentDescription = "Settings",
                        testTag = "settings_button",
                        onClick = { viewModel.openSettings() }
                    )
                }
            }

            if (isCameraActive) {
                Spacer(modifier = Modifier.height(14.dp))
                // Mode Selector Segmented Control
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .background(Color(0xFF0F172A).copy(alpha = 0.85f), RoundedCornerShape(50))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val modes = listOf(
                        ScannerMode.BARCODE to "Barcode",
                        ScannerMode.OCR_INGREDIENTS to "Ingredients"
                    )
                    modes.forEach { (modeOption, label) ->
                        val isSelected = (modeOption == scannerMode)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isSelected) {
                                        Brush.verticalGradient(listOf(Color(0xFF14C88B), Color(0xFF0E9F6E)))
                                    } else {
                                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                    }
                                )
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 0.8.dp,
                                            color = Color.White.copy(alpha = 0.22f),
                                            shape = RoundedCornerShape(50)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    viewModel.setScannerMode(modeOption)
                                }
                                .padding(horizontal = 28.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.70f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.3.sp
                            )
                        }
                    }
                }
                if (scannerMode == ScannerMode.OCR_INGREDIENTS || selectedCategory == ProductCategory.PHARMACEUTICALS) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0F172A).copy(alpha = 0.80f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "Capture only ingredients list — avoid personal prescription labels",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Low-Light Suggestion Banner
        AnimatedVisibility(
            visible = isLowLightDetected && !isTorchOn && isCameraActive,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 135.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF1E293B).copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldLight.copy(alpha = 0.8f)),
                shadowElevation = 10.dp,
                modifier = Modifier.clickable { viewModel.toggleTorch() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Low light detected • Tap to turn on torch",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // --- BOTTOM FLOATING CONTROLS ---
        AnimatedVisibility(
            visible = isCameraActive && cameraPermissionState.status.isGranted,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Guidance Pill with Soft Glowing Blur
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0B111A).copy(alpha = 0.75f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                ) {
                    Text(
                        text = "Point camera at a product barcode to scan",
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // --- LOADING MODAL OVERLAY ---
        AnimatedVisibility(
            visible = uiState is ScanUiState.Loading,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val message = (uiState as? ScanUiState.Loading)?.message ?: "Analyzing product with AI Engine..."
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0B132B).copy(alpha = 0.96f),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF10B981).copy(alpha = 0.8f)),
                shadowElevation = 24.dp,
                modifier = Modifier.padding(32.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ShariahScanlightLoader(
                        modifier = Modifier.size(100.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = message,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // --- INSTANT RESULT QUICK PREVIEW CARD ---
        AnimatedVisibility(
            visible = quickPreviewResult != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            quickPreviewResult?.let { result ->
                ModernQuickResultCard(
                    result = result,
                    onViewFullDetails = {
                        val res = quickPreviewResult
                        quickPreviewResult = null
                        viewModel.resetState()
                        if (res != null) {
                            onNavigateToResult(res)
                        }
                    },
                    onDismiss = {
                        quickPreviewResult = null
                        viewModel.resetState()
                    }
                )
            }
        }

        // --- ERROR DIALOG ---
        if (uiState is ScanUiState.Error) {
            val error = uiState as ScanUiState.Error
            if (!error.message.contains("limit", ignoreCase = true)) {
                if (error.barcode != null) {
                    com.example.ui.components.GlassDialog(
                        onDismissRequest = { viewModel.resetState() },
                        hasLeafBadge = true,
                        testTag = "barcode_not_found_dialog"
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(com.example.ui.theme.EmeraldPrimary.copy(alpha = 0.14f))
                                .border(1.dp, com.example.ui.theme.EmeraldPrimary.copy(alpha = 0.38f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                tint = com.example.ui.theme.EmeraldPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Product Not Found",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 19.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Barcode: ${error.barcode}",
                            fontSize = 12.sp,
                            color = com.example.ui.theme.MintGreenGlow,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "This product was not found in Open Food Facts or USDA FoodData Central. For accurate verification, take a clear photo of the ingredients list on the packaging.",
                            fontSize = 13.sp,
                            color = Color(0xFFE2E8F0),
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Bubbly 3D Primary Button: Scan Ingredients with Camera
                        com.example.ui.components.Bubbly3DButton(
                            text = "Scan Ingredients with Camera",
                            onClick = {
                                viewModel.resetState()
                                val uri = createTempPhotoUri()
                                tempPhotoUriString = uri.toString()
                                takeIngredientsPhotoLauncher.launch(uri)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "camera_scan_ingredients_button"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Secondary Actions: Gallery and Manual Input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            com.example.ui.components.FrostedGlassButton(
                                text = "Gallery",
                                onClick = {
                                    if (!viewModel.canUserScan()) {
                                        viewModel.openQuotaDialog()
                                    } else {
                                        viewModel.resetState()
                                        ingredientsGalleryPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "gallery_scan_button"
                            )

                            com.example.ui.components.FrostedGlassButton(
                                text = "Search by Name",
                                onClick = {
                                    if (!viewModel.canUserScan()) {
                                        viewModel.openQuotaDialog()
                                    } else {
                                        viewModel.resetState()
                                        showManualInputDialog = true
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "manual_search_button"
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        SkeuoTextButton(
                            onClick = {
                                val b = error.barcode
                                viewModel.resetState()
                                viewModel.analyzeBarcodeWithAi(b)
                            },
                            isDarkSurface = true,
                            contentColor = com.example.ui.theme.NeonLimeBright,
                            modifier = Modifier.fillMaxWidth().testTag("ai_deep_lookup_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.NeonLimeBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "AI Deep Search Lookup",
                                    fontSize = 12.sp,
                                    color = com.example.ui.theme.NeonLimeBright,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        SkeuoTextButton(
                            onClick = { viewModel.resetState() },
                            isDarkSurface = true,
                            contentColor = Color(0xFFCBD5E1),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Cancel",
                                color = Color(0xFFCBD5E1),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                AlertDialog(
                    onDismissRequest = { viewModel.resetState() },
                    containerColor = Color(0xFF0F172A),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Dangerous,
                            contentDescription = null,
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(32.dp)
                        )
                    },
                    title = {
                        Text(
                            text = "Analysis Failed",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = error.message,
                                fontSize = 14.sp,
                                color = Color(0xFFCBD5E1),
                                lineHeight = 22.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Text(
                                text = "Please try capturing the packaging ingredients list again or choose another image from your gallery:",
                                fontSize = 13.sp,
                                color = Color(0xFF94A3B8),
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SkeuoButton(
                                    onClick = {
                                        viewModel.resetState()
                                        ingredientsGalleryPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    containerColor = Color(0xFF334155),
                                    contentColor = Color.White,
                                    shape = RoundedCornerShape(50),
                                    depth = 2.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Gallery", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }

                                SkeuoButton(
                                    onClick = {
                                        viewModel.resetState()
                                        val uri = createTempPhotoUri()
                                        tempPhotoUriString = uri.toString()
                                        takeIngredientsPhotoLauncher.launch(uri)
                                    },
                                    containerColor = Color(0xFF10B981),
                                    contentColor = Color.White,
                                    shape = RoundedCornerShape(50),
                                    depth = 2.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Retake", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))

                            SkeuoTextButton(
                                onClick = { viewModel.resetState() },
                                isDarkSurface = true,
                                contentColor = Color(0xFFCBD5E1),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cancel", color = Color(0xFFCBD5E1), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    },
                    confirmButton = {}
                )
            }
        }
    }

        // --- MANUAL SEARCH DIALOG ---
        if (showManualInputDialog) {
            var selectedTab by remember { mutableIntStateOf(0) }
            AlertDialog(
                onDismissRequest = { showManualInputDialog = false },
                containerColor = Color(0xFF0F172A),
                title = {
                    Text(
                        text = "Search Product",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                },
                text = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color(0xFF1E293B),
                            contentColor = Color(0xFF10B981),
                            indicator = { tabPositions ->
                                TabRowDefaults.SecondaryIndicator(
                                    Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    color = Color(0xFF10B981)
                                )
                            },
                            modifier = Modifier.clip(RoundedCornerShape(12.dp))
                        ) {
                            Tab(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                text = { Text("Barcode Number", fontWeight = FontWeight.SemiBold, color = Color.White) }
                            )
                            Tab(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                text = { Text("Ingredients Text", fontWeight = FontWeight.SemiBold, color = Color.White) }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (selectedTab == 0) {
                            OutlinedTextField(
                                value = manualInputBarcode,
                                onValueChange = { manualInputBarcode = it },
                                label = { Text("UPC / EAN Barcode") },
                                placeholder = { Text("e.g. 5449000000996", color = Color(0xFF64748B)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF10B981),
                                    unfocusedBorderColor = Color(0xFF334155),
                                    focusedLabelColor = Color(0xFF10B981),
                                    unfocusedLabelColor = Color(0xFF94A3B8),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(onSearch = {
                                    if (manualInputBarcode.isNotBlank()) {
                                        showManualInputDialog = false
                                        if (!viewModel.canUserScan()) {
                                            viewModel.openQuotaDialog()
                                        } else {
                                            viewModel.analyzeBarcode(manualInputBarcode)
                                        }
                                    }
                                }),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_barcode_input")
                            )
                        } else {
                            OutlinedTextField(
                                value = manualInputIngredients,
                                onValueChange = { manualInputIngredients = it },
                                label = { Text("Paste Ingredient Composition") },
                                placeholder = {
                                    Text("e.g. Sugar, Water, Gelatin, E120, Emulsifier (E471), Citric acid...", color = Color(0xFF64748B))
                                },
                                maxLines = 5,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF10B981),
                                    unfocusedBorderColor = Color(0xFF334155),
                                    focusedLabelColor = Color(0xFF10B981),
                                    unfocusedLabelColor = Color(0xFF94A3B8),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .testTag("manual_ingredients_input")
                            )
                        }
                    }
                },
                confirmButton = {
                    SkeuoButton(
                        onClick = {
                            if (!viewModel.canUserScan()) {
                                showManualInputDialog = false
                                viewModel.openQuotaDialog()
                                return@SkeuoButton
                            }
                            showManualInputDialog = false
                            if (selectedTab == 0 && manualInputBarcode.isNotBlank()) {
                                viewModel.analyzeBarcode(manualInputBarcode)
                            } else if (selectedTab == 1 && manualInputIngredients.isNotBlank()) {
                                viewModel.analyzeRawManualIngredients(manualInputIngredients)
                            }
                        },
                        containerColor = Color(0xFF10B981),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(50),
                        depth = 2.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("submit_manual_search")
                    ) {
                        Text("Analyze Now", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    SkeuoTextButton(
                        onClick = { showManualInputDialog = false },
                        isDarkSurface = true,
                        contentColor = Color(0xFFCBD5E1)
                    ) {
                        Text("Cancel", color = Color(0xFFCBD5E1))
                    }
                }
            )
        }

        // --- FULL-PAGE PREFERENCES & SETTINGS ---
        if (false) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFF0F172A)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    // Top App Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkeuoIconButton(
                            onClick = { viewModel.closeSettings() },
                            isDarkSurface = true,
                            containerColor = Color(0xFF1E293B),
                            contentColor = Color.White,
                            capSize = 40.dp
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "Preferences & Settings",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    }

                    // Settings Content
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Premium Subscription Compact Banner
                        val isPremiumUser by viewModel.isPremium.collectAsStateWithLifecycle()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isPremiumUser) Color(0xFF064E3B).copy(alpha = 0.4f) else Color(0xFF1E293B),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isPremiumUser) Color(0xFF10B981).copy(alpha = 0.6f) else Color(0xFFF59E0B).copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    viewModel.closeSettings()
                                    viewModel.openPaywall()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(
                                                if (isPremiumUser) Color(0xFF10B981).copy(alpha = 0.16f) else Color(0xFFF59E0B).copy(alpha = 0.16f),
                                                CircleShape
                                            )
                                            .border(
                                                1.dp,
                                                if (isPremiumUser) Color(0xFF10B981).copy(alpha = 0.4f) else Color(0xFFF59E0B).copy(alpha = 0.4f),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPremiumUser) Icons.Outlined.CheckCircle else Icons.Outlined.WorkspacePremium,
                                            contentDescription = null,
                                            tint = if (isPremiumUser) Color(0xFF34D399) else Color(0xFFFBBF24),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isPremiumUser) "HalalScan Pro Active" else "Upgrade to HalalScan Pro",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = if (isPremiumUser) "Unlimited scans & priority AI active" else "Unlimited scans, fast OCR & Shariah AI",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowBack,
                                    contentDescription = null,
                                    tint = if (isPremiumUser) Color(0xFF10B981) else Color(0xFFF59E0B),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer(rotationZ = 180f)
                                )
                            }
                        }

                        // Preferences Switch Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                // Sound on Scan
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Auditory Scan Beep",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Plays a subtle tone upon successful scan",
                                            fontSize = 11.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                    Switch(
                                        checked = userProfile.soundOnScan,
                                        onCheckedChange = { value ->
                                            viewModel.updateUserProfile(userProfile.copy(soundOnScan = value))
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFF10B981)
                                        )
                                    )
                                }

                                // Divider
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color(0xFF334155).copy(alpha = 0.6f))
                                )

                                // Vibration on Scan
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Haptic Vibration on Scan",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Vibrates device gently when scan completes",
                                            fontSize = 11.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                    Switch(
                                        checked = userProfile.vibrationOnScan,
                                        onCheckedChange = { value ->
                                            viewModel.updateUserProfile(userProfile.copy(vibrationOnScan = value))
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFF10B981)
                                        )
                                    )
                                }
                            }
                        }

                        // Utils & External Links Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                // Share App Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            try {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, "Halal Scan App")
                                                    val shareText = "Scan and verify food ingredients instantly with the Halal Scan app. Download it now: https://play.google.com/store/apps/details?id=${context.packageName}"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share App via"))
                                            } catch (e: Exception) {
                                                android.util.Log.w("ScannerScreen", "Cannot open share chooser: ${e.message}")
                                            }
                                        }
                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFF10B981).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Share App",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Share this app with friends and family",
                                            fontSize = 10.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }

                                // Divider
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(1.dp)
                                        .background(Color(0xFF334155).copy(alpha = 0.6f))
                                )

                                // Rate App Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val rateIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                                            }
                                            try {
                                                context.startActivity(rateIntent)
                                            } catch (e: Exception) {
                                                try {
                                                    context.startActivity(
                                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")).apply {
                                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        }
                                                    )
                                                } catch (ignored: Exception) {}
                                            }
                                        }
                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFFFBBF24).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFBBF24),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Rate App",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "Give us a 5-star rating on Play Store",
                                            fontSize = 10.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }

                                // Divider
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(1.dp)
                                        .background(Color(0xFF334155).copy(alpha = 0.6f))
                                )

                                // Contact Support Row
                                val supportEmail = context.getString(com.example.R.string.support_email)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                                data = Uri.parse("mailto:")
                                                putExtra(Intent.EXTRA_EMAIL, arrayOf(supportEmail))
                                                putExtra(Intent.EXTRA_SUBJECT, "Support: Halal Scan Android App")
                                            }
                                            try {
                                                context.startActivity(Intent.createChooser(emailIntent, "Send Email"))
                                            } catch (_: Exception) {}
                                        }
                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFF38BDF8).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = null,
                                            tint = Color(0xFF38BDF8),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Contact Support",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = supportEmail,
                                            fontSize = 10.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }

                                // Divider
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(1.dp)
                                        .background(Color(0xFF334155).copy(alpha = 0.6f))
                                )

                                // Privacy Policy Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            try {
                                                val privacyIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://halalscanzafrox.netlify.app/")).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                                context.startActivity(privacyIntent)
                                            } catch (e: Exception) {
                                                android.util.Log.w("ScannerScreen", "Cannot open privacy policy: ${e.message}")
                                            }
                                        }
                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(Color(0xFFD8B4FE).copy(alpha = 0.15f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = Color(0xFFD8B4FE),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Privacy Policy",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "https://halalscanzafrox.netlify.app/",
                                            fontSize = 10.sp,
                                            color = Color(0xFF94A3B8)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassActionButton(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean = false,
    activeTint: Color = GoldLight,
    testTag: String? = null,
    onClick: () -> Unit
) {
    SkeuoIconButton(
        onClick = onClick,
        isDarkSurface = true,
        containerColor = if (isActive) activeTint else Color(0xFF1B2A38),
        contentColor = if (isActive) Color(0xFF1E1402) else Color.White,
        capSize = 40.dp,
        modifier = Modifier.then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ModernSegmentChip(
    title: String,
    icon: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (isSelected) {
        SkeuoButton(
            onClick = onClick,
            containerColor = Color(0xFF10B981),
            contentColor = Color.White,
            shape = RoundedCornerShape(50),
            depth = 1.5.dp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            modifier = modifier
        ) {
            Text(text = icon, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    } else {
        SkeuoTextButton(
            onClick = onClick,
            isDarkSurface = true,
            contentColor = Color(0xFFCBD5E1),
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
            modifier = modifier
        ) {
            Text(text = icon, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFCBD5E1)
            )
        }
    }
}

@Composable
private fun ModernZoomButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    SkeuoIconButton(
        onClick = onClick,
        isDarkSurface = true,
        containerColor = if (isSelected) Color(0xFF10B981) else Color(0xFF1E293B),
        contentColor = if (isSelected) Color.White else Color(0xFFCBD5E1),
        capSize = 36.dp
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ModernQuickResultCard(
    result: ProductAnalysisResult,
    onViewFullDetails: () -> Unit,
    onDismiss: () -> Unit
) {
    val (statusColor, statusBg, statusIcon, statusText) = when (result.overallStatus) {
        IngredientStatus.HALAL -> Tuple4(
            Color(0xFF10B981),
            Color(0xFF064E3B).copy(alpha = 0.35f),
            Icons.Outlined.CheckCircle,
            "100% Halal Verified"
        )
        IngredientStatus.HARAM -> Tuple4(
            Color(0xFFEF4444),
            Color(0xFF7F1D1D).copy(alpha = 0.35f),
            Icons.Outlined.Dangerous,
            "Prohibited (Haram)"
        )
        IngredientStatus.MASHBUH -> Tuple4(
            Color(0xFFF59E0B),
            Color(0xFF78350F).copy(alpha = 0.35f),
            Icons.Outlined.WarningAmber,
            "Doubtful (Mashbuh)"
        )
        IngredientStatus.UNKNOWN -> Tuple4(
            Color(0xFF94A3B8),
            Color(0xFF1E293B).copy(alpha = 0.35f),
            Icons.Outlined.HelpOutline,
            "Status Unknown"
        )
    }

    val cardGradient = when (result.overallStatus) {
        IngredientStatus.HALAL -> Brush.verticalGradient(listOf(Color(0xFF032516), Color(0xFF040A07)))
        IngredientStatus.HARAM -> Brush.verticalGradient(listOf(Color(0xFF2C0707), Color(0xFF0E0404)))
        IngredientStatus.MASHBUH -> Brush.verticalGradient(listOf(Color(0xFF2C1C04), Color(0xFF0E0803)))
        else -> Brush.verticalGradient(listOf(Color(0xFF131D31), Color(0xFF080C14)))
    }

    com.example.ui.components.GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        hasLeafBadge = (result.overallStatus == IngredientStatus.HALAL),
        backgroundBrush = cardGradient,
        testTag = "quick_result_card"
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = statusBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.40f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusText,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                SkeuoIconButton(
                    onClick = onDismiss,
                    isDarkSurface = true,
                    containerColor = Color(0xFF16242E),
                    contentColor = Color.White.copy(alpha = 0.85f),
                    capSize = 32.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = result.productName,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!result.brand.isNullOrBlank()) {
                Text(
                    text = "Brand: ${result.brand}",
                    color = com.example.ui.theme.MintGreenGlow,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = result.statusSummary,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 12.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3D Bubbly Action Button
            com.example.ui.components.Bubbly3DButton(
                text = "View Full Details",
                onClick = onViewFullDetails,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "View Details",
                        tint = Color(0xFF032211),
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                buttonHeight = 48.dp,
                testTag = "view_details_button"
            )
        }
    }
}

// Data holder helper for 4 values
private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun FloatingIslamicParticles() {
    val primaryColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.34f)
        // Subtle architectural concentric rings instead of drifting cartoon bokeh circles
        drawCircle(
            color = primaryColor.copy(alpha = 0.06f),
            radius = 120.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = primaryColor.copy(alpha = 0.04f),
            radius = 175.dp.toPx(),
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

@Composable
private fun CameraPermissionRequestView(
    isPermissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onStartScannerClick: () -> Unit,
    onManualInputClick: () -> Unit,
    onGalleryPickClick: () -> Unit,
    onOpenPremium: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        FloatingIslamicParticles()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(70.dp))

            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Camera Permission",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Smart Halal Scanner",
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                letterSpacing = (-0.2).sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Verify food barcodes and packaging ingredients instantly against Islamic Fiqh standards using AI scanning.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp
            )

            Spacer(modifier = Modifier.height(30.dp))

            SkeuoButton(
                onClick = {
                    if (isPermissionGranted) {
                        onStartScannerClick()
                    } else {
                        onRequestPermission()
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(50),
                depth = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("request_camera_permission_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isPermissionGranted) "Start Camera Scan" else "Enable Camera Access",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            SkeuoOutlinedButton(
                onClick = onGalleryPickClick,
                baseColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = RoundedCornerShape(50),
                depth = 1.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("upload_gallery_permission_view")
            ) {
                Icon(
                    imageVector = Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Choose from Gallery",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SkeuoTextButton(
                onClick = onManualInputClick,
                contentColor = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Or type barcode / ingredients manually",
                    color = MaterialTheme.colorScheme.secondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
fun ShariahScanlightLoader(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "shariah_loader")
    
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    val scanlineOffset by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scanline"
    )
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier.size(120.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(70.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                    alpha = 0.15f + (pulseScale - 0.85f) * 0.3f
                }
                .background(Color(0xFF10B981), shape = CircleShape)
        )

        Canvas(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    rotationZ = rotationAngle
                }
        ) {
            val sizePx = size.minDimension
            val rectSize = sizePx * 0.707f
            val center = Offset(size.width / 2, size.height / 2)
            
            drawContext.canvas.save()
            drawContext.canvas.translate(center.x, center.y)
            drawRect(
                color = Color(0xFF10B981),
                topLeft = Offset(-rectSize / 2, -rectSize / 2),
                size = androidx.compose.ui.geometry.Size(rectSize, rectSize),
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.cornerPathEffect(6.dp.toPx())
                )
            )
            drawContext.canvas.restore()

            drawContext.canvas.save()
            drawContext.canvas.translate(center.x, center.y)
            drawContext.canvas.rotate(45f)
            drawRect(
                color = Color(0xFF10B981),
                topLeft = Offset(-rectSize / 2, -rectSize / 2),
                size = androidx.compose.ui.geometry.Size(rectSize, rectSize),
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.cornerPathEffect(6.dp.toPx())
                )
            )
            drawContext.canvas.restore()
            
            drawCircle(
                color = Color(0xFF10B981).copy(alpha = 0.4f),
                radius = 8.dp.toPx()
            )
        }

        Canvas(modifier = Modifier.size(90.dp)) {
            val width = size.width
            val height = size.height
            val y = center.y + (scanlineOffset * (height / 2))
            
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0f),
                        Color(0xFF10B981),
                        Color(0xFF34D399),
                        Color(0xFF10B981),
                        Color(0xFF10B981).copy(alpha = 0f)
                    )
                ),
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 2.dp.toPx()
            )
            
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0.15f),
                        Color(0xFF10B981).copy(alpha = 0f)
                    )
                ),
                topLeft = Offset(0f, if (scanlineOffset > 0) y - 12.dp.toPx() else y),
                size = androidx.compose.ui.geometry.Size(width, 12.dp.toPx())
            )
        }
    }
}
