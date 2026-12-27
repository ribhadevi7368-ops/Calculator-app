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

private val CalcLightColorScheme = lightColorScheme(
    primary = LightVermilion,
    onPrimary = Color.White,
    primaryContainer = LightVermilionContainer,
    onPrimaryContainer = LightOnVermilionContainer,
    secondary = LightSage,
    onSecondary = Color.White,
    secondaryContainer = LightSageContainer,
    onSecondaryContainer = LightOnSageContainer,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = LightSurfaceLowest,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightOutline,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val CalcDarkColorScheme = darkColorScheme(
    primary = DarkVermilion,
    onPrimary = Color.White,
    primaryContainer = DarkVermilionContainer,
    onPrimaryContainer = DarkOnVermilionContainer,
    secondary = DarkSage,
    onSecondary = Color(0xFF0D2B23),
    secondaryContainer = DarkSageContainer,
    onSecondaryContainer = DarkOnSageContainer,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkSurfaceLowest,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkOutline,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = Color(0xFF2B0A0A),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

val CalcShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

enum class ThemePreference {
    SYSTEM, LIGHT, DARK
}

@Composable
fun CalcTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) CalcDarkColorScheme else CalcLightColorScheme,
        typography = CalcTypography,
        shapes = CalcShapes,
        content = content
    )
}
