package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DexDarkColorScheme = darkColorScheme(
    primary = DexCrimson,
    onPrimary = DexOffWhite,
    primaryContainer = DexCrimsonDark,
    onPrimaryContainer = DexOffWhite,
    secondary = DexSlateBlue,
    onSecondary = DexCharcoal,
    secondaryContainer = DexSurfaceElevated,
    onSecondaryContainer = DexOffWhite,
    tertiary = DexEmerald,
    onTertiary = DexCharcoal,
    background = DexCharcoal,
    onBackground = DexOffWhite,
    surface = DexSurface,
    onSurface = DexOffWhite,
    surfaceVariant = DexSurfaceElevated,
    onSurfaceVariant = DexMutedText,
    outline = DexBorder,
    outlineVariant = DexBorder,
    error = DexCrimson,
    onError = DexOffWhite
)

private val DexShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun HuntPeckHiveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DexDarkColorScheme,
        typography = Typography,
        shapes = DexShapes,
        content = content
    )
}
