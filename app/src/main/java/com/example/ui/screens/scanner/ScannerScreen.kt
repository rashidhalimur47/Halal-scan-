package com.example.ui.screens.scanner

import android.Manifest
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.ui.components.CameraScannerView
import com.example.ui.components.ScannerMode
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.viewmodel.ScanUiState
import com.example.ui.viewmodel.ScanViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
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
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Permission Request or Welcome Landing State with modern glass layout
            CameraPermissionRequestView(
                isPermissionGranted = cameraPermissionState.status.isGranted,
                onRequestPermission = { cameraPermissionState.launchPermissionRequest() },
                onStartScannerClick = { isCameraActive = true },
                onManualInputClick = { showManualInputDialog = true },
                onGalleryPickClick = { galleryImagePicker.launch("image/*") }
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
                            .then(
                                if (isCameraActive) {
                                    Modifier.clickable { isCameraActive = false }
                                } else Modifier
                            )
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
                    CircularProgressIndicator(
                        color = Color(0xFF10B981),
                        modifier = Modifier.size(48.dp),
                        strokeWidth = 4.dp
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
                        text = "Scan Notice",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column {
                        Text(
                            text = error.message,
                            fontSize = 14.sp,
                            color = Color(0xFFCBD5E1),
                            lineHeight = 20.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "💡 Tip: You can take/upload a clear photo of the ingredient list or search manually.",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.resetState()
                            galleryImagePicker.launch("image/*")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Upload Image", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.resetState() }) {
                        Text("Dismiss", color = Color(0xFF94A3B8))
                    }
                }
            )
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

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0B132B).copy(alpha = 0.95f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, statusColor.copy(alpha = 0.7f)),
        shadowElevation = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Status Header Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(16.dp)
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

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = result.productName,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!result.brand.isNullOrBlank()) {
                Text(
                    text = "Brand: ${result.brand}",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = result.statusSummary,
                color = Color(0xFFCBD5E1),
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onViewFullDetails,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("View Full Report & Islamic Fiqh", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

// Data holder helper for 4 values
private data class Tuple4<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun CameraPermissionRequestView(
    isPermissionGranted: Boolean,
    onRequestPermission: () -> Unit,
    onStartScannerClick: () -> Unit,
    onManualInputClick: () -> Unit,
    onGalleryPickClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0F172A), Color(0xFF022C22), Color(0xFF030712))
                )
            )
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(Color(0xFF10B981).copy(alpha = 0.15f))
                .border(2.dp, Color(0xFF10B981), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.QrCodeScanner,
                contentDescription = "Camera Permission",
                tint = Color(0xFF10B981),
                modifier = Modifier.size(46.dp)
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = "Smart Halal Scanner",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Verify food barcodes and packaging ingredients instantly against Islamic Fiqh standards using AI scanning.",
            fontSize = 14.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                if (isPermissionGranted) {
                    onStartScannerClick()
                } else {
                    onRequestPermission()
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("request_camera_permission_button")
        ) {
            Icon(imageVector = Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isPermissionGranted) "🚀 Start Camera Scan" else "Enable Camera Access",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onGalleryPickClick,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("upload_gallery_permission_view")
        ) {
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Choose from Gallery", fontSize = 14.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(
            onClick = onManualInputClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Or type barcode / ingredients manually", color = GoldLight, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}
