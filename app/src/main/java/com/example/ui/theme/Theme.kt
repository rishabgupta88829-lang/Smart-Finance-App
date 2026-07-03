package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    secondary = EmeraldSecondary,
    tertiary = EmeraldTertiary,
    background = EmeraldBackground,
    surface = EmeraldSurface,
    surfaceVariant = EmeraldSurfaceVariant,
    onPrimary = Color(0xFF022C1C),
    onSecondary = Color(0xFF022C1C),
    onBackground = EmeraldOnSurface,
    onSurface = EmeraldOnSurface,
    onError = Color.White,
    error = EmeraldAlertRed
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldTertiary,
    secondary = EmeraldPrimary,
    tertiary = EmeraldSecondary,
    background = Color(0xFFF9FDFB), // Clean white with subtle fresh mint tint
    surface = Color.White,
    surfaceVariant = Color(0xFFECFDF5),
    onPrimary = Color.White,
    onSecondary = Color(0xFF064E3B),
    onBackground = Color(0xFF064E3B),
    onSurface = Color(0xFF064E3B),
    onError = Color.White,
    error = EmeraldAlertRed
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
