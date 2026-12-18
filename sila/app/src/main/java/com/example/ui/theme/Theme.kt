package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LabLightColorScheme = lightColorScheme(
    primary = LabBluePrimary,
    onPrimary = Color.White,
    primaryContainer = LabBluePrimaryContainer,
    onPrimaryContainer = LabBlueOnPrimaryContainer,
    secondary = LabTealSecondary,
    onSecondary = Color.White,
    secondaryContainer = LabTealSecondaryContainer,
    onSecondaryContainer = LabTealOnSecondaryContainer,
    tertiary = LabCyanTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LabCyanTertiaryContainer,
    onTertiaryContainer = LabCyanOnTertiaryContainer,
    background = LabBackgroundLight,
    onBackground = LabOnSurfaceLight,
    surface = LabSurfaceLight,
    onSurface = LabOnSurfaceLight,
    surfaceVariant = LabSurfaceVariantLight,
    onSurfaceVariant = LabOnSurfaceVariantLight,
    outline = LabOutlineLight,
    outlineVariant = LabOutlineVariantLight,
    error = Color(0xFF991B1B),
    onError = Color.White,
    errorContainer = Color(0xFFF8D8D8),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val LabDarkColorScheme = darkColorScheme(
    primary = LabBluePrimaryDark,
    onPrimary = LabBlueOnPrimaryContainer,
    primaryContainer = LabBluePrimaryContainerDark,
    onPrimaryContainer = LabBlueOnPrimaryContainerDark,
    secondary = LabTealSecondaryDark,
    onSecondary = LabTealOnSecondaryContainer,
    secondaryContainer = LabTealSecondaryContainerDark,
    onSecondaryContainer = LabTealOnSecondaryContainerDark,
    tertiary = LabCyanTertiaryDark,
    onTertiary = LabCyanOnTertiaryContainer,
    tertiaryContainer = LabCyanTertiaryContainerDark,
    onTertiaryContainer = LabCyanOnTertiaryContainerDark,
    background = LabBackgroundDark,
    onBackground = LabOnSurfaceDark,
    surface = LabSurfaceDark,
    onSurface = LabOnSurfaceDark,
    surfaceVariant = LabSurfaceVariantDark,
    onSurfaceVariant = LabOnSurfaceVariantDark,
    outline = LabOutlineDark,
    outlineVariant = LabOutlineVariantDark,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF7F1D1D),
    errorContainer = Color(0xFF3F181C),
    onErrorContainer = Color(0xFFFEE2E2)
)

val LabShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LabTrplTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LabDarkColorScheme else LabLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LabTypography,
        shapes = LabShapes,
        content = content
    )
}
