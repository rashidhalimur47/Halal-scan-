package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent

/**
 * Top Bar / HUD Pill showing the user's daily free scan quota.
 * Gives immediate visual feedback (e.g. ⚡ 3/3 Free Scans, 2/3, 1/3, 0/3, or 👑 PRO).
 */
@Composable
fun DailyScanQuotaPill(
    isPremium: Boolean,
    remainingScans: Int,
    maxScans: Int = 3,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isPremium) {
        // Pro User Pill
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1E1402).copy(alpha = 0.90f),
            border = androidx.compose.foundation.BorderStroke(1.2.dp, GoldAccent),
            shadowElevation = 6.dp,
            modifier = modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .testTag("quota_pill_pro")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = "Pro Active",
                    tint = GoldAccent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PRO • Unlimited",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldAccent,
                    letterSpacing = 0.3.sp
                )
            }
        }
    } else {
        val hasScansLeft = remainingScans > 0
        val transition = rememberInfiniteTransition(label = "pulse_limit")
        val pulseScale by if (!hasScansLeft) {
            transition.animateFloat(
                initialValue = 1f,
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(
                    animation = tween(900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "scale"
            )
        } else {
            remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
        }

        val pillBgColor = if (hasScansLeft) {
            Color(0xFF0F172A).copy(alpha = 0.88f)
        } else {
            Color(0xFF451A03).copy(alpha = 0.92f)
        }

        val borderColor = if (hasScansLeft) {
            Color(0xFF10B981).copy(alpha = 0.6f)
        } else {
            Color(0xFFF59E0B)
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = pillBgColor,
            border = androidx.compose.foundation.BorderStroke(1.2.dp, borderColor),
            shadowElevation = if (hasScansLeft) 4.dp else 8.dp,
            modifier = modifier
                .scale(pulseScale)
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
                .testTag("quota_pill_free")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (hasScansLeft) Icons.Default.Bolt else Icons.Default.AutoAwesome,
                    contentDescription = "Daily Quota",
                    tint = if (hasScansLeft) Color(0xFF10B981) else Color(0xFFF59E0B),
                    modifier = Modifier.size(15.dp)
                )

                Spacer(modifier = Modifier.width(5.dp))

                Text(
                    text = if (hasScansLeft) "$remainingScans/$maxScans Free Scans" else "0/$maxScans • Upgrade",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasScansLeft) Color.White else Color(0xFFFCD34D),
                    letterSpacing = 0.2.sp
                )

                Spacer(modifier = Modifier.width(6.dp))

                // 3 Dot Visual Progress Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 1..maxScans) {
                        val isAvailable = i <= remainingScans
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isAvailable) Color(0xFF10B981) else Color(0xFF475569)
                                )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Modern Dashboard Card explaining the 3 Free Scans Daily limit.
 * Shown on the main scanner landing page.
 */
@Composable
fun DailyScanQuotaDashboardCard(
    isPremium: Boolean,
    remainingScans: Int,
    maxScans: Int = 3,
    onOpenPremium: () -> Unit,
    onShowQuotaInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPremium) Color(0xFF1A1708) else Color(0xFF111F28)
        ),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isPremium) GoldAccent.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPremium) GoldAccent.copy(alpha = 0.18f) else Color(0xFF10B981).copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPremium) Icons.Default.WorkspacePremium else Icons.Default.Bolt,
                            contentDescription = null,
                            tint = if (isPremium) GoldAccent else Color(0xFF10B981),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = if (isPremium) "HalalScan Pro Active" else "Daily Free AI Scans",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPremium) GoldAccent else Color.White
                        )
                        Text(
                            text = if (isPremium) "Unlimited AI verifications active" else "3 Free scans per day • Resets daily",
                            fontSize = 11.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                if (!isPremium) {
                    SkeuoTextButton(
                        onClick = onShowQuotaInfo,
                        isDarkSurface = true,
                        contentColor = Color(0xFFCBD5E1),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Quota Info",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Info", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (isPremium) {
                // Pro Badge Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF2A2006), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Unlimited Barcode & Camera AI Vision Scans Unlocked",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFFDE68A)
                    )
                }
            } else {
                // Free Tier 3-Step Progress Tracker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (i in 1..maxScans) {
                        val isAvailable = i <= remainingScans
                        val isCurrentStep = i == remainingScans
                        val boxColor = if (isAvailable) Color(0xFF10B981).copy(alpha = 0.15f) else Color(0xFF0F172A)
                        val borderCol = if (isAvailable) Color(0xFF10B981) else Color(0xFF334155)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(boxColor)
                                .border(1.dp, borderCol, RoundedCornerShape(10.dp))
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isAvailable) Icons.Default.Bolt else Icons.Default.Check,
                                        contentDescription = null,
                                        tint = if (isAvailable) Color(0xFF10B981) else Color(0xFF64748B),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Scan $i",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAvailable) Color.White else Color(0xFF64748B)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isAvailable) "Ready" else "Used",
                                    fontSize = 10.sp,
                                    color = if (isAvailable) Color(0xFF34D399) else Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Upgrade Hook Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF172731))
                        .border(1.dp, GoldAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable { onOpenPremium() }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (remainingScans == 0) "Daily limit reached • Get Pro Unlimited" else "Need unlimited scans? Go Pro",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF1F5F9)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Upgrade",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF59E0B)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Educational dialog explaining how the 3 free scans quota works and how it resets.
 */
@Composable
fun DailyQuotaInfoDialog(
    remainingScans: Int,
    maxScans: Int = 3,
    onDismiss: () -> Unit,
    onOpenPremium: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        title = {
            Text(
                text = "Daily Free Scan Allowance",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Every user receives 3 Free High-Precision AI Scans each day. The quota resets automatically every night at 12:00 AM (midnight).",
                    fontSize = 14.sp,
                    color = Color(0xFFCBD5E1),
                    lineHeight = 20.sp
                )

                // Current Status Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Today's Remaining Scans",
                                fontSize = 12.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "$remainingScans of $maxScans available",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingScans > 0) Color(0xFF10B981) else Color(0xFFEF4444)
                            )
                        }

                        // Mini visual dots
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (i in 1..maxScans) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (i <= remainingScans) Color(0xFF10B981) else Color(0xFF475569))
                                )
                            }
                        }
                    }
                }

                // Pro Perks
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF13222C), RoundedCornerShape(12.dp))
                        .border(1.dp, EmeraldPrimary.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "HalalScan Pro Benefits",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• Unlimited Barcode & Camera Scans", fontSize = 12.sp, color = Color.White)
                    Text("• Deep AI Multimodal OCR Analysis", fontSize = 12.sp, color = Color.White)
                    Text("• Offline 450+ E-Codes Encyclopedia", fontSize = 12.sp, color = Color.White)
                }
            }
        },
        confirmButton = {
            SkeuoButton(
                onClick = {
                    onDismiss()
                    onOpenPremium()
                },
                containerColor = EmeraldPrimary,
                contentColor = Color(0xFF032216),
                shape = RoundedCornerShape(50),
                depth = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upgrade to Unlimited Pro", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            SkeuoTextButton(
                onClick = onDismiss,
                isDarkSurface = true,
                contentColor = Color(0xFFCBD5E1),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Got it", color = Color(0xFFCBD5E1))
            }
        }
    )
}
