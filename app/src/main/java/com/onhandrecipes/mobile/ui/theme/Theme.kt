package com.onhandrecipes.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val OnHandDarkColorScheme = darkColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = TerracottaDark,
    onPrimaryContainer = Cream,
    secondary = Amber,
    onSecondary = Navy,
    secondaryContainer = Color(0xFF3A2D14),
    onSecondaryContainer = Color(0xFFFFDEA6),
    tertiary = Leaf,
    onTertiary = Navy,
    tertiaryContainer = Color(0xFF1A3A28),
    onTertiaryContainer = Color(0xFFB7F0C9),
    background = Navy,
    onBackground = Cream,
    surface = Surface,
    onSurface = Cream,
    surfaceContainerLowest = NavyDeep,
    surfaceContainerLow = Surface,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceVariant,
    surfaceContainerHighest = SurfaceHighest,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = CreamMuted,
    outline = Outline,
    outlineVariant = OutlineSoft,
    error = Color(0xFFFF6B6B),
    onError = Navy,
)

val OnHandLightColorScheme = lightColorScheme(
    primary = TerracottaLight,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = OnTerracottaContainerLight,
    secondary = AmberLight,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = OnAmberContainerLight,
    tertiary = LeafLight,
    onTertiary = Color.White,
    tertiaryContainer = LeafContainerLight,
    onTertiaryContainer = OnLeafContainerLight,
    background = LinenBackground,
    onBackground = InkPrimary,
    surface = LinenSurface,
    onSurface = InkPrimary,
    surfaceContainerLowest = LinenSurface,
    surfaceContainerLow = LinenContainerLow,
    surfaceContainer = LinenContainer,
    surfaceContainerHigh = LinenContainerHigh,
    surfaceContainerHighest = LinenContainerHighest,
    surfaceVariant = LinenSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = LinenOutline,
    outlineVariant = LinenOutlineSoft,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

private val OnHandShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

/** Editorial Material 3 theme supporting both Light and Dark color schemes. */
@Composable
fun OnHandTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) OnHandDarkColorScheme else OnHandLightColorScheme,
        typography = OnHandTypography,
        shapes = OnHandShapes,
        content = content,
    )
}
