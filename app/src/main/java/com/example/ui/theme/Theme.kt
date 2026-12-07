package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = Color.White,
    primaryContainer = NavyLightContainer,
    onPrimaryContainer = NavyDeep,
    secondary = SlateAccent,
    onSecondary = Color.White,
    secondaryContainer = SoftSurfaceVariant,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = IncomeEmerald,
    onTertiary = Color.White,
    tertiaryContainer = IncomeSoftBg,
    onTertiaryContainer = IncomeEmerald,
    error = ExpenseTerracotta,
    onError = Color.White,
    errorContainer = ExpenseSoftBg,
    onErrorContainer = ExpenseTerracotta,
    background = OffWhiteBackground,
    onBackground = TextPrimaryDark,
    surface = CardSurfaceWhite,
    onSurface = TextPrimaryDark,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = TextSecondaryGray,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkNavyAccent,
    onPrimary = NavyDeep,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkTextPrimary,
    secondary = SlateAccent,
    onSecondary = Color.White,
    tertiary = IncomeEmerald,
    onTertiary = Color.White,
    error = ExpenseTerracotta,
    onError = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkSurfaceVariant
)

val LaPlataShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun LaPlataTheme(
    darkTheme: Boolean = false, // Estética blanca limpia por defecto según guía de diseño
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = LaPlataShapes,
        content = content
    )
}
