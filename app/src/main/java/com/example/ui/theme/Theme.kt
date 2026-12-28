package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DigitalGhostDarkScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = OnAccentDark,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ElectricCyan,
    secondary = ElectricViolet,
    onSecondary = OnAccentDark,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = ElectricViolet,
    tertiary = CyberIndigo,
    onTertiary = TextPrimary,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = MidnightNavy,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = MidnightNavy,
    surfaceContainer = SlateAbyss,
    surfaceContainerHigh = GlassSurface,
    surfaceContainerHighest = GlassSurfaceElevated,
    outline = GlassBorderSubtle,
    outlineVariant = GlassBorderGlow,
    error = RiskCritical,
    onError = OnAccentDark,
    errorContainer = RiskCriticalContainer,
    onErrorContainer = RiskCritical
)

val AppShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun DigitalGhostTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DigitalGhostDarkScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
