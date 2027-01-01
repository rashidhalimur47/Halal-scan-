package com.example.ui.screens.result

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import com.example.ui.components.SkeuoButton
import com.example.ui.components.SkeuoIconButton
import com.example.ui.components.SkeuoOutlinedButton
import com.example.ui.components.SkeuoTextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.model.DetectedIngredient
import com.example.model.ECode
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.ui.components.AllergenAlertBanner
import com.example.ui.viewmodel.ScanViewModel
import com.example.util.InAppReviewManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Unified Design System Colors (Sleek Matte Emerald & Slate)
private val ColorBackground = Color(0xFF081016)
private val ColorSurfaceContainer = Color(0xFF13222C)
private val ColorSurfaceContainerLow = Color(0xFF0F1B23)
private val ColorSurfaceContainerLowest = Color(0xFF0A141B)
private val ColorSurfaceContainerHigh = Color(0xFF1A2C38)
private val ColorPrimaryMint = Color(0xFF34D399)
private val ColorOnPrimary = Color(0xFF032216)
private val ColorOutline = Color(0xFF64748B)
private val ColorOutlineVariant = Color(0xFF253A47)
private val ColorOnSurface = Color(0xFFF1F5F9)
private val ColorOnSurfaceVariant = Color(0xFF94A3B8)
private val ColorHaramRed = Color(0xFFEF4444)
private val ColorMashbuhAmber = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultDetailScreen(
    result: ProductAnalysisResult,
    viewModel: ScanViewModel,
    onBackToScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val itemId = result.barcode ?: result.productName.hashCode().toString()
    val isSavedFlow = remember(itemId) { viewModel.isItemSaved(itemId) }
    val isSaved by isSavedFlow.collectAsStateWithLifecycle(initialValue = false)

    var showReportDialog by remember { mutableStateOf(false) }

    // Notify In-App Review milestone (auto-requests review on milestone scans)
    LaunchedEffect(Unit) {
        val activity = context as? Activity
        if (activity != null) {
            InAppReviewManager.notifySuccessfulScan(activity)
        }
    }

    val designColorScheme = darkColorScheme(
        background = ColorBackground,
        surface = ColorSurfaceContainer,
        onBackground = ColorOnSurface,
        onSurface = ColorOnSurface,
        surfaceVariant = ColorSurfaceContainerHigh,
        onSurfaceVariant = ColorOnSurfaceVariant,
        outline = ColorOutline,
        outlineVariant = ColorOutlineVariant,
        primary = ColorPrimaryMint,
        onPrimary = ColorOnPrimary
    )

    MaterialTheme(colorScheme = designColorScheme) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Surface(
                    color = Color(0xFF0A141B),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(64.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Back button + Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SkeuoIconButton(
                                onClick = onBackToScan,
                                isDarkSurface = true,
                                containerColor = ColorSurfaceContainerHigh,
                                contentColor = ColorOnSurface,
                                capSize = 38.dp
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Go back",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Text(
                                text = "Product Verdict",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorOnSurface
                            )
                        }

                        // Right: Bookmark + Share buttons
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            SkeuoIconButton(
                                onClick = {
                                    viewModel.toggleSave(result, isSaved)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            if (!isSaved) "Saved to your Halal Pantry" else "Removed from Halal Pantry"
                                        )
                                    }
                                },
                                isDarkSurface = true,
                                containerColor = if (isSaved) ColorPrimaryMint.copy(alpha = 0.28f) else ColorSurfaceContainerHigh,
                                contentColor = if (isSaved) ColorPrimaryMint else ColorOnSurfaceVariant,
                                capSize = 38.dp,
                                modifier = Modifier.testTag("bookmark_button")
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "Bookmark",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            SkeuoIconButton(
                                onClick = { shareProductResult(context, result) },
                                isDarkSurface = true,
                                containerColor = ColorSurfaceContainerHigh,
                                contentColor = ColorOnSurfaceVariant,
                                capSize = 38.dp
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Share",
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Verdict Hero Banner (Card 1)
                    VerdictHeroCard(result = result)

                    // 2. Scanned Product Metadata Card (Card 2)
                    ProductMetadataCard(result = result)

                    // 3. Category Specific Advisory (if present)
                    if (!result.categoryAdvisory.isNullOrBlank()) {
                        CategoryAdvisoryCard(advisory = result.categoryAdvisory)
                    }

                    // 4. Allergen & Lifestyle Alerts (if present)
                    if (result.allergenAlerts.isNotEmpty() || result.lifestyleAlerts.isNotEmpty()) {
                        AllergenAlertBanner(
                            allergenAlerts = result.allergenAlerts,
                            lifestyleAlerts = result.lifestyleAlerts
                        )
                    }

                    // 5. COLOR-CODED RAW INGREDIENTS LABEL TEXT CARD (Primary Focus)
                    ColorCodedRawIngredientsCard(
                        result = result,
                        onCopy = {
                            val textToCopy = result.rawIngredientsText.ifBlank {
                                result.detectedIngredients.joinToString(", ") { it.name }
                            }
                            clipboardManager.setText(AnnotatedString(textToCopy))
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied raw ingredient label text")
                            }
                        }
                    )

                    // 6. Analysis Provenance & Regional Verification Note
                    AnalysisProvenanceCard(result = result)

                    // 7. Action Footer Buttons
                    ActionFooterSection(
                        isSaved = isSaved,
                        onToggleSave = {
                            viewModel.toggleSave(result, isSaved)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (!isSaved) "Saved to My Halal Pantry!" else "Removed from Pantry"
                                )
                            }
                        },
                        onReportDiscrepancy = {
                            showReportDialog = true
                        },
                        onScanAnother = onBackToScan
                    )

                    // 8. Islamic Scholarly & Safety Disclaimer
                    IslamicDisclaimerCard()

                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }

        // Dialog: Report Discrepancy or Recipe Change
        if (showReportDialog) {
            ReportDiscrepancyDialog(
                productName = result.productName,
                onDismiss = { showReportDialog = false },
                onSubmit = { selectedReason ->
                    showReportDialog = false
                    sendDiscrepancyEmail(context, result, selectedReason)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            "Opening email client to send report to ${context.getString(com.example.R.string.support_email)}"
                        )
                    }
                }
            )
        }
    }
}

