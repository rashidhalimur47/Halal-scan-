package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Subtle matte luminance helpers for precision-milled skeuomorphic surfaces.
 * Keeps value shifts restrained (6-9%) to achieve a natural matte hardware finish
 * without plastic glare or cartoon gradients.
 */
internal fun Color.skeuoLighten(fraction: Float): Color = lerp(this, Color.White, fraction.coerceIn(0f, 1f))
internal fun Color.skeuoDarken(fraction: Float): Color = lerp(this, Color.Black, fraction.coerceIn(0f, 1f))

/**
 * Refined Matte Skeuomorphic Pill Push Button.
 * Drop-in replacement for Material 3 `Button` with smooth pill-shaped ends,
 * subtle 2.dp under-bevel, 1.dp hairline rim catchlight, and damped tap depression.
 */
@Composable
fun SkeuoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = if (containerColor.luminance() > 0.52f) Color(0xFF0A1F14) else Color.White,
    depth: Dp = 2.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressedActive = isPressed && enabled
    val currentDepth by animateDpAsState(
        targetValue = if (pressedActive) 0.5.dp else if (enabled) depth else 1.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_matte_depth"
    )
    val capScale by animateFloatAsState(
        targetValue = if (pressedActive) 0.988f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_matte_scale"
    )

    val effectiveBase = if (enabled) containerColor else Color(0xFF475569)
    val topColor = effectiveBase.skeuoLighten(0.08f)
    val midColor = effectiveBase
    val bottomColor = effectiveBase.skeuoDarken(0.08f)
    val bevelColor = effectiveBase.skeuoDarken(0.32f)
    val ambientShadow = if (enabled) Color.Black.copy(alpha = 0.28f) else Color.Transparent

    val isLightText = contentColor.luminance() > 0.5f

    Box(
        modifier = modifier
            .scale(capScale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .shadow(
                elevation = if (pressedActive) 1.dp else if (enabled) 4.dp else 0.dp,
                shape = shape,
                ambientColor = ambientShadow,
                spotColor = ambientShadow
            )
            .clip(shape)
            .background(bevelColor)
            .border(
                BorderStroke(0.8.dp, Color.Black.copy(alpha = 0.24f)),
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (isLightText) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.68f),
        contentAlignment = Alignment.Center
    ) {
        // Matte anodized cap layer with crisp 1.dp hairline rim catchlight
        Box(
            modifier = Modifier
                .padding(bottom = currentDepth)
                .matchParentSize()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to topColor,
                            0.5f to midColor,
                            1.0f to bottomColor
                        )
                    )
                )
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.24f),
                                0.45f to Color.White.copy(alpha = 0.06f),
                                1.0f to Color.Black.copy(alpha = 0.18f)
                            )
                        )
                    ),
                    shape = shape
                )
        )

        // Foreground content centered on matte cap
        Row(
            modifier = Modifier
                .padding(bottom = currentDepth)
                .offset(y = if (pressedActive) 0.5.dp else 0.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextStyle provides LocalTextStyle.current.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                content()
            }
        }
    }
}

/**
 * Refined Matte Skeuomorphic Outlined Pill Button.
 * Drop-in replacement for Material 3 `OutlinedButton`.
 */
@Composable
fun SkeuoOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    baseColor: Color? = null,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    borderColor: Color = contentColor.copy(alpha = 0.34f),
    depth: Dp = 1.5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val effectiveBase = baseColor ?: if (isDark) Color(0xFF16222E) else Color(0xFFF3F6F4)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedActive = isPressed && enabled

    val currentDepth by animateDpAsState(
        targetValue = if (pressedActive) 0.5.dp else depth,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_outlined_matte_depth"
    )
    val capScale by animateFloatAsState(
        targetValue = if (pressedActive) 0.99f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_outlined_matte_scale"
    )

    val topCap = effectiveBase.skeuoLighten(if (isDark) 0.06f else 0.35f)
    val bottomCap = effectiveBase.skeuoDarken(if (isDark) 0.08f else 0.05f)
    val bevel = effectiveBase.skeuoDarken(if (isDark) 0.30f else 0.18f)

    Box(
        modifier = modifier
            .scale(capScale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
            .shadow(
                elevation = if (pressedActive) 1.dp else 2.5.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.12f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.32f else 0.12f)
            )
            .clip(shape)
            .background(bevel)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor.copy(alpha = 0.14f)),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.6f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = currentDepth)
                .matchParentSize()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topCap, bottomCap)))
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDark) 0.18f else 0.75f),
                                Color.Black.copy(alpha = if (isDark) 0.18f else 0.06f)
                            )
                        )
                    ),
                    shape
                )
        )

        Row(
            modifier = Modifier
                .padding(bottom = currentDepth)
                .offset(y = if (pressedActive) 0.5.dp else 0.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextStyle provides LocalTextStyle.current.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold
                )
            ) {
                content()
            }
        }
    }
}

