package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode

@Immutable
data class LifeSpaceExtendedColors(
    val border: Color,
    val secondarySurface: Color,
    val secondaryText: Color,
    val success: Color,
    val warning: Color,
    val urgent: Color,
    val purple: Color,
    val cyan: Color
)

val LocalLifeSpaceColors = staticCompositionLocalOf {
    LifeSpaceExtendedColors(
        border = LightBorder,
        secondarySurface = LightSecondarySurface,
        secondaryText = LightSecondaryText,
        success = SuccessGreen,
        warning = WarningAmber,
        urgent = UrgentRed,
        purple = PurpleAccent,
        cyan = CyanAccent
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightSecondaryBlue,
    onSecondary = Color.White,
    secondaryContainer = LightSecondarySurface,
    onSecondaryContainer = LightMainText,
    background = LightBackground,
    onBackground = LightMainText,
    surface = LightSurface,
    onSurface = LightMainText,
    surfaceVariant = LightSecondarySurface,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    error = UrgentRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = DarkSecondaryBlue,
    onSecondary = Color.White,
    secondaryContainer = DarkSecondarySurface,
    onSecondaryContainer = DarkMainText,
    background = DarkBackground,
    onBackground = DarkMainText,
    surface = DarkSurface,
    onSurface = DarkMainText,
    surfaceVariant = DarkSecondarySurface,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    error = UrgentRed,
    onError = Color.White
)

val LifeSpaceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LifeSpaceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme
    val extendedColors = if (isDark) {
        LifeSpaceExtendedColors(
            border = DarkBorder,
            secondarySurface = DarkSecondarySurface,
            secondaryText = DarkSecondaryText,
            success = SuccessGreen,
            warning = WarningAmber,
            urgent = UrgentRed,
            purple = PurpleAccent,
            cyan = CyanAccent
        )
    } else {
        LifeSpaceExtendedColors(
            border = LightBorder,
            secondarySurface = LightSecondarySurface,
            secondaryText = LightSecondaryText,
            success = SuccessGreen,
            warning = WarningAmber,
            urgent = UrgentRed,
            purple = PurpleAccent,
            cyan = CyanAccent
        )
    }

    CompositionLocalProvider(LocalLifeSpaceColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LifeSpaceTypography,
            shapes = LifeSpaceShapes,
            content = content
        )
    }
}