/**
 * Card 1: Verdict Hero Banner with luminous border and status indicator
 */
@Composable
private fun VerdictHeroCard(result: ProductAnalysisResult) {
    val (borderColor, badgeBg, badgeText, statusTitle, statusSubtitle, icon) = when (result.overallStatus) {
        IngredientStatus.HALAL -> Tuple6(
            ColorPrimaryMint.copy(alpha = 0.25f),
            ColorPrimaryMint.copy(alpha = 0.12f),
            "VERIFIED",
            "Halal Suitable",
            "Unified Shariah Compliance",
            Icons.Default.Verified
        )
        IngredientStatus.HARAM -> Tuple6(
            Color(0xFFEF4444).copy(alpha = 0.35f),
            Color(0xFFEF4444).copy(alpha = 0.15f),
            "PROHIBITED",
            "Haram (Prohibited)",
            "Non-Compliant Ingredients Flagged",
            Icons.Default.Close
        )
        IngredientStatus.MASHBUH -> Tuple6(
            Color(0xFFF59E0B).copy(alpha = 0.35f),
            Color(0xFFF59E0B).copy(alpha = 0.15f),
            "DOUBTFUL",
            "Mashbuh (Doubtful)",
            "Source Clarification Required",
            Icons.Default.Warning
        )
        IngredientStatus.UNKNOWN -> Tuple6(
            ColorOutlineVariant,
            ColorSurfaceContainerHigh,
            "UNVERIFIED",
            "Unverified Status",
            "Inspect Physical Packaging",
            Icons.Default.Help
        )
    }

    val primaryAccent = when (result.overallStatus) {
        IngredientStatus.HALAL -> ColorPrimaryMint
        IngredientStatus.HARAM -> ColorHaramRed
        IngredientStatus.MASHBUH -> ColorMashbuhAmber
        IngredientStatus.UNKNOWN -> ColorOnSurfaceVariant
    }

    com.example.ui.components.GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        hasLeafBadge = false,
        testTag = "verdict_hero_card"
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Row: Status Icon + Title + Pill Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(badgeBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = statusTitle,
                            tint = primaryAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column {
                        Text(
                            text = statusTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorOnSurface,
                            letterSpacing = 0.3.sp
                        )
                        Text(
                            text = statusSubtitle,
                            fontSize = 12.sp,
                            color = primaryAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Status Pill with dot
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeBg,
                    border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(primaryAccent)
                        )
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryAccent,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }

            // Description / Status Summary
            val summaryText = if (result.statusSummary.isNotBlank()) {
                result.statusSummary
            } else when (result.overallStatus) {
                IngredientStatus.HALAL -> "100% certified formulation. Free from porcine derivatives, non-dhabihah animal fats, and intoxicating alcohol."
                IngredientStatus.HARAM -> "Contains one or more prohibited substances under Islamic dietary laws."
                IngredientStatus.MASHBUH -> "Contains doubtful ingredients or emulsifiers with undetermined animal/plant sources."
                IngredientStatus.UNKNOWN -> "Ingredients could not be definitively verified. Please check product packaging."
            }

            Text(
                text = summaryText,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = ColorOnSurface.copy(alpha = 0.9f),
                fontWeight = FontWeight.Normal
            )

            // Bottom Certifier / Audit Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    tint = primaryAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = when {
                        !result.certifierBadge.isNullOrBlank() -> "Audited by ${result.certifierBadge}"
                        result.overallStatus == IngredientStatus.HALAL -> "Audited via Shariah Ingredient Analysis Standard"
                        result.overallStatus == IngredientStatus.HARAM -> "Flagged by Islamic Jurisprudence Compliance Engine"
                        else -> "Evaluated under Universal Islamic Food Guidelines"
                    },
                    fontSize = 11.sp,
                    color = ColorOnSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Card 2: Scanned Product Metadata Card
 */
@Composable
private fun ProductMetadataCard(result: ProductAnalysisResult) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ColorSurfaceContainer),
        border = BorderStroke(1.dp, ColorOutlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product Thumbnail
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ColorSurfaceContainerLowest),
                contentAlignment = Alignment.Center
            ) {
                if (!result.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = result.imageUrl,
                        contentDescription = result.productName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = when (result.category) {
                            ProductCategory.COSMETICS -> Icons.Default.Face
                            ProductCategory.PHARMACEUTICALS -> Icons.Default.Medication
                            ProductCategory.FOOD -> Icons.Default.Fastfood
                        },
                        contentDescription = null,
                        tint = ColorPrimaryMint,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Product Title & Pure Tag
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = result.productName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ColorPrimaryMint.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (result.overallStatus == IngredientStatus.HALAL) "Halal Checked" else "Scanned",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ColorPrimaryMint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Brand & Barcode
                val brandText = if (!result.brand.isNullOrBlank()) result.brand else "Verified Product"
                val barcodeText = if (!result.barcode.isNullOrBlank()) "EAN ${result.barcode}" else "Camera OCR"
                Text(
                    text = "$brandText • $barcodeText",
                    fontSize = 12.sp,
                    color = ColorOnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Category and timestamp tags
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ColorSurfaceContainerHigh
                    ) {
                        Text(
                            text = result.category.title,
                            fontSize = 10.5.sp,
                            color = ColorOnSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    val formattedDate = SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(result.scanTimestamp))
                    Text(
                        text = "Scanned: $formattedDate",
                        fontSize = 10.5.sp,
                        color = ColorOutline
                    )
                }
            }
        }
    }
}

