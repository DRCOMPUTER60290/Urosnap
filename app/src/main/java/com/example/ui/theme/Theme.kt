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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

@Immutable
data class UrosnapExtendedColors(
    val warning: Color,
    val warningContainer: Color,
    val success: Color,
    val successContainer: Color,
    val night: Color,
    val nightContainer: Color,
    val cardBorder: Color,
    val textSecondary: Color
)

val LocalUrosnapColors = staticCompositionLocalOf {
    UrosnapExtendedColors(
        warning = UroWarningLight,
        warningContainer = UroWarningContainerLight,
        success = UroSuccessLight,
        successContainer = UroSuccessContainerLight,
        night = UroNightLight,
        nightContainer = UroNightContainerLight,
        cardBorder = UroOutlineVariantLight,
        textSecondary = UroTextSecondaryLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = UroBlue,
    onPrimary = Color.White,
    primaryContainer = UroBlueLight,
    onPrimaryContainer = UroBlueDark,
    secondary = UroTeal,
    onSecondary = Color.White,
    secondaryContainer = UroTealLight,
    onSecondaryContainer = UroTealDark,
    tertiary = UroNightLight,
    onTertiary = Color.White,
    tertiaryContainer = UroNightContainerLight,
    onTertiaryContainer = UroNightLight,
    background = UroBgLight,
    onBackground = UroTextPrimaryLight,
    surface = UroSurfaceLight,
    onSurface = UroTextPrimaryLight,
    surfaceVariant = UroSurfaceVariantLight,
    onSurfaceVariant = UroTextSecondaryLight,
    outline = UroOutlineLight,
    outlineVariant = UroOutlineVariantLight,
    error = UroErrorLight,
    onError = Color.White,
    errorContainer = UroErrorContainerLight,
    onErrorContainer = UroErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = UroBlueOnDark,
    onPrimary = Color(0xFF0A2463),
    primaryContainer = UroBlueContainerDark,
    onPrimaryContainer = UroBlueLight,
    secondary = UroTealOnDark,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = UroTealContainerDark,
    onSecondaryContainer = UroTealLight,
    tertiary = UroNightDark,
    onTertiary = Color(0xFF1E1B4B),
    tertiaryContainer = UroNightContainerDark,
    onTertiaryContainer = UroNightContainerLight,
    background = UroBgDark,
    onBackground = UroTextPrimaryDark,
    surface = UroSurfaceDark,
    onSurface = UroTextPrimaryDark,
    surfaceVariant = UroSurfaceVariantDark,
    onSurfaceVariant = UroTextSecondaryDark,
    outline = UroOutlineDark,
    outlineVariant = UroOutlineVariantDark,
    error = UroErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = UroErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val UrosnapShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object UrosnapTheme {
    val extended: UrosnapExtendedColors
        @Composable get() = LocalUrosnapColors.current
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class TextScaleOption(val multiplier: Float, val labelResKey: String) {
    NORMAL(1.0f, "normal"),
    LARGE(1.15f, "large"),
    EXTRA_LARGE(1.3f, "extra_large")
}

@Composable
fun UrosnapTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    textScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) {
        UrosnapExtendedColors(
            warning = UroWarningDark,
            warningContainer = UroWarningContainerDark,
            success = UroSuccessDark,
            successContainer = UroSuccessContainerDark,
            night = UroNightDark,
            nightContainer = UroNightContainerDark,
            cardBorder = UroOutlineVariantDark,
            textSecondary = UroTextSecondaryDark
        )
    } else {
        UrosnapExtendedColors(
            warning = UroWarningLight,
            warningContainer = UroWarningContainerLight,
            success = UroSuccessLight,
            successContainer = UroSuccessContainerLight,
            night = UroNightLight,
            nightContainer = UroNightContainerLight,
            cardBorder = UroOutlineVariantLight,
            textSecondary = UroTextSecondaryLight
        )
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * textScale).coerceIn(0.85f, 1.85f)
    )

    CompositionLocalProvider(
        LocalUrosnapColors provides extended,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UrosnapTypography,
            shapes = UrosnapShapes,
            content = content
        )
    }
}
