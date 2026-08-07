package com.starrycamping.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val StarCampingColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = NavyDark,
    primaryContainer = NavyCard,
    onPrimaryContainer = CyanLight,
    secondary = CyanLight,
    onSecondary = NavyDark,
    background = NavyDark,
    onBackground = TextPrimary,
    surface = NavyCard,
    onSurface = TextPrimary,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = ScorePoor,
    onError = Color.White
)

@Composable
fun StarCampingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StarCampingColorScheme,
        typography = Typography,
        content = content
    )
}

@Composable
fun MobileTheme(content: @Composable () -> Unit) = StarCampingTheme(content)
