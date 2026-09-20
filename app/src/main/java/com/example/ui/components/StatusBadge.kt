package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IngredientStatus
import com.example.ui.theme.StatusHalalGreen
import com.example.ui.theme.StatusHalalGreenBg
import com.example.ui.theme.StatusHalalGreenBorder
import com.example.ui.theme.StatusHaramRed
import com.example.ui.theme.StatusHaramRedBg
import com.example.ui.theme.StatusHaramRedBorder
import com.example.ui.theme.StatusMashbuhAmber
import com.example.ui.theme.StatusMashbuhAmberBg
import com.example.ui.theme.StatusMashbuhAmberBorder
import com.example.ui.theme.StatusUnknownGray
import com.example.ui.theme.StatusUnknownGrayBg

@Composable
fun StatusBadge(
    status: IngredientStatus,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false
) {
    val isDark = isSystemInDarkTheme()
    val (bgColor, borderColor, textColor, icon) = when (status) {
        IngredientStatus.HALAL -> Quad(
            if (isDark) Color(0xFF064E3B).copy(alpha = 0.4f) else StatusHalalGreenBg,
            if (isDark) Color(0xFF059669).copy(alpha = 0.5f) else StatusHalalGreenBorder,
            if (isDark) Color(0xFF34D399) else StatusHalalGreen,
            Icons.Default.CheckCircle
        )
        IngredientStatus.HARAM -> Quad(
            if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.4f) else StatusHaramRedBg,
            if (isDark) Color(0xFFDC2626).copy(alpha = 0.5f) else StatusHaramRedBorder,
            if (isDark) Color(0xFFFCA5A5) else StatusHaramRed,
            Icons.Default.Close
        )
        IngredientStatus.MASHBUH -> Quad(
            if (isDark) Color(0xFF78350F).copy(alpha = 0.4f) else StatusMashbuhAmberBg,
            if (isDark) Color(0xFFD97706).copy(alpha = 0.5f) else StatusMashbuhAmberBorder,
            if (isDark) Color(0xFFFCD34D) else StatusMashbuhAmber,
            Icons.Default.Warning
        )
        IngredientStatus.UNKNOWN -> Quad(
            if (isDark) Color(0xFF374151).copy(alpha = 0.4f) else StatusUnknownGrayBg,
            if (isDark) Color(0xFF4B5563).copy(alpha = 0.5f) else StatusUnknownGray.copy(alpha = 0.3f),
            if (isDark) Color(0xFFD1D5DB) else StatusUnknownGray,
            Icons.Default.Help
        )
    }

    val paddingH = if (isLarge) 16.dp else 10.dp
    val paddingV = if (isLarge) 8.dp else 4.dp
    val iconSize = if (isLarge) 20.dp else 14.dp
    val fontSize = if (isLarge) 16.sp else 12.sp

    val textToDisplay = if (isLarge) {
        status.displayName.uppercase()
    } else {
        when (status) {
            IngredientStatus.HALAL -> "HALAL"
            IngredientStatus.HARAM -> "HARAM"
            IngredientStatus.MASHBUH -> "MASHBUH"
            IngredientStatus.UNKNOWN -> "UNKNOWN"
        }
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .padding(horizontal = paddingH, vertical = paddingV),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = status.displayName,
            tint = textColor,
            modifier = Modifier.size(iconSize)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = textToDisplay,
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
