package com.onhandrecipes.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val OnHandColors = darkColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = TerracottaDark,
    onPrimaryContainer = Cream,
    secondary = Amber,
    onSecondary = Navy,
    tertiary = Leaf,
    onTertiary = Navy,
    background = Navy,
    onBackground = Cream,
    surface = Surface,
    onSurface = Cream,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = CreamMuted,
    outline = Outline,
    outlineVariant = Outline,
    error = Color(0xFFFF6B6B),
    onError = Navy,
)

/** The app is a fixed dark, editorial theme — it matches the website. */
@Composable
fun OnHandTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_EXPRESSION") isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = OnHandColors,
        typography = OnHandTypography,
        content = content,
    )
}
