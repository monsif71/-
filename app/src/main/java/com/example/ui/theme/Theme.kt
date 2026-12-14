package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val IdcDarkBlueColorScheme = darkColorScheme(
    primary = TempleGold400,
    onPrimary = NileNavy900,
    primaryContainer = NileNavy100,
    onPrimaryContainer = Color(0xFFF8FAFC),
    secondary = TempleGold500,
    onSecondary = NileNavy900,
    secondaryContainer = TempleGold100,
    onSecondaryContainer = TempleGold400,
    tertiary = ClinicalTeal600,
    onTertiary = NileNavy900,
    tertiaryContainer = ClinicalTeal100,
    onTertiaryContainer = ClinicalTeal600,
    background = DarkBackground,
    onBackground = Color(0xFFF8FAFC),
    surface = DarkSurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = SubtleBorder,
    error = CrimsonAlert,
    onError = NileNavy900,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFFFEE2E2)
)

val IdcShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IdcQenaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IdcDarkBlueColorScheme,
        typography = IdcTypography,
        shapes = IdcShapes,
        content = content
    )
}
