package com.example.ui.screens.directory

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.SkeuoIconButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ECode
import com.example.ui.components.Bubbly3DButton
import com.example.ui.components.GlassBackground
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MintGreenGlow
import com.example.ui.theme.NeonLimeBright
import com.example.ui.theme.NeonLimeDeep
import com.example.ui.theme.NeonLimePrimary
import com.example.ui.theme.StatusHalalGreen
import com.example.ui.theme.StatusHaramRed
import com.example.ui.theme.StatusMashbuhAmber
import com.example.ui.viewmodel.DirectoryViewModel
import com.example.ui.viewmodel.ECodeFilter

@Composable
fun ECodeDirectoryScreen(
    viewModel: DirectoryViewModel,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val eCodesList by viewModel.eCodesList.collectAsStateWithLifecycle()
    val selectedECode by viewModel.selectedECode.collectAsStateWithLifecycle()
    val isDark = true

    GlassBackground(
        modifier = modifier.fillMaxSize()
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent
        ) { innerPadding ->
            if (eCodesList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary.copy(alpha = 0.14f))
                                .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No E-numbers found",
                            color = Color(0xFF94A3B8),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(top = 10.dp, bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(EmeraldPrimary.copy(alpha = 0.14f))
                                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MenuBook,
                                            contentDescription = "Encyclopedia",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "E-Numbers Encyclopedia",
                                            fontSize = 19.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            letterSpacing = (-0.2).sp
                                        )
                                        Text(
                                            text = "E-Numbers Halal & Haram Guide",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MintGreenGlow
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 3D Glass Search Bar
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { viewModel.onSearchQueryChanged(it) },
                                placeholder = {
                                    Text(
                                        "Search E-number or name (e.g. E120, E471)",
                                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                                        fontSize = 13.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = if (isDark) NeonLimePrimary else Color(0xFF059669)
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotBlank()) {
                                        SkeuoIconButton(
                                            onClick = { viewModel.onSearchQueryChanged("") },
                                            isDarkSurface = isDark,
                                            contentColor = if (isDark) Color.White else Color(0xFF064E3B),
                                            capSize = 32.dp
                                        ) {
                                            Icon(
                                                Icons.Default.Clear,
                                                contentDescription = "Clear search",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = Color(0xFF101D26),
                                    unfocusedContainerColor = Color(0xFF0D1820),
                                    focusedBorderColor = EmeraldPrimary,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                    cursorColor = EmeraldPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ecode_search_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(ECodeFilter.entries) { filter ->
                                    val isSelected = selectedFilter == filter
                                    val filterColor = when (filter) {
                                        ECodeFilter.ALL -> EmeraldPrimary
                                        ECodeFilter.HALAL -> StatusHalalGreen
                                        ECodeFilter.HARAM -> StatusHaramRed
                                        ECodeFilter.MASHBUH -> StatusMashbuhAmber
                                    }
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.onFilterSelected(filter) },
                                        label = {
                                            Text(
                                                text = when (filter) {
                                                    ECodeFilter.ALL -> "All Numbers"
                                                    ECodeFilter.HALAL -> "Halal"
                                                    ECodeFilter.HARAM -> "Haram"
                                                    ECodeFilter.MASHBUH -> "Doubtful"
                                                },
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (isSelected) Color.White else Color(0xFF94A3B8)
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = Color(0xFF101D26),
                                            labelColor = Color(0xFF94A3B8),
                                            selectedContainerColor = filterColor.copy(alpha = 0.22f),
                                            selectedLabelColor = Color.White
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = Color.White.copy(alpha = 0.10f),
                                            selectedBorderColor = filterColor.copy(alpha = 0.55f)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    items(eCodesList, key = { it.code }) { eCode ->
                        ECodeGlassCard(
                            eCode = eCode,
                            isDark = isDark,
                            onClick = { viewModel.selectECode(eCode) }
                        )
                    }
                    item {
                        Spacer(modifier = Modifier.height(120.dp))
                    }
                }
            }
        }
    }

    // 3D Glass E-Code Detail Dialog
    selectedECode?.let { eCode ->
        GlassDialog(
            onDismissRequest = { viewModel.selectECode(null) },
            hasLeafBadge = true,
            testTag = "ecode_detail_dialog"
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = eCode.code,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = NeonLimeBright
                    )
                    Text(
                        text = eCode.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                StatusBadge(status = eCode.status, isLarge = true)
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailSection(label = "Category", content = eCode.category)
                DetailSection(label = "Origin / Source", content = eCode.source)
                DetailSection(label = "Description & Islamic Ruling", content = eCode.description)
                if (eCode.commonIn.isNotBlank()) {
                    DetailSection(label = "Common In", content = eCode.commonIn)
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Bubbly3DButton(
                text = "Close",
                onClick = { viewModel.selectECode(null) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "close_ecode_dialog_button"
            )
        }
    }
}

@Composable
private fun ECodeGlassCard(
    eCode: ECode,
    isDark: Boolean,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        isDark = isDark,
        onClick = onClick,
        testTag = "ecode_item_${eCode.code}"
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (isDark) NeonLimeBright else Color(0xFF047857)
                            )
                        ) {
                            append(eCode.code)
                        }
                        withStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = if (isDark) MintGreenGlow.copy(alpha = 0.8f) else Color(0xFF059669)
                            )
                        ) {
                            append("  •  ${eCode.category}")
                        }
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = eCode.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color.White else Color(0xFF064E3B),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Source: ${eCode.source}",
                    fontSize = 12.sp,
                    color = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            StatusBadge(status = eCode.status)
        }
    }
}

@Composable
private fun DetailSection(label: String, content: String) {
    Column {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MintGreenGlow,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = content,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.9f),
            lineHeight = 18.sp
        )
    }
}
