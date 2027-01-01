package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBackIos
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Refined matte skeuomorphic half-pill hardware back tab attached to the edge of the screen.
 * Preserves exact accessibility height (48.dp) with subtle 1.5.dp bevel, hairline rim catchlight,
 * and damped spring tap depression.
 */
@Composable
fun FloatingEdgeBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFF28333D),
    contentColor: Color = Color.White,
    elevation: Dp = 4.dp,
    testTag: String = "floating_edge_back_button"
) {
    val halfPillShape = remember {
        RoundedCornerShape(
            topStart = 0.dp,
            bottomStart = 0.dp,
            topEnd = 24.dp,
            bottomEnd = 24.dp
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentDepth by animateDpAsState(
        targetValue = if (isPressed) 0.5.dp else 1.5.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 620f),
        label = "edge_back_matte_depth"
    )

    val topCap = backgroundColor.skeuoLighten(0.08f)
    val bottomCap = backgroundColor.skeuoDarken(0.08f)
    val bevelColor = backgroundColor.skeuoDarken(0.30f)

    Box(
        modifier = modifier
            .testTag(testTag)
            .shadow(
                elevation = if (isPressed) 1.dp else elevation,
                shape = halfPillShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.35f),
                spotColor = Color.Black.copy(alpha = 0.35f)
            )
            .size(width = 44.dp, height = 48.dp)
            .clip(halfPillShape)
            .background(bevelColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.18f)),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = currentDepth)
                .clip(halfPillShape)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to topCap,
                            0.5f to backgroundColor,
                            1.0f to bottomCap
                        )
                    )
                )
                .border(
                    BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.05f),
                                Color.Black.copy(alpha = 0.20f)
                            )
                        )
                    ),
                    halfPillShape
                )
                .padding(start = 6.dp, end = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBackIos,
                contentDescription = "Back",
                tint = contentColor,
                modifier = Modifier
                    .size(18.dp)
                    .offset(y = if (isPressed) 0.5.dp else 0.dp)
            )
        }
    }
}