/**
 * COLOR-CODED RAW INGREDIENTS LABEL TEXT CARD
 * Halal = Green, Mashbuh = Yellow, Haram = Red
 */
@Composable
private fun ColorCodedRawIngredientsCard(
    result: ProductAnalysisResult,
    onCopy: () -> Unit
) {
    val annotatedIngredientsText = remember(result.rawIngredientsText, result.detectedIngredients, result.detectedECodes) {
        buildColorCodedIngredientsAnnotatedString(
            rawText = result.rawIngredientsText,
            detectedIngredients = result.detectedIngredients,
            detectedECodes = result.detectedECodes,
            overallStatus = result.overallStatus
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ColorSurfaceContainer),
        border = BorderStroke(1.dp, ColorOutlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Title & Copy Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Raw Ingredients Label Text",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = ColorOnSurface
                )

                SkeuoIconButton(
                    onClick = onCopy,
                    isDarkSurface = true,
                    containerColor = ColorSurfaceContainerHigh,
                    contentColor = ColorPrimaryMint,
                    capSize = 34.dp
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy text",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Legend Indicator: Halal (Green), Mashbuh (Yellow), Haram (Red)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ColorSurfaceContainerLowest,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Halal Legend (Green)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ColorPrimaryMint)
                        )
                        Text(
                            text = "Halal",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorPrimaryMint
                        )
                    }

                    // Mashbuh Legend (Yellow)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ColorMashbuhAmber)
                        )
                        Text(
                            text = "Mashbuh",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorMashbuhAmber
                        )
                    }

                    // Haram Legend (Red)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ColorHaramRed)
                        )
                        Text(
                            text = "Haram",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = ColorHaramRed
                        )
                    }
                }
            }

            // Highlighting Text Box
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ColorSurfaceContainerLow,
                border = BorderStroke(1.dp, ColorOutlineVariant.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = annotatedIngredientsText,
                        fontSize = 13.5.sp,
                        lineHeight = 22.sp,
                        letterSpacing = 0.2.sp
                    )
                }
            }
        }
    }
}

