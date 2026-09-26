package com.example.ui.screens.scanner

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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

    var showSettingsPage by remember { mutableStateOf(false) }
    var showPremiumPaywall by remember { mutableStateOf(false) }

    var zoomRatio by remember { mutableFloatStateOf(1.0f) }
    var isLowLightDetected by remember { mutableStateOf(false) }
    var quickPreviewResult by remember { mutableStateOf<ProductAnalysisResult?>(null) }
    var isCameraActive by rememberSaveable { mutableStateOf(false) }

    var showManualInputDialog by remember { mutableStateOf(false) }
    var manualInputBarcode by remember { mutableStateOf("") }
    var manualInputIngredients by remember { mutableStateOf("") }

    val cameraPermissionState = rememberPermissionState(permission = Manifest.permission.CAMERA)

    // Image Picker for Gallery Upload Scan
    val galleryImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.analyzeGalleryImage(context, uri)
        }
    }

    // Image Picker for Ingredients Gallery OCR Analysis
    val ingredientsGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.analyzeImageForIngredients(context, uri)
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
                viewModel.analyzeImageForIngredients(context, uri)
            }
        }
    }

    fun createTempPhotoUri(): Uri {
        val tempFile = java.io.File.createTempFile("temp_ing_", ".jpg", context.cacheDir).apply {
            createNewFile()
            deleteOnExit()
        }
        return androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    // Trigger Haptic Feedback & Show Quick Preview on Success
    LaunchedEffect(uiState) {
        if (uiState is ScanUiState.Success) {
            val result = (uiState as ScanUiState.Success).result
            try {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } catch (e: Exception) {
                // Ignore if haptic not supported
            }
            quickPreviewResult = result
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF030712))
    ) {
        if (cameraPermissionState.status.isGranted && isCameraActive) {
            CameraScannerView(
                mode = scannerMode,
                isTorchOn = isTorchOn,
                zoomRatio = zoomRatio,
                onBarcodeDetected = { barcode ->
                    if (uiState is ScanUiState.Idle && quickPreviewResult == null) {
                        viewModel.onBarcodeScanned(barcode)
                    }
                },
                onOcrTextDetected = { ocrText ->
                    if (uiState is ScanUiState.Idle && quickPreviewResult == null) {
                        viewModel.onOcrTextCaptured(ocrText)
                    }
                },
                onLowLightDetected = { lowLight ->
                    isLowLightDetected = lowLight
                },
                onCaptureClick = { captureUseCase ->
                    val cacheFile = File(context.cacheDir, "captured_ingredients_${System.currentTimeMillis()}.jpg")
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
                                viewModel.setUiState(ScanUiState.Error("Failed to capture image: ${exception.message}"))
                            }
                        }
                    )
                },
                onGalleryClick = {
                    ingredientsGalleryPicker.launch("image/*")
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Permission Request or Welcome Landing State with modern glass layout
            CameraPermissionRequestView(
                isPermissionGranted = cameraPermissionState.status.isGranted,
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                onStartScannerClick = { isCameraActive = true },
                onManualInputClick = { showManualInputDialog = true },
                onGalleryPickClick = { galleryImagePicker.launch("image/*") },
                onOpenPremium = { showPremiumPaywall = true }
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
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.82f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                    shadowElevation = 8.dp
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable {
                                if (isCameraActive) {
                                    isCameraActive = false
                                } else {
                                    showPremiumPaywall = true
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
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF10B981))
                             )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isCameraActive) "Exit Scanner" else "Halal Scanner",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        )
                    }
                }

                // Action Controls Group
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 💎 Diamond Pro Button (Violet / Purple Themed)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFA855F7).copy(alpha = 0.35f),
                                        Color(0xFF7C3AED).copy(alpha = 0.20f),
                                        Color(0xFF0F172A).copy(alpha = 0.85f)
                                    )
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFC084FC), Color(0xFF9333EA), Color(0xFF6B21A8))
                                ),
                                shape = CircleShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { showPremiumPaywall = true }
                            )
                            .testTag("diamond_pro_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "💎",
                            fontSize = 18.sp
                        )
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

                    // Gallery Scan
                    GlassActionButton(
                        icon = Icons.Default.PhotoLibrary,
                        contentDescription = "Scan Image",
                        testTag = "gallery_upload_button",
                        onClick = { galleryImagePicker.launch("image/*") }
                    )

                    // Manual Search
                    GlassActionButton(
                        icon = Icons.Default.Search,
                        contentDescription = "Manual Search",
                        testTag = "manual_input_button",
                        onClick = { showManualInputDialog = true }
                    )

                    // Settings Page
                    GlassActionButton(
                        icon = Icons.Default.Settings,
                        contentDescription = "Settings",
                        testTag = "settings_button",
                        onClick = { showSettingsPage = true }
                    )
                }
            }

            if (isCameraActive) {
                Spacer(modifier = Modifier.height(14.dp))
                // Mode Selector Segmented Control
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .background(Color(0xFF0F172A).copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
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
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) Color(0xFF10B981) else Color.Transparent)
                                .clickable {
                                    viewModel.setScannerMode(modeOption)
                                }
                                .padding(horizontal = 28.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.65f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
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
            if (error.message.contains("limit", ignoreCase = true)) {
                AlertDialog(
                    onDismissRequest = { viewModel.resetState() },
                    containerColor = Color(0xFF0F172A),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(36.dp)
                        )
                    },
                    title = {
                        Text(
                            text = "Daily Limit Reached",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 20.sp,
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
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = {
                                    viewModel.resetState()
                                    showPremiumPaywall = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Pro Plans & Upgrade", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            PremiumSubscriptionSection(viewModel = viewModel)
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = { viewModel.resetState() }
                        ) {
                            Text("Maybe Later", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                        }
                    }
                )
            } else if (error.barcode != null) {
                AlertDialog(
                    onDismissRequest = { viewModel.resetState() },
                    containerColor = Color(0xFF0F172A),
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = GoldLight,
                            modifier = Modifier.size(32.dp)
                        )
                    },
                    title = {
                        Text(
                            text = "Product Not Found",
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
                                text = "Sorry, this barcode was not found in our database. Would you like to use Shariah AI Deep Lookup to search for this product?",
                                fontSize = 14.sp,
                                color = Color(0xFFCBD5E1),
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(20.dp))

                            Button(
                                onClick = {
                                    val b = error.barcode
                                    viewModel.resetState()
                                    viewModel.analyzeBarcodeWithAi(b)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("ai_deep_lookup_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.Black,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "AI Deep Lookup",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFF334155)))
                                Text(
                                    text = "OR SCAN INGREDIENTS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF64748B),
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    letterSpacing = 1.sp
                                )
                                Box(modifier = Modifier.weight(1f).height(1.dp).background(Color(0xFF334155)))
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.resetState()
                                        val uri = createTempPhotoUri()
                                        tempPhotoUriString = uri.toString()
                                        takeIngredientsPhotoLauncher.launch(uri)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Camera", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                
                                Button(
                                    onClick = {
                                        viewModel.resetState()
                                        ingredientsGalleryPicker.launch("image/*")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(44.dp),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Gallery", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    viewModel.resetState()
                                }
                            ) {
                                Text("Cancel", color = Color(0xFF94A3B8), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            }
                            Box(modifier = Modifier.size(1.dp, 20.dp).background(Color(0xFF334155)))
                            TextButton(
                                onClick = {
                                    viewModel.resetState()
                                    showManualInputDialog = true
                                }
                            ) {
                                Text("Manual Input", color = Color(0xFF10B981), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                )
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
                                Button(
                                    onClick = {
                                        viewModel.resetState()
                                        ingredientsGalleryPicker.launch("image/*")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                                    shape = RoundedCornerShape(12.dp),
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

                                Button(
                                    onClick = {
                                        viewModel.resetState()
                                        val uri = createTempPhotoUri()
                                        tempPhotoUriString = uri.toString()
                                        takeIngredientsPhotoLauncher.launch(uri)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    shape = RoundedCornerShape(12.dp),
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
                            Spacer(modifier = Modifier.height(16.dp))

                            TextButton(
                                onClick = { viewModel.resetState() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Cancel", color = Color(0xFF94A3B8), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    },
                    confirmButton = {}
                )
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
                                        viewModel.analyzeBarcode(manualInputBarcode)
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
                    Button(
                        onClick = {
                            showManualInputDialog = false
                            if (selectedTab == 0 && manualInputBarcode.isNotBlank()) {
                                viewModel.analyzeBarcode(manualInputBarcode)
                            } else if (selectedTab == 1 && manualInputIngredients.isNotBlank()) {
                                viewModel.analyzeRawManualIngredients(manualInputIngredients)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("submit_manual_search")
                    ) {
                        Text("Analyze Now", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showManualInputDialog = false }) {
                        Text("Cancel", color = Color(0xFF94A3B8))
                    }
                }
            )
        }

        // --- FULL-PAGE PREFERENCES & SETTINGS ---
        if (showSettingsPage) {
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
                        IconButton(
                            onClick = { showSettingsPage = false },
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFF1E293B), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White,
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
                        // Premium subscription section banner
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1E293B),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    showSettingsPage = false
                                    showPremiumPaywall = true
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(Color(0xFFF59E0B).copy(alpha = 0.18f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("👑", fontSize = 20.sp)
                                    }
                                    Column {
                                        Text("HalalScan Pro Paywall", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("Unlock unlimited scans & OCR", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                    }
                                }
                                Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp).graphicsLayer(rotationZ = 180f))
                            }
                        }

                        // Detailed inline subscription section
                        PremiumSubscriptionSection(viewModel = viewModel)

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
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Halal Scan App")
                                                val shareText = "Scan and verify food ingredients instantly with the Halal Scan app. Download it now: https://play.google.com/store/apps/details?id=${context.packageName}"
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share App via"))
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
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}"))
                                                )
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
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                                data = Uri.parse("mailto:")
                                                putExtra(Intent.EXTRA_EMAIL, arrayOf("rashidhalimur47@gmail.com"))
                                                putExtra(Intent.EXTRA_SUBJECT, "Support: Halal Scan Android App")
                                            }
                                            try {
                                                context.startActivity(Intent.createChooser(emailIntent, "Send Email"))
                                            } catch (e: Exception) {}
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
                                            text = "rashidhalimur47@gmail.com",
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
                                            val privacyIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://halalscanzafrox.netlify.app/"))
                                            context.startActivity(privacyIntent)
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

        // --- FULL-PAGE PREMIUM PAYWALL OVERLAY ---
        if (showPremiumPaywall) {
            PremiumPaywallScreen(
                viewModel = viewModel,
                onClose = { showPremiumPaywall = false }
            )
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
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (isActive) activeTint.copy(alpha = 0.22f) else Color(0xFF0F172A).copy(alpha = 0.82f))
            .border(
                width = 1.dp,
                color = if (isActive) activeTint else Color.White.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isActive) activeTint else Color.White,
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
    val chipModifier = if (isSelected) {
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF059669), Color(0xFF10B981))
                )
            )
    } else {
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.Transparent)
    }

    Box(
        modifier = chipModifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = icon, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color.White else Color(0xFF94A3B8)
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
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isSelected) Color(0xFF10B981) else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.White else Color(0xFF94A3B8)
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

    val buttonGradient = when (result.overallStatus) {
        IngredientStatus.HALAL -> Brush.horizontalGradient(listOf(Color(0xFF047857), Color(0xFF10B981)))
        IngredientStatus.HARAM -> Brush.horizontalGradient(listOf(Color(0xFFB91C1C), Color(0xFFEF4444)))
        IngredientStatus.MASHBUH -> Brush.horizontalGradient(listOf(Color(0xFFD97706), Color(0xFFF59E0B)))
        else -> Brush.horizontalGradient(listOf(Color(0xFF475569), Color(0xFF64748B)))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, statusColor.copy(alpha = 0.6f)),
        shadowElevation = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(cardGradient)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Status Header Pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = statusText,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = result.productName,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!result.brand.isNullOrBlank()) {
                Text(
                    text = "Brand: ${result.brand}",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = result.statusSummary,
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Premium Custom Gradient CTA Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(buttonGradient)
                    .clickable { onViewFullDetails() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "View Full Report & Fiqh",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// Data holder helper for 4 values
private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun FloatingIslamicParticles() {
    val isDark = isSystemInDarkTheme()
    val primaryColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    
    val transition = rememberInfiniteTransition(label = "bokeh_particles")
    val p1X by transition.animateFloat(
        initialValue = 0.1f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse), label = "p1X"
    )
    val p1Y by transition.animateFloat(
        initialValue = 0.8f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse), label = "p1Y"
    )
    val p2X by transition.animateFloat(
        initialValue = 0.8f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Reverse), label = "p2X"
    )
    val p2Y by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.1f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Reverse), label = "p2Y"
    )
    val p3X by transition.animateFloat(
        initialValue = 0.3f, targetValue = 0.7f,
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Reverse), label = "p3X"
    )
    val p3Y by transition.animateFloat(
        initialValue = 0.1f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Reverse), label = "p3Y"
    )
    val particleAlpha by transition.animateFloat(
        initialValue = if (isDark) 0.12f else 0.05f,
        targetValue = if (isDark) 0.35f else 0.14f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "alpha"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = primaryColor.copy(alpha = particleAlpha),
            radius = 65.dp.toPx(),
            center = Offset(w * p1X, h * p1Y)
        )
        drawCircle(
            color = accentColor.copy(alpha = particleAlpha * 0.8f),
            radius = 45.dp.toPx(),
            center = Offset(w * p2X, h * p2Y)
        )
        drawCircle(
            color = primaryColor.copy(alpha = particleAlpha * 0.7f),
            radius = 80.dp.toPx(),
            center = Offset(w * p3X, h * p3Y)
        )
    }
}

