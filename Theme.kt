package com.productratelist.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val HeaderBrush = Brush.linearGradient(listOf(Color(0xFF0B3C49), Color(0xFF1B7F8F)))

private val Light = lightColorScheme(
    primary = Color(0xFF0F4C5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EEF3),
    onPrimaryContainer = Color(0xFF05303A),
    background = Color(0xFFF4F7F9),
    onBackground = Color(0xFF14212A),
    surface = Color.White,
    onSurface = Color(0xFF14212A),
    surfaceVariant = Color(0xFFEAF0F3),
    onSurfaceVariant = Color(0xFF55646E),
    error = Color(0xFFB3261E)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6FC6D6),
    onPrimary = Color(0xFF00363F),
    primaryContainer = Color(0xFF134B58),
    onPrimaryContainer = Color(0xFFD3EEF3),
    background = Color(0xFF0E1519),
    onBackground = Color(0xFFE3EAEE),
    surface = Color(0xFF172127),
    onSurface = Color(0xFFE3EAEE),
    surfaceVariant = Color(0xFF212D34),
    onSurfaceVariant = Color(0xFFA6B4BC),
    error = Color(0xFFF2B8B5)
)

@Composable
fun ProductRateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        content = content
    )
}