/**
 * Intelligent parser that annotates each ingredient with its Shariah compliance color:
 * - Green (Halal)
 * - Yellow (Mashbuh)
 * - Red (Haram)
 */
private fun buildColorCodedIngredientsAnnotatedString(
    rawText: String,
    detectedIngredients: List<DetectedIngredient>,
    detectedECodes: List<ECode>,
    overallStatus: IngredientStatus
): AnnotatedString {
    val textToUse = if (rawText.isNotBlank()) {
        rawText.trim()
    } else if (detectedIngredients.isNotEmpty()) {
        detectedIngredients.joinToString(", ") { it.name }
    } else {
        "No ingredients label found on packaging."
    }

    val colorHalal = ColorPrimaryMint
    val colorMashbuh = ColorMashbuhAmber
    val colorHaram = ColorHaramRed
    val colorNeutral = Color(0xFF94A3B8)

    // Build map of explicitly detected items from the Shariah engine
    val termStatusMap = mutableMapOf<String, IngredientStatus>()
    for (item in detectedIngredients) {
        val key = item.name.lowercase().trim()
        if (key.isNotBlank()) termStatusMap[key] = item.status
    }
    for (e in detectedECodes) {
        val codeKey = e.code.lowercase().trim()
        if (codeKey.isNotBlank()) termStatusMap[codeKey] = e.status
        val nameKey = e.name.lowercase().trim()
        if (nameKey.isNotBlank()) termStatusMap[nameKey] = e.status
    }

    // Comprehensive Shariah classification lexicon
    val haramKeywords = listOf(
        "pork", "swine", "pig", "bacon", "ham", "lard", "pork gelatin", "pork fat",
        "carmine", "cochineal", "e120", "alcohol", "wine", "beer", "rum", "ethanol",
        "liqueur", "brandy", "cider", "blood", "prosciutto", "pancetta"
    )

    val mashbuhKeywords = listOf(
        "gelatin", "gelatine", "e471", "e472", "e473", "e474", "e475", "e476", "e477",
        "e481", "e482", "e483", "e491", "e492", "e493", "e494", "e495", "e542",
        "e422", "glycerol", "glycerin", "mono- and diglycerides", "monoglycerides",
        "diglycerides", "enzymes", "enzyme", "rennet", "pepsin", "whey", "tallow",
        "animal fat", "shortening", "flavoring", "flavouring", "natural flavor", "natural flavour",
        "cysteine", "l-cysteine", "e920", "shellac", "e904", "emulsifier", "emulsifiers"
    )

    val halalKeywords = listOf(
        "sugar", "cocoa butter", "cocoa mass", "cocoa", "milk", "whole milk", "skimmed milk",
        "milk powder", "dairy", "cream", "butter", "palm oil", "sunflower oil", "rapeseed oil",
        "olive oil", "soybean oil", "coconut oil", "canola oil", "vegetable fat", "vegetable oil",
        "shea", "soy lecithin", "lecithin", "e322", "wheat flour", "flour", "wheat", "rice",
        "corn", "maize", "barley", "oats", "starch", "modified starch", "salt", "water",
        "yeast", "pectin", "e440", "agar", "citric acid", "e330", "ascorbic acid", "e300",
        "sodium bicarbonate", "vanillin", "hazelnuts", "almonds", "peanuts", "nuts",
        "coffee", "tea", "fruits", "fruit", "honey", "berries", "banana", "apple", "orange"
    )

    fun evaluateStatus(term: String): IngredientStatus {
        val lower = term.lowercase().trim().removeSurrounding("\"", "\"").removeSurrounding("'", "'")
        if (lower.isBlank()) return IngredientStatus.HALAL

        // 1. Direct match in detected items
        termStatusMap[lower]?.let { return it }

        for ((key, status) in termStatusMap) {
            if (lower == key || lower.contains(key) || key.contains(lower)) {
                return status
            }
        }

        // 2. Explicit Haram check
        for (h in haramKeywords) {
            if (lower.contains(h)) return IngredientStatus.HARAM
        }

        // 3. Mashbuh check
        for (m in mashbuhKeywords) {
            if (lower.contains(m)) return IngredientStatus.MASHBUH
        }

        // 4. Halal check
        for (hl in halalKeywords) {
            if (lower.contains(hl)) return IngredientStatus.HALAL
        }

        // Default: If overall verdict is HALAL, assume unflagged wholesome items are Halal, otherwise Mashbuh
        return if (overallStatus == IngredientStatus.HALAL) IngredientStatus.HALAL else IngredientStatus.MASHBUH
    }

    return buildAnnotatedString {
        val clauseRegex = Regex("([,;•\n\r]+)")
        var currentIndex = 0
        val matches = clauseRegex.findAll(textToUse).toList()

        fun appendSubSegment(segment: String) {
            val trimmed = segment.trim()
            if (trimmed.isEmpty()) {
                append(segment)
                return
            }

            // Handle parenthetical sub-ingredients (e.g. "Emulsifiers (Soy lecithin, E476)")
            if (segment.contains("(") && segment.contains(")")) {
                val openParen = segment.indexOf("(")
                val closeParen = segment.indexOf(")")

                val prefix = segment.substring(0, openParen)
                val inside = segment.substring(openParen + 1, closeParen)
                val suffix = segment.substring(closeParen + 1)

                // Prefix status
                if (prefix.isNotBlank()) {
                    val st = evaluateStatus(prefix)
                    val col = when (st) {
                        IngredientStatus.HALAL -> colorHalal
                        IngredientStatus.HARAM -> colorHaram
                        else -> colorMashbuh
                    }
                    withStyle(SpanStyle(color = col, fontWeight = FontWeight.SemiBold)) {
                        append(prefix)
                    }
                } else {
                    append(prefix)
                }

                // Open parenthesis in neutral color
                withStyle(SpanStyle(color = colorNeutral)) { append("(") }

                // Sub-items inside parentheses separated by commas
                val subItems = inside.split(",")
                subItems.forEachIndexed { idx, sub ->
                    if (idx > 0) {
                        withStyle(SpanStyle(color = colorNeutral)) { append(", ") }
                    }
                    val trimmedSub = sub.trim()
                    if (trimmedSub.isNotBlank()) {
                        val subSt = evaluateStatus(trimmedSub)
                        val subCol = when (subSt) {
                            IngredientStatus.HALAL -> colorHalal
                            IngredientStatus.HARAM -> colorHaram
                            else -> colorMashbuh
                        }
                        withStyle(SpanStyle(color = subCol, fontWeight = FontWeight.SemiBold)) {
                            append(trimmedSub)
                        }
                    }
                }

                // Close parenthesis in neutral color
                withStyle(SpanStyle(color = colorNeutral)) { append(")") }

                if (suffix.isNotEmpty()) {
                    append(suffix)
                }
            } else {
                val status = evaluateStatus(trimmed)
                val color = when (status) {
                    IngredientStatus.HALAL -> colorHalal
                    IngredientStatus.HARAM -> colorHaram
                    else -> colorMashbuh
                }
                withStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold)) {
                    append(segment)
                }
            }
        }

        for (match in matches) {
            val clause = textToUse.substring(currentIndex, match.range.first)
            if (clause.isNotEmpty()) {
                appendSubSegment(clause)
            }
            withStyle(SpanStyle(color = colorNeutral)) {
                append(match.value)
            }
            currentIndex = match.range.last + 1
        }

        if (currentIndex < textToUse.length) {
            val remaining = textToUse.substring(currentIndex)
            if (remaining.isNotEmpty()) {
                appendSubSegment(remaining)
            }
        }
    }
}

