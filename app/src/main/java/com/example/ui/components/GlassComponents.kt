package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.MatteBorderSubtle
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteCardSurfaceBottom
import com.example.ui.theme.MatteSlateBg
import com.example.ui.theme.MintGreenGlow
import com.example.ui.theme.NeonLimePrimary
import com.example.ui.theme.StatusHalalGreen
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark

/**
 * Clean minimal verification emblem replacing the old cartoonish 3D leaf icon.
 */
@Composable
fun Cute3DLeafIcon(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(EmeraldPrimary.copy(alpha = 0.14f))
            .border(1.dp, EmeraldPrimary.copy(alpha = 0.38f), CircleShape)
            .testTag("cute_3d_leaf_icon"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.VerifiedUser,
            contentDescription = "Halal Verified",
            tint = EmeraldPrimary,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

/**
 * Sleek dark matte emerald-and-slate ambient background.
 * Removes all floating glass bubbles and neon gradient blobs.
 */
@Composable
fun GlassBackground(
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val bgBase = Brush.verticalGradient(
        listOf(
            Color(0xFF09131A),
            MatteSlateBg,
            Color(0xFF071015)
        )
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBase)
            .drawBehind {
                val canvasWidth = size.width
                // Single restrained top-center emerald atmosphere for depth without neon glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            EmeraldPrimary.copy(alpha = 0.08f),
                            Color(0xFF0B251F).copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(canvasWidth * 0.5f, 0f),
                        radius = canvasWidth * 0.95f
                    ),
                    radius = canvasWidth * 0.95f,
                    center = Offset(canvasWidth * 0.5f, 0f)
                )
            }
    ) {
        content()
    }
}

/**
 * Sleek Dark Matte Slate-Emerald Card with crisp 1.dp hairline border.
 * Removes glossy top white sheen, bright neon borders, and protruding 3D corner leaves.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    hasLeafBadge: Boolean = false,
    leafText: String? = null,
    isDark: Boolean = true,
    backgroundBrush: Brush? = null,
    backgroundColor: Color? = null,
    onClick: (() -> Unit)? = null,
    testTag: String = "glass_card",
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)

    val cardBg = backgroundBrush ?: if (backgroundColor != null) {
        androidx.compose.ui.graphics.SolidColor(backgroundColor)
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MatteCardSurface,
                MatteCardSurfaceBottom
            )
        )
    }

    val borderColor = if (hasLeafBadge) {
        EmeraldPrimary.copy(alpha = 0.30f)
    } else {
        MatteBorderSubtle
    }

    Box(
        modifier = modifier
            .testTag(testTag)
            .shadow(
                elevation = 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.35f)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(cardBg)
                .border(BorderStroke(1.dp, borderColor), shape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(onClick = onClick)
                    } else Modifier
                )
        ) {
            content()
        }
    }
}

/**
 * High-contrast dark matte modal dialog with crisp 1.dp border and dark backdrop scrim.
 */
@Composable
fun GlassDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    hasLeafBadge: Boolean = true,
    testTag: String = "glass_dialog",
    content: @Composable ColumnScope.() -> Unit
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.80f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* Consume clicks inside dialog */ }
                    )
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    hasLeafBadge = hasLeafBadge,
                    backgroundBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF12212B),
                            Color(0xFF0C161D)
                        )
                    ),
                    testTag = testTag
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * Primary Matte Skeuomorphic Pill Button (compatibility wrapper).
 */
@Composable
fun Bubbly3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    isDark: Boolean = true,
    buttonHeight: Dp = 52.dp,
    testTag: String = "bubbly_3d_button"
) {
    val shape = RoundedCornerShape(50)
    val baseColor = if (enabled) EmeraldPrimary else Color(0xFF475569)
    val textColor = if (enabled) Color(0xFF032216) else Color(0xFFE2E8F0)

    SkeuoButton(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        containerColor = baseColor,
        contentColor = textColor,
        depth = 2.dp,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = buttonHeight)
            .testTag(testTag)
    ) {
        leadingIcon?.let {
            it()
            Spacer(modifier = Modifier.width(8.dp))
        }

        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            letterSpacing = 0.1.sp
        )

        trailingIcon?.let {
            Spacer(modifier = Modifier.width(8.dp))
            it()
        }
    }
}

