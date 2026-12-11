package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = MedBlueLight,
    onPrimary = Color(0xFF00273B),
    primaryContainer = MedBlueDark,
    onPrimaryContainer = MedBlueContainer,
    secondary = MedMintSecondary,
    onSecondary = Color.White,
    secondaryContainer = OnMedMintContainer,
    onSecondaryContainer = MedMintContainer,
    tertiary = MedTealTertiary,
    background = MedBackgroundDark,
    onBackground = MedOnSurfaceDark,
    surface = MedSurfaceDark,
    onSurface = MedOnSurfaceDark,
    surfaceVariant = MedSurfaceVariantDark,
    onSurfaceVariant = MedOnSurfaceVariantDark,
    outline = MedOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = MedBluePrimary,
    onPrimary = Color.White,
    primaryContainer = MedBlueContainer,
    onPrimaryContainer = OnMedBlueContainer,
    secondary = MedMintSecondary,
    onSecondary = Color.White,
    secondaryContainer = MedMintContainer,
    onSecondaryContainer = OnMedMintContainer,
    tertiary = MedTealTertiary,
    onTertiary = Color.White,
    tertiaryContainer = MedTealContainer,
    onTertiaryContainer = OnMedTealContainer,
    background = MedBackgroundLight,
    onBackground = MedOnSurfaceLight,
    surface = MedSurfaceLight,
    onSurface = MedOnSurfaceLight,
    surfaceVariant = MedSurfaceVariantLight,
    onSurfaceVariant = MedOnSurfaceVariantLight,
    outline = MedOutlineLight
)

@Composable
fun MediFindTheme(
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