/**
 * Truthful Analysis Provenance & Regional Formula Note
 */
@Composable
private fun AnalysisProvenanceCard(result: ProductAnalysisResult) {
    val formattedTime = remember(result.scanTimestamp) {
        SimpleDateFormat("MMM d, yyyy 'at' HH:mm", Locale.getDefault()).format(Date(result.scanTimestamp))
    }
    val sourceLabel = when {
        !result.certifierBadge.isNullOrBlank() -> "Certifier / Database: ${result.certifierBadge}"
        result.scanMode.equals("OCR", ignoreCase = true) || result.scanMode.equals("CAMERA_AI", ignoreCase = true) ->
            "Source: Captured package label analysis"
        result.scanMode.equals("MANUAL", ignoreCase = true) ->
            "Source: Manual ingredients analysis"
        else -> "Source: Barcode lookup & rule evaluation"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ColorSurfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("analysis_provenance_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ColorPrimaryMint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = ColorPrimaryMint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = sourceLabel,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ColorOnSurface
                )
                Text(
                    text = "Evaluated $formattedTime • Always check your local package label for regional formula differences.",
                    fontSize = 11.sp,
                    color = ColorOnSurfaceVariant
                )
            }
        }
    }
}

/**
 * Action Footer Section (Primary Tactile CTA + Secondary Report Button)
 */
