package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AllergenAlertBanner(
    allergenAlerts: List<String>,
    lifestyleAlerts: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    if (allergenAlerts.isEmpty() && lifestyleAlerts.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x38451A03))
            .border(1.dp, Color(0x66F59E0B), RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = "Allergen Warning",
                tint = Color(0xFFFBBF24),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Dietary / Allergen Flag",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color(0xFFFDE68A)
            )
        }

        if (allergenAlerts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Matches your personal allergen profile: " + allergenAlerts.joinToString(", "),
                fontSize = 13.sp,
                color = Color(0xFFFEF3C7),
                fontWeight = FontWeight.Medium
            )
        }

        if (lifestyleAlerts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            for (alert in lifestyleAlerts) {
                Text(
                    text = "• $alert",
                    fontSize = 12.sp,
                    color = Color(0xFFFDE68A)
                )
            }
        }
    }
}