@Composable
private fun StatDashboardRow() {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val stats = listOf(
            Triple("1,400+", "Verified Registry", primaryColor),
            Triple("450+", "E-Numbers", secondaryColor),
            Triple("99.9%", "AI Reliability", primaryColor)
        )
        stats.forEachIndexed { index, (value, label, color) ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = color,
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = onSurfaceVariantColor.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
            if (index < stats.size - 1) {
                // Elegant, ultra-thin vertical divider
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .width(1.dp)
                        .background(onSurfaceVariantColor.copy(alpha = 0.15f))
                )
            }
        }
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
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Floating bokeh circular particles background (adaptive to light/dark)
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
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = "Camera Permission",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = "Smart Halal Scanner",
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Verify food barcodes and packaging ingredients instantly against Islamic Fiqh standards using AI scanning.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Glassmorphic interactive stats dashboard placed elegantly in the middle as trust hook
            StatDashboardRow()

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    if (isPermissionGranted) {
                        onStartScannerClick()
                    } else {
                        onRequestPermission()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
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
                    text = if (isPermissionGranted) "🚀 Start Camera Scan" else "Enable Camera Access",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onGalleryPickClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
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

            Spacer(modifier = Modifier.height(20.dp))

            TextButton(
                onClick = onManualInputClick,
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

@Composable
fun PremiumSubscriptionSection(
    viewModel: ScanViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context as? android.app.Activity }
    val isPremium by viewModel.isPremium.collectAsStateWithLifecycle()
    val subscriptionDetails by viewModel.billingRepository.subscriptionDetails.collectAsStateWithLifecycle()
    val billingError by viewModel.billingRepository.billingErrorMessage.collectAsStateWithLifecycle()

    val monthlyProduct = subscriptionDetails.firstOrNull { it.productId == com.example.data.repository.BillingRepository.SUB_MONTHLY }
    val yearlyProduct = subscriptionDetails.firstOrNull { it.productId == com.example.data.repository.BillingRepository.SUB_YEARLY }
    val proProduct = subscriptionDetails.firstOrNull { it.productId == com.example.data.repository.BillingRepository.SUB_PRO }

    val monthlyPrice = monthlyProduct?.subscriptionOfferDetails?.firstOrNull()
        ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
    val yearlyPrice = yearlyProduct?.subscriptionOfferDetails?.firstOrNull()
        ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E2F)),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 2.dp,
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(Color(0xFFE2E8F0), Color(0xFF10B981), Color(0xFFF59E0B))
                ),
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "HALAL SCAN PRO",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color.White,
                    letterSpacing = 1.5.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isPremium) {
                    "★ Pro Membership Active ★"
                } else {
                    "Support pure, ad-free halal integrity with unlimited scans!"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF10B981)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Benefit List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlimited Shariah AI Deep Scans (No 3/day limits)", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Super-fast OCR Packaging Ingredient Analyzer", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Outlined.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Priority API speed & real-time updates", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (isPremium) {
                Text(
                    text = "You are a HalalScan Pro subscriber! Enjoy unlimited scans.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.billingRepository.queryPurchases() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Restore/Check Purchase", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                billingError?.let {
                    Text(
                        text = it,
                        color = Color(0xFFEF4444),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                // If separate monthly and yearly products are configured in Play Console
                if (monthlyProduct != null || yearlyProduct != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Monthly Option
                        Button(
                            onClick = {
                                if (activity != null && monthlyProduct != null) {
                                    viewModel.billingRepository.launchBillingFlow(activity, monthlyProduct)
                                } else {
                                    viewModel.billingRepository.querySubscriptionProducts()
                                    viewModel.billingRepository.setBillingError("Google Play Store product details are loading. Please try again.")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text("Monthly", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    text = monthlyPrice ?: "Fetching...",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }

                        // Yearly Option
                        Button(
                            onClick = {
                                if (activity != null && yearlyProduct != null) {
                                    viewModel.billingRepository.launchBillingFlow(activity, yearlyProduct)
                                } else {
                                    viewModel.billingRepository.querySubscriptionProducts()
                                    viewModel.billingRepository.setBillingError("Connecting to Google Play Store...")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text("Yearly", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    text = yearlyPrice ?: "Fetching...",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                } else if (proProduct != null) {
                    // Single pro subscription with dynamic base plans
                    val proOffers = proProduct.subscriptionOfferDetails ?: emptyList()
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (proOffers.isNotEmpty()) {
                            proOffers.forEach { offer ->
                                val phase = offer.pricingPhases.pricingPhaseList.firstOrNull()
                                val formattedPrice = phase?.formattedPrice ?: "Subscribe"
                                val billingPeriod = when {
                                    phase?.billingPeriod?.contains("M") == true -> " (Monthly)"
                                    phase?.billingPeriod?.contains("Y") == true -> " (Yearly)"
                                    else -> ""
                                }

                                Button(
                                    onClick = {
                                        if (activity != null) {
                                            viewModel.billingRepository.launchBillingFlow(activity, proProduct, offer.offerToken)
                                        } else {
                                            viewModel.billingRepository.setBillingError("Unable to open Google Play payment dialog.")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Upgrade to Pro: $formattedPrice$billingPeriod",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (activity != null) {
                                        viewModel.billingRepository.launchBillingFlow(activity, proProduct)
                                    } else {
                                        viewModel.billingRepository.setBillingError("Unable to open Google Play payment dialog.")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Upgrade to HalalScan Pro",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // When loading or default state
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.billingRepository.querySubscriptionProducts()
                                viewModel.billingRepository.setBillingError("Connecting to Google Play Store. Please ensure you are connected to the internet.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text("Monthly Pro", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Subscribe", fontSize = 11.sp)
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.billingRepository.querySubscriptionProducts()
                                viewModel.billingRepository.setBillingError("Connecting to Google Play Store. Please ensure you are connected to the internet.")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text("Yearly Pro", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("Subscribe", fontSize = 11.sp)
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                TextButton(
                    onClick = { viewModel.billingRepository.queryPurchases() }
                ) {
                    Text("Restore Existing Subscription", color = Color(0xFF94A3B8), fontSize = 11.sp)
                }
            }
        }
    }
}