@Composable
private fun ActionFooterSection(
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onReportDiscrepancy: () -> Unit,
    onScanAnother: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Primary Skeuomorphic CTA Button: Save to My Halal Pantry
        SkeuoButton(
            onClick = onToggleSave,
            containerColor = if (isSaved) Color(0xFF0CA665) else ColorPrimaryMint,
            contentColor = ColorOnPrimary,
            shape = RoundedCornerShape(50),
            depth = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_pantry_button")
        ) {
            Icon(
                imageVector = if (isSaved) Icons.Default.CheckCircle else Icons.Default.Inventory2,
                contentDescription = null,
                tint = ColorOnPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isSaved) "In Your Halal Pantry" else "Save to My Halal Pantry",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ColorOnPrimary
            )
        }

        // Secondary Skeuomorphic Button: Report Discrepancy or Recipe Change
        SkeuoOutlinedButton(
            onClick = onReportDiscrepancy,
            baseColor = ColorSurfaceContainer,
            contentColor = ColorOnSurfaceVariant,
            borderColor = ColorOutlineVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(50),
            depth = 1.5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Flag,
                contentDescription = null,
                tint = ColorOnSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Report Discrepancy or Recipe Change",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = ColorOnSurfaceVariant
            )
        }

        // 3D Bubbly Button: Scan Another Product
        com.example.ui.components.Bubbly3DButton(
            text = "Scan Another Product",
            onClick = onScanAnother,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = Color(0xFF032211),
                    modifier = Modifier.size(18.dp)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            buttonHeight = 50.dp,
            testTag = "scan_another_button"
        )
    }
}

/**
 * Category Specific Advisory Card
 */
@Composable
private fun CategoryAdvisoryCard(advisory: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E3A8A).copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color(0xFF3B82F6).copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.HealthAndSafety,
                contentDescription = null,
                tint = Color(0xFF60A5FA),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = advisory,
                fontSize = 12.5.sp,
                color = Color(0xFF93C5FD),
                lineHeight = 18.sp
            )
        }
    }
}

/**
 * Islamic Scholarly & Safety Disclaimer
 */
@Composable
private fun IslamicDisclaimerCard() {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ColorSurfaceContainerLow),
        border = BorderStroke(1.dp, ColorOutlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.HealthAndSafety,
                    contentDescription = null,
                    tint = ColorPrimaryMint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Islamic Disclaimer & Safety Notice",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ColorOnSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "This app is an AI-assisted educational tool based on Islamic Fiqh standards. Ingredients may change without notice. Always verify physical packaging. May Allah forgive any unintentional errors.",
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = ColorOnSurfaceVariant
            )
        }
    }
}

