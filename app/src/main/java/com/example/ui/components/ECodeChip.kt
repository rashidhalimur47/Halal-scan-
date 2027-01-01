package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import com.example.model.ECode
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

@Composable
fun ECodeChip(
    eCode: ECode,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (dotColor, bgColor, borderColor, textColor, subtextColor) = when (eCode.status) {
        IngredientStatus.HALAL -> Tuple5(
            Color(0xFF34D399),
            Color(0xFF064E3B).copy(alpha = 0.35f),
            Color(0xFF059669).copy(alpha = 0.5f),
            Color.White,
            Color(0xFF6EE7B7)
        )
        IngredientStatus.HARAM -> Tuple5(
            Color(0xFFEF4444),
            Color(0xFF7F1D1D).copy(alpha = 0.35f),
            Color(0xFFDC2626).copy(alpha = 0.5f),
            Color.White,
            Color(0xFFFCA5A5)
        )
        IngredientStatus.MASHBUH -> Tuple5(
            Color(0xFFF59E0B),
            Color(0xFF78350F).copy(alpha = 0.35f),
            Color(0xFFD97706).copy(alpha = 0.5f),
            Color.White,
            Color(0xFFFDE68A)
        )
        IngredientStatus.UNKNOWN -> Tuple5(
            Color(0xFF94A3B8),
            Color(0xFF1E293B).copy(alpha = 0.5f),
            Color(0xFF475569).copy(alpha = 0.5f),
            Color.White,
            Color(0xFF94A3B8)
        )
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = eCode.code,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = textColor
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = eCode.name,
            fontSize = 12.sp,
            color = subtextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class Tuple5<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
