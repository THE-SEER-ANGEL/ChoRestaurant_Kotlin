package com.chillrestaurant.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColorScheme = lightColorScheme(
    primary = ChillEmberPrimary,
    onPrimary = ChillOnEmberPrimary,
    primaryContainer = ChillEmberPrimaryContainer,
    onPrimaryContainer = ChillOnEmberPrimaryContainer,
    secondary = ChillSaffronSecondary,
    onSecondary = ChillOnSaffronSecondary,
    secondaryContainer = ChillSaffronSecondaryContainer,
    onSecondaryContainer = ChillOnSaffronSecondaryContainer,
    tertiary = ChillSageTertiary,
    onTertiary = ChillOnSageTertiary,
    tertiaryContainer = ChillSageTertiaryContainer,
    onTertiaryContainer = ChillOnSageTertiaryContainer,
    background = ChillCreamBackground,
    onBackground = ChillOnCreamBackground,
    surface = ChillPureSurface,
    onSurface = ChillOnSurface,
    surfaceVariant = ChillWarmSurfaceVariant,
    onSurfaceVariant = ChillOnSurfaceVariant,
    outline = ChillOutline,
    error = ChillError,
    errorContainer = ChillErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = ChillEmberPrimaryDark,
    onPrimary = ChillOnEmberPrimaryDark,
    primaryContainer = ChillEmberPrimaryContainerDark,
    onPrimaryContainer = ChillOnEmberPrimaryContainerDark,
    secondary = ChillSaffronSecondaryDark,
    onSecondary = ChillOnSaffronSecondaryDark,
    secondaryContainer = ChillSaffronSecondaryContainerDark,
    onSecondaryContainer = ChillOnSaffronSecondaryContainerDark,
    tertiary = ChillSageTertiaryDark,
    onTertiary = ChillOnSageTertiaryDark,
    tertiaryContainer = ChillSageTertiaryContainerDark,
    onTertiaryContainer = ChillOnSageTertiaryContainerDark,
    background = ChillEspressoBackground,
    onBackground = ChillOnEspressoBackground,
    surface = ChillEspressoSurface,
    onSurface = ChillOnEspressoSurface,
    surfaceVariant = ChillEspressoSurfaceVariant,
    onSurfaceVariant = ChillOnEspressoSurfaceVariant,
    outline = ChillOutlineDark,
    error = ChillError
)

/**
 * Root theme wrapper for the Chill Restaurant Android application.
 * Always uses the Chill Restaurant brand palette so the visual identity remains consistent.
 */
@Composable
fun ChillRestaurantTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChillTypography,
        shapes = ChillShapes,
        content = content
    )
}