/**
 * Dialog: Report Discrepancy or Recipe Change
 */
@Composable
private fun ReportDiscrepancyDialog(
    productName: String,
    onDismiss: () -> Unit,
    onSubmit: (selectedReason: String) -> Unit
) {
    var selectedReason by remember { mutableStateOf("Ingredient list changed on packaging") }
    val reasons = listOf(
        "Ingredient list changed on packaging",
        "Wrong Halal/Haram verdict",
        "Barcode did not match this product",
        "E-Number clarification required",
        "Packaging reformulation / doubtful item"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Report Discrepancy",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = ColorOnSurface
            )
        },
        text = {
            val supportEmail = LocalContext.current.getString(com.example.R.string.support_email)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Report will be sent directly to $supportEmail for review:",
                    fontSize = 12.5.sp,
                    color = ColorOnSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                reasons.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            colors = RadioButtonDefaults.colors(selectedColor = ColorPrimaryMint)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = reason,
                            fontSize = 12.sp,
                            color = ColorOnSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            SkeuoButton(
                onClick = { onSubmit(selectedReason) },
                containerColor = ColorPrimaryMint,
                contentColor = ColorOnPrimary,
                shape = RoundedCornerShape(50),
                depth = 2.dp
            ) {
                Text("Send Report Email", color = ColorOnPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        },
        dismissButton = {
            SkeuoTextButton(
                onClick = onDismiss,
                isDarkSurface = true,
                contentColor = ColorOnSurfaceVariant
            ) {
                Text("Cancel", color = ColorOnSurfaceVariant, fontSize = 12.sp)
            }
        },
        containerColor = ColorSurfaceContainer,
        shape = RoundedCornerShape(16.dp)
    )
}

private fun sendDiscrepancyEmail(context: Context, result: ProductAnalysisResult, reason: String) {
    val recipient = context.getString(com.example.R.string.support_email)
    val subject = "[Halal Scan Report] Discrepancy: ${result.productName}"
    val body = buildString {
        appendLine("Halal Scan Discrepancy Report")
        appendLine("=============================")
        appendLine("Product Name: ${result.productName}")
        if (!result.brand.isNullOrBlank()) appendLine("Brand: ${result.brand}")
        if (!result.barcode.isNullOrBlank()) appendLine("Barcode: ${result.barcode}")
        appendLine("Category: ${result.category.title}")
        appendLine("Verdict: ${result.overallStatus.name}")
        appendLine("Selected Issue: $reason")
        appendLine("Reported Date: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
        if (result.rawIngredientsText.isNotBlank()) {
            appendLine("\nRaw Ingredients Text:")
            appendLine(result.rawIngredientsText)
        }
        appendLine("\nSent via Halal Scan App")
    }

    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$recipient")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }

    try {
        context.startActivity(Intent.createChooser(emailIntent, "Send Report to $recipient"))
    } catch (e: Exception) {
        // Fallback to generic SEND intent if mailto handler is not default
        val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            context.startActivity(Intent.createChooser(fallbackIntent, "Send Report to $recipient"))
        } catch (ignored: Exception) {}
    }
}

private fun shareProductResult(context: Context, result: ProductAnalysisResult) {
    val shareContent = buildString {
        appendLine("Halal Scan Report")
        appendLine("Product: ${result.productName}")
        if (!result.brand.isNullOrBlank()) appendLine("Brand: ${result.brand}")
        if (!result.barcode.isNullOrBlank()) appendLine("Barcode: ${result.barcode}")
        appendLine("Category: ${result.category.title}")
        appendLine("Verdict: ${result.overallStatus.name}")
        appendLine("Summary: ${result.statusSummary}")
        if (result.detectedECodes.isNotEmpty()) {
            appendLine("E-Numbers: ${result.detectedECodes.joinToString { it.code }}")
        }
        appendLine("\nDownload Halal Scan on Google Play:")
        appendLine("https://play.google.com/store/apps/details?id=com.halalscan.zafrox")
    }

    val intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareContent)
        type = "text/plain"
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share Product Report"))
    } catch (e: Exception) {
        android.util.Log.w("ResultDetailScreen", "Cannot open share chooser: ${e.message}")
    }
}

private data class Tuple6<A, B, C, D, E, F>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E,
    val sixth: F
)
