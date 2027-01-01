package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF032216),
    primaryContainer = Color(0xFF0D3327),
    onPrimaryContainer = MintGreenSoft,
    secondary = MintGreenGlow,
    onSecondary = Color(0xFF052018),
    secondaryContainer = Color(0xFF14352B),
    onSecondaryContainer = MintGreenSoft,
    background = MatteSlateBg,
    surface = MatteSlateSurface,
    onBackground = TextPrimaryDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = MatteCardSurface,
    onSurfaceVariant = TextSecondaryDark,
    outline = Color(0xFF283B48),
    outlineVariant = Color(0xFF1C2C37)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
