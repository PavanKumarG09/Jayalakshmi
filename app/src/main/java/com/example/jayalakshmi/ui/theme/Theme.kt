package com.example.jayalakshmi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val JayalakshmiColors = lightColorScheme(
    primary = Burgundy,
    onPrimary = Ivory,
    primaryContainer = SoftBeige,
    onPrimaryContainer = BurgundyDark,
    secondary = AntiqueGold,
    onSecondary = Charcoal,
    background = Ivory,
    onBackground = Charcoal,
    surface = Ivory,
    onSurface = Charcoal,
    surfaceVariant = SoftBeige,
    onSurfaceVariant = WarmGrey,
    outline = WarmGrey,
    error = StatusPending,
    onError = Color.White
)

@Composable
fun JayalakshmiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = JayalakshmiColors,
        typography = Typography,
        content = content
    )
}