/**
 * Secondary Refined Matte Pill Button.
 */
@Composable
fun FrostedGlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    isDark: Boolean = true,
    testTag: String = "frosted_glass_button"
) {
    val shape = RoundedCornerShape(50)
    val baseColor = if (isDark) Color(0xFF16242E) else Color(0xFFEBF2EE)
    val contentColor = if (isDark) TextPrimaryDark else Color(0xFF0F291E)

    SkeuoOutlinedButton(
        onClick = onClick,
        shape = shape,
        baseColor = baseColor,
        contentColor = contentColor,
        borderColor = if (isDark) EmeraldPrimary.copy(alpha = 0.32f) else EmeraldPrimary.copy(alpha = 0.35f),
        depth = 1.5.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier.testTag(testTag)
    ) {
        leadingIcon?.let {
            it()
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

/**
 * Clean Pill Status Badge with crisp 1.dp border.
 */
@Composable
fun GlassPillBadge(
    text: String,
    color: Color = EmeraldPrimary,
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    leadingEmojiOrIcon: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Surface(
        shape = shape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.36f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            leadingEmojiOrIcon?.let {
                it()
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = color
            )
        }
    }
}

/**
 * Clean Editorial Verification Summary Preview Card for Onboarding Page 1.
 * Replaces the toy-like progress bar card with realistic Halal verification structure.
 */
@Composable
fun GlassAndGreenHeroCard(
    modifier: Modifier = Modifier,
    onNextClick: (() -> Unit)? = null,
    onPlusClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .widthIn(max = 360.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            hasLeafBadge = true,
            testTag = "glass_and_green_hero_card"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(EmeraldPrimary.copy(alpha = 0.15f))
                            .border(1.dp, EmeraldPrimary.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = "Halal Verified",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Halal Scanner",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimaryDark,
                            letterSpacing = (-0.2).sp
                        )
                        Text(
                            text = "Ingredient & Barcode Verification",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = MintGreenGlow
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Realistic sample verification summary row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0B161D),
                    border = BorderStroke(1.dp, MatteBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Instant Check",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimaryDark
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(StatusHalalGreen.copy(alpha = 0.14f))
                                    .border(1.dp, StatusHalalGreen.copy(alpha = 0.35f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = StatusHalalGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Verified Halal",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusHalalGreen
                                )
                            }
                        }

                        Text(
                            text = "Checks barcode databases, OCR labels, and E-number rulings against trusted Sunni Fiqh standards.",
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = TextSecondaryDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Step 1 of 3",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondaryDark
                    )

                    Bubbly3DButton(
                        text = "Continue",
                        onClick = { onNextClick?.invoke() },
                        buttonHeight = 44.dp,
                        testTag = "hero_card_next_button"
                    )
                }
            }
        }
    }
}

/**
 * Clean Matte Dialog shown when a barcode is not found in food databases.
 */
@Composable
fun BarcodeNotFoundGlassDialog(
    barcode: String,
    onScanIngredients: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        hasLeafBadge = true,
        testTag = "barcode_not_found_dialog"
    ) {
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(EmeraldPrimary.copy(alpha = 0.14f))
                .border(1.dp, EmeraldPrimary.copy(alpha = 0.38f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.SearchOff,
                contentDescription = "Not Found",
                tint = EmeraldPrimary,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Product Not Found",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimaryDark,
            textAlign = TextAlign.Center
        )

        Text(
            text = "Barcode: $barcode",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MintGreenGlow,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "This product was not found in Open Food Facts or USDA FoodData Central. You can scan the ingredients list directly on the packaging with your camera.",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontWeight = FontWeight.Normal,
            color = TextSecondaryDark,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Bubbly3DButton(
            text = "Scan Ingredients with Camera",
            onClick = onScanIngredients,
            modifier = Modifier.fillMaxWidth(),
            testTag = "scan_ingredients_action_button"
        )

        Spacer(modifier = Modifier.height(10.dp))

        FrostedGlassButton(
            text = "Scan Later",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            testTag = "dismiss_dialog_button"
        )
    }
}