/**
 * Low-profile Matte Skeuomorphic Pill Keycap for secondary / text actions.
 * Drop-in replacement for Material 3 `TextButton`.
 */
@Composable
fun SkeuoTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    contentColor: Color = MaterialTheme.colorScheme.primary,
    isDarkSurface: Boolean = isSystemInDarkTheme(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedActive = isPressed && enabled

    val currentDepth by animateDpAsState(
        targetValue = if (pressedActive) 0.5.dp else 1.5.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_text_matte_depth"
    )
    val capScale by animateFloatAsState(
        targetValue = if (pressedActive) 0.99f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_text_matte_scale"
    )

    val topCap = if (isDarkSurface) Color(0xFF1A2836) else Color(0xFFF8FAF9)
    val bottomCap = if (isDarkSurface) Color(0xFF121D28) else Color(0xFFEDF1EF)
    val bevelColor = if (isDarkSurface) Color(0xFF0A1118) else Color(0xFFD0D8D4)
    val topRim = if (isDarkSurface) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.85f)

    Box(
        modifier = modifier
            .scale(capScale)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
            .shadow(
                elevation = if (pressedActive) 0.dp else 1.5.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (isDarkSurface) 0.25f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (isDarkSurface) 0.25f else 0.10f)
            )
            .clip(shape)
            .background(bevelColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor.copy(alpha = 0.14f)),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.55f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = currentDepth)
                .matchParentSize()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topCap, bottomCap)))
                .border(
                    BorderStroke(
                        0.8.dp,
                        Brush.verticalGradient(
                            listOf(topRim, Color.Black.copy(alpha = if (isDarkSurface) 0.22f else 0.08f))
                        )
                    ),
                    shape
                )
        )

        Row(
            modifier = Modifier
                .padding(bottom = currentDepth)
                .offset(y = if (pressedActive) 0.5.dp else 0.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextStyle provides LocalTextStyle.current.copy(
                    color = contentColor,
                    fontWeight = FontWeight.Medium
                )
            ) {
                content()
            }
        }
    }
}

/**
 * Circular Precision-Milled Matte Hardware Icon Button.
 * Preserves a full 48.dp x 48.dp accessible touch target with subtle matte shading,
 * hairline catchlight rim, and restrained tap depression (no shiny specular blobs).
 */
@Composable
fun SkeuoIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDarkSurface: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    capSize: Dp = 38.dp,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedActive = isPressed && enabled

    val currentDepth by animateDpAsState(
        targetValue = if (pressedActive) 0.5.dp else 1.5.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_icon_matte_depth"
    )
    val capScale by animateFloatAsState(
        targetValue = if (pressedActive) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "skeuo_icon_matte_scale"
    )

    val base = containerColor ?: if (isDarkSurface) Color(0xFF192734) else Color(0xFFF1F5F3)
    val resolvedContent = contentColor ?: if (base.luminance() > 0.52f) Color(0xFF1E293B) else Color.White

    val topCap = base.skeuoLighten(if (base.luminance() > 0.5f) 0.35f else 0.09f)
    val bottomCap = base.skeuoDarken(if (base.luminance() > 0.5f) 0.06f else 0.09f)
    val bevelColor = base.skeuoDarken(if (base.luminance() > 0.5f) 0.22f else 0.34f)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp, color = resolvedContent.copy(alpha = 0.18f)),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .alpha(if (enabled) 1f else 0.5f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .scale(capScale)
                .size(capSize)
                .shadow(
                    elevation = if (pressedActive) 1.dp else 3.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.32f),
                    spotColor = Color.Black.copy(alpha = 0.32f)
                )
                .clip(CircleShape)
                .background(bevelColor)
                .border(
                    BorderStroke(
                        0.8.dp,
                        Color.Black.copy(alpha = 0.22f)
                    ),
                    CircleShape
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            // Subtle matte circular cap with hairline catchlight
            Box(
                modifier = Modifier
                    .padding(bottom = currentDepth)
                    .size(capSize)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(topCap, base, bottomCap)))
                    .border(
                        BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (isDarkSurface) 0.22f else 0.72f),
                                    Color.Black.copy(alpha = 0.18f)
                                )
                            )
                        ),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides resolvedContent) {
                    Box(modifier = Modifier.offset(y = if (pressedActive) 0.5.dp else 0.dp)) {
                        content()
                    }
                }
            }
        }
    }
}
