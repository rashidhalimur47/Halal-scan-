package com.example.ui.screens.result

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.model.DetectedIngredient
import com.example.model.ECode
import com.example.model.HalalAlternativeItem
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.model.ProductCategory
import com.example.ui.components.AllergenAlertBanner
import com.example.ui.components.ECodeChip
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusHalalGreen
import com.example.ui.theme.StatusHalalGreenBg
import com.example.ui.theme.StatusHaramRed
import com.example.ui.theme.StatusHaramRedBg
import com.example.ui.theme.StatusMashbuhAmber
import com.example.ui.theme.StatusMashbuhAmberBg
import com.example.ui.viewmodel.ScanViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    var selectedECodeDialog by remember { mutableStateOf<ECode?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Product Verdict", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBackToScan) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Scanner"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.toggleSave(result, isSaved)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (!isSaved) "Saved to bookmarks" else "Removed from bookmarks"
                                )
                            }
                        },
                        modifier = Modifier.testTag("bookmark_button")
                    ) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Save Item",
                            tint = if (isSaved) GoldAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = {
                            shareProductResult(context, result)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share Verdict"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status Hero Banner
            VerdictHeroBanner(result = result)

            // Product Information Header & Category
            ProductHeaderCard(result = result)

            // Islamic Scholarly & Fiqh Jurisprudence Reference Card
            if (!result.islamicScholarlyNote.isNullOrBlank()) {
                IslamicScholarlyCard(note = result.islamicScholarlyNote, status = result.overallStatus)
            }

            // Category Specific Advisory (if present)
            if (!result.categoryAdvisory.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFEFF6FF),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            tint = Color(0xFF1D4ED8),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = result.categoryAdvisory,
                            fontSize = 12.sp,
                            color = Color(0xFF1E3A8A),
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Allergen and Lifestyle Alert (if flagged)
            if (result.allergenAlerts.isNotEmpty() || result.lifestyleAlerts.isNotEmpty()) {
                AllergenAlertBanner(
                    allergenAlerts = result.allergenAlerts,
                    lifestyleAlerts = result.lifestyleAlerts
                )
            }

            // Smart Halal Alternatives Section (when Haram or Mashbuh)
            if (result.overallStatus != IngredientStatus.HALAL && (result.halalAlternatives.isNotEmpty() || result.smartAlternativeItems.isNotEmpty())) {
                SmartHalalAlternativesSection(
                    tips = result.halalAlternatives,
                    smartItems = result.smartAlternativeItems
                )
            }

            // Detected E-Codes (if any)
            if (result.detectedECodes.isNotEmpty()) {
                DetectedECodesSection(
                    eCodes = result.detectedECodes,
                    onECodeClick = { selectedECodeDialog = it }
                )
            }

            // All Identified Ingredients Breakdown
            if (result.detectedIngredients.isNotEmpty()) {
                DetectedIngredientsList(ingredients = result.detectedIngredients)
            }

            // Raw Ingredients Text Accordion
            if (result.rawIngredientsText.isNotBlank()) {
                RawIngredientsCard(
                    text = result.rawIngredientsText,
                    onCopy = {
                        clipboardManager.setText(AnnotatedString(result.rawIngredientsText))
                        scope.launch {
                            snackbarHostState.showSnackbar("Copied ingredients text to clipboard")
                        }
                    }
                )
            }

            // Action: Scan Another Product
            Button(
                onClick = onBackToScan,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("scan_another_button")
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scan Another Product", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }

            // Beautiful Islamic & Scholarly Disclaimer Card (Saves from Gunaah / Liability)
            IslamicDisclaimerCard()

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VerdictHeroBanner(result: ProductAnalysisResult) {
    val (gradientColors, icon, verdictTitle, textColor) = when (result.overallStatus) {
        IngredientStatus.HALAL -> Quad(
            listOf(Color(0xFF047857), Color(0xFF059669)),
            Icons.Default.CheckCircle,
            "HALAL CERTIFIED / SUITABLE",
            Color.White
        )
        IngredientStatus.HARAM -> Quad(
            listOf(Color(0xFF991B1B), Color(0xFFDC2626)),
            Icons.Default.Close,
            "HARAM (PROHIBITED)",
            Color.White
        )
        IngredientStatus.MASHBUH -> Quad(
            listOf(Color(0xFFB45309), Color(0xFFD97706)),
            Icons.Default.Warning,
            "MASHBUH (DOUBTFUL ORIGIN)",
            Color.White
        )
        IngredientStatus.UNKNOWN -> Quad(
            listOf(Color(0xFF334155), Color(0xFF475569)),
            Icons.Default.Fastfood,
            "UNVERIFIED INGREDIENTS",
            Color.White
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(gradientColors))
            .padding(20.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = verdictTitle,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = verdictTitle,
                            color = textColor,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "Based on Islamic jurisprudence analysis",
                            color = textColor.copy(alpha = 0.85f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = result.statusSummary,
                color = textColor,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium
            )

            if (result.haramCount > 0 || result.mashbuhCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (result.haramCount > 0) {
                        PillBadge(label = "${result.haramCount} Haram Item(s)", color = Color(0xFFFEE2E2), textColor = Color(0xFF991B1B))
                    }
                    if (result.mashbuhCount > 0) {
                        PillBadge(label = "${result.mashbuhCount} Doubtful (Mashbuh) Item(s)", color = Color(0xFFFEF3C7), textColor = Color(0xFF92400E))
                    }
                }
            }
        }
    }
}

@Composable
private fun PillBadge(label: String, color: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = label, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ProductHeaderCard(result: ProductAnalysisResult) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!result.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = result.imageUrl,
                    contentDescription = result.productName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F5F9))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(EmeraldPrimary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (result.category) {
                            ProductCategory.COSMETICS -> Icons.Default.Face
                            ProductCategory.PHARMACEUTICALS -> Icons.Default.Medication
                            ProductCategory.FOOD -> Icons.Default.Fastfood
                        },
                        contentDescription = result.category.title,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = EmeraldPrimary.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${result.category.emoji} ${result.category.title}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = result.productName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2
                )
                if (!result.brand.isNullOrBlank()) {
                    Text(
                        text = "Brand: ${result.brand}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!result.barcode.isNullOrBlank()) {
                    Text(
                        text = "Barcode: ${result.barcode}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
                val formattedDate = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(result.scanTimestamp))
                Text(
                    text = "Scanned on $formattedDate",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun SmartHalalAlternativesSection(
    tips: List<String>,
    smartItems: List<HalalAlternativeItem>
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF0FDF4)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, Color(0xFF86EFAC), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(StatusHalalGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Alternatives",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Halal Swaps & Safe Alternatives",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF166534)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            tips.forEach { tip ->
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(text = "• ", color = StatusHalalGreen, fontWeight = FontWeight.Bold)
                    Text(
                        text = tip,
                        fontSize = 13.sp,
                        color = Color(0xFF14532D),
                        lineHeight = 18.sp
                    )
                }
            }

            if (smartItems.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Divider(color = Color(0xFFBBF7D0))
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Recommended 100% Halal Options:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF166534)
                )

                Spacer(modifier = Modifier.height(6.dp))

                smartItems.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFDCFCE7)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${item.recommendedAlternative} (Replaces ${item.originalIngredient})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF166534)
                                )
                                Text(
                                    text = item.category,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF15803D)
                                )
                            }
                            Text(
                                text = "Why safe: ${item.reasonWhySafe}",
                                fontSize = 11.sp,
                                color = Color(0xFF334155),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectedECodesSection(
    eCodes: List<ECode>,
    onECodeClick: (ECode) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Identified E-Number Additives (${eCodes.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                eCodes.forEach { eCode ->
                    ECodeChip(eCode = eCode, onClick = { onECodeClick(eCode) })
                }
            }
        }
    }
}

