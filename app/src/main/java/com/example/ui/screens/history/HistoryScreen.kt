package com.example.ui.screens.history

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import com.example.ui.components.SkeuoIconButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.entity.SavedItemEntity
import com.example.model.IngredientStatus
import com.example.model.ProductAnalysisResult
import com.example.ui.components.Bubbly3DButton
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.GlassBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteSlateSurface
import com.example.ui.theme.MintGreenGlow
import com.example.ui.viewmodel.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onSelectProduct: (ProductAnalysisResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Scan History, 1: Saved Items
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    val scanHistory by viewModel.scanHistory.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedItems.collectAsStateWithLifecycle()
    val isDark = true

    GlassBackground(
        modifier = modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 10.dp, start = 16.dp, end = 16.dp, bottom = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldPrimary.copy(alpha = 0.14f))
                                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.38f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (selectedTab) {
                                        0 -> Icons.Default.History
                                        else -> Icons.Default.Bookmark
                                    },
                                    contentDescription = "Title",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when (selectedTab) {
                                        0 -> "Scan History"
                                        else -> "Saved Pantry"
                                    },
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (selectedTab == 0) "Recent barcode & label checks" else "Saved Halal Pantry",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }

                        // Top Action Icons
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedTab == 0 && scanHistory.isNotEmpty()) {
                                SkeuoIconButton(
                                    onClick = { showClearHistoryDialog = true },
                                    isDarkSurface = isDark,
                                    containerColor = if (isDark) Color(0xFF3A1D22) else Color(0xFFFEE2E2),
                                    contentColor = Color(0xFFEF4444),
                                    capSize = 38.dp,
                                    modifier = Modifier.testTag("clear_history_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteSweep,
                                        contentDescription = "Clear History",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Minimal Slate Tab Bar
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = Color.Transparent,
                        contentColor = EmeraldPrimary,
                        divider = {
                            HorizontalDivider(thickness = 1.dp, color = MatteBorderSubtle)
                        },
                        indicator = { tabPositions ->
                            TabRowDefaults.SecondaryIndicator(
                                Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = EmeraldPrimary
                            )
                        }
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedTab == 0) EmeraldLight else Color(0xFF94A3B8)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "History (${scanHistory.size})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (selectedTab == 0) Color.White else Color(0xFF94A3B8)
                                    )
                                }
                            }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedTab == 1) EmeraldLight else Color(0xFF94A3B8)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Pantry (${savedItems.size})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = if (selectedTab == 1) Color.White else Color(0xFF94A3B8)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (selectedTab == 0) {
                    // Scan History Tab
                    if (scanHistory.isEmpty()) {
                        EmptyHistoryState(
                            message = "No products scanned yet",
                            subMessage = "Scan a product barcode or ingredients packaging",
                            isPantry = false,
                            isDark = isDark
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(scanHistory, key = { it.barcode ?: it.productName + it.scanTimestamp }) { result ->
                                HistoryGlassCard(
                                    result = result,
                                    isDark = isDark,
                                    onClick = { onSelectProduct(result) }
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.height(120.dp))
                            }
                        }
                    }
                } else {
                    // Saved Items Tab
                    if (savedItems.isEmpty()) {
                        EmptyHistoryState(
                            message = "No items in Halal Pantry",
                            subMessage = "Tap 'Save to Pantry' on any product result",
                            isPantry = true,
                            isDark = isDark
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(savedItems, key = { it.id }) { item ->
                                SavedItemGlassCard(
                                    item = item,
                                    isDark = isDark,
                                    onClick = {
                                        val product = savedItemToProduct(item)
                                        onSelectProduct(product)
                                    }
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.height(120.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryDialog) {
        GlassDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            hasLeafBadge = false,
            testTag = "clear_history_dialog"
        ) {
            Text(
                text = "Clear Scan History?",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "This will permanently remove all past scan records from local memory.",
                fontSize = 13.sp,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(18.dp))

            Bubbly3DButton(
                text = "Clear All Records",
                onClick = {
                    viewModel.clearAllHistory()
                    showClearHistoryDialog = false
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            FrostedGlassButton(
                text = "Cancel",
                onClick = { showClearHistoryDialog = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EmptyHistoryState(
    message: String,
    subMessage: String,
    isPantry: Boolean,
    isDark: Boolean
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.10f))
                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPantry) Icons.Default.Bookmark else Icons.Default.History,
                    contentDescription = null,
                    tint = EmeraldLight,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subMessage,
                fontSize = 13.sp,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HistoryGlassCard(
    result: ProductAnalysisResult,
    isDark: Boolean,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        isDark = isDark,
        hasLeafBadge = false,
        onClick = onClick,
        testTag = "history_card_${result.barcode ?: result.productName}"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!result.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = result.imageUrl,
                    contentDescription = result.productName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MatteSlateSurface)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MatteSlateSurface)
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (result.category) {
                            com.example.model.ProductCategory.COSMETICS -> Icons.Default.Face
                            com.example.model.ProductCategory.PHARMACEUTICALS -> Icons.Default.Medication
                            com.example.model.ProductCategory.FOOD -> Icons.Default.Fastfood
                        },
                        contentDescription = null,
                        tint = EmeraldLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.productName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color(0xFF064E3B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!result.brand.isNullOrBlank()) {
                    Text(
                        text = result.brand,
                        fontSize = 12.sp,
                        color = if (isDark) MintGreenGlow else Color(0xFF059669),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val formattedDate = remember(result.scanTimestamp) {
                    SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(result.scanTimestamp))
                }

                Text(
                    text = "${result.category.title} • $formattedDate",
                    fontSize = 11.sp,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            StatusBadge(status = result.overallStatus)
        }
    }
}

@Composable
private fun SavedItemGlassCard(
    item: SavedItemEntity,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val status = try {
        IngredientStatus.valueOf(item.overallStatus)
    } catch (e: Exception) {
        IngredientStatus.UNKNOWN
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        isDark = isDark,
        hasLeafBadge = false,
        onClick = onClick,
        testTag = "saved_item_${item.id}"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!item.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.productName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MatteSlateSurface)
                        .border(1.dp, MatteBorderSubtle, RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MatteSlateSurface)
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = EmeraldLight,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color(0xFF064E3B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!item.brand.isNullOrBlank()) {
                    Text(
                        text = item.brand,
                        fontSize = 12.sp,
                        color = if (isDark) MintGreenGlow else Color(0xFF059669),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val formattedDate = remember(item.savedAtTimestamp) {
                    SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(item.savedAtTimestamp))
                }

                Text(
                    text = "Saved • $formattedDate",
                    fontSize = 11.sp,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            StatusBadge(status = status)
        }
    }
}

private fun savedItemToProduct(item: SavedItemEntity): ProductAnalysisResult {
    val status = try {
        IngredientStatus.valueOf(item.overallStatus)
    } catch (e: Exception) {
        IngredientStatus.UNKNOWN
    }
    return ProductAnalysisResult(
        productName = item.productName,
        barcode = item.barcode,
        brand = item.brand,
        imageUrl = item.imageUrl,
        rawIngredientsText = "",
        overallStatus = status,
        statusSummary = item.statusSummary,
        scanTimestamp = item.savedAtTimestamp
    )
}