@Composable
private fun DetectedIngredientsList(ingredients: List<DetectedIngredient>) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Detailed Ingredient Breakdown (${ingredients.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ingredients.forEach { item ->
                    IngredientBreakdownItem(item = item)
                }
            }
        }
    }
}

@Composable
private fun IngredientBreakdownItem(item: DetectedIngredient) {
    val (bgColor, borderColor) = when (item.status) {
        IngredientStatus.HALAL -> Pair(StatusHalalGreenBg, StatusHalalGreen)
        IngredientStatus.HARAM -> Pair(StatusHaramRedBg, StatusHaramRed)
        IngredientStatus.MASHBUH -> Pair(StatusMashbuhAmberBg, StatusMashbuhAmber)
        IngredientStatus.UNKNOWN -> Pair(Color(0xFFF1F5F9), Color(0xFF64748B))
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.name.replaceFirstChar { it.uppercase() },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusBadge(status = item.status)
                }

                if (item.reason.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.reason,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun RawIngredientsCard(
    text: String,
    onCopy: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Raw Ingredient Label Text",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row {
                    IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy text",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (expanded || text.length < 150) text else text.take(150) + "...",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            if (text.length >= 150) {
                Text(
                    text = if (expanded) "Show less" else "Read full label",
                    color = EmeraldPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { expanded = !expanded }
                        .padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun IslamicScholarlyCard(note: String, status: IngredientStatus) {
    val borderColor = when (status) {
        IngredientStatus.HALAL -> Color(0xFF10B981)
        IngredientStatus.HARAM -> Color(0xFFEF4444)
        IngredientStatus.MASHBUH -> Color(0xFFF59E0B)
        IngredientStatus.UNKNOWN -> Color(0xFF6B7280)
    }
    val bgGradient = when (status) {
        IngredientStatus.HALAL -> listOf(Color(0xFFECFDF5), Color(0xFFF0FDF4))
        IngredientStatus.HARAM -> listOf(Color(0xFFFEF2F2), Color(0xFFFFF1F2))
        IngredientStatus.MASHBUH -> listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7))
        IngredientStatus.UNKNOWN -> listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9))
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(bgGradient), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(borderColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            tint = borderColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Islamic Fiqh References",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = borderColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = "Fiqh Note",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = borderColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = note,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                lineHeight = 20.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun IslamicDisclaimerCard() {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.HealthAndSafety,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Islamic Disclaimer & Safety Notice",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "This app is an AI-assisted and database-driven educational tool to analyze ingredients based on Islamic Fiqh standards. While we strive for absolute accuracy, ingredients can change, database errors can happen, and human mistakes are possible. This tool is NOT a substitute for official Halal certification bodies. Always verify physical packaging. May Allah forgive any unintentional errors.",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun shareProductResult(context: Context, result: ProductAnalysisResult) {
    val shareContent = buildString {
        appendLine("🔍 Halal Scan Report")
        appendLine("Product: ${result.productName}")
        if (!result.brand.isNullOrBlank()) appendLine("Brand: ${result.brand}")
        appendLine("Category: ${result.category.title}")
        appendLine("Verdict: ${result.overallStatus.name}")
        appendLine("Summary: ${result.statusSummary}")
        if (result.detectedECodes.isNotEmpty()) {
            appendLine("E-Numbers: ${result.detectedECodes.joinToString { it.code }}")
        }
        appendLine("\nAnalyzed with Halal Scan App")
    }

    val intent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TEXT, shareContent)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(intent, "Share Product Report"))
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
