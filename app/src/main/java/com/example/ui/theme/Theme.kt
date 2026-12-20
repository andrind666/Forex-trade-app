package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class TerminalSemanticColors(
    val bullish: Color,
    val bullishContainer: Color,
    val bearish: Color,
    val bearishContainer: Color,
    val neutral: Color,
    val neutralContainer: Color,
    val gold: Color,
    val goldContainer: Color,
    val accentCyan: Color,
    val warning: Color,
    val warningContainer: Color,
    val border: Color,
    val borderSubtle: Color,
    val cardSurface: Color,
    val cardElevated: Color
)

private val DarkSemanticColors = TerminalSemanticColors(
    bullish = BullishGreen,
    bullishContainer = BullishGreenContainer,
    bearish = BearishRed,
    bearishContainer = BearishRedContainer,
    neutral = NeutralSlate,
    neutralContainer = NeutralSlateContainer,
    gold = GoldAccent,
    goldContainer = GoldContainer,
    accentCyan = AccentCyan,
    warning = WarningAmber,
    warningContainer = WarningAmberContainer,
    border = TerminalBorder,
    borderSubtle = TerminalBorderSubtle,
    cardSurface = TerminalCard,
    cardElevated = TerminalCardElevated
)

private val LightSemanticColors = TerminalSemanticColors(
    bullish = BullishGreenLight,
    bullishContainer = BullishGreenContainerLight,
    bearish = BearishRedLight,
    bearishContainer = BearishRedContainerLight,
    neutral = TextSecondaryLight,
    neutralContainer = LightCardElevated,
    gold = GoldAccentLight,
    goldContainer = GoldContainerLight,
    accentCyan = AccentBlueLight,
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    border = LightBorder,
    borderSubtle = Color(0xFFE5EAF3),
    cardSurface = LightSurface,
    cardElevated = LightCardElevated
)

val LocalTerminalColors = staticCompositionLocalOf { DarkSemanticColors }

object TerminalTheme {
    val colors: TerminalSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTerminalColors.current
}

private val TerminalDarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    primaryContainer = AccentBlueContainer,
    onPrimaryContainer = Color(0xFFBFDBFE),
    secondary = GoldAccent,
    onSecondary = TerminalObsidian,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = GoldAccent,
    tertiary = BullishGreen,
    onTertiary = TerminalObsidian,
    background = TerminalObsidian,
    onBackground = TextPrimaryDark,
    surface = TerminalNavy,
    onSurface = TextPrimaryDark,
    surfaceVariant = TerminalCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = TerminalObsidian,
    surfaceContainerLow = TerminalNavy,
    surfaceContainer = TerminalCard,
    surfaceContainerHigh = TerminalCardElevated,
    surfaceContainerHighest = Color(0xFF1F2E4D),
    outline = TerminalBorder,
    outlineVariant = TerminalBorderSubtle,
    error = BearishRed,
    onError = Color.White,
    errorContainer = BearishRedContainer,
    onErrorContainer = BearishRed
)

private val TerminalLightColorScheme = lightColorScheme(
    primary = AccentBlueLight,
    onPrimary = Color.White,
    primaryContainer = AccentBlueContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = GoldAccentLight,
    onSecondary = Color.White,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = GoldAccentLight,
    tertiary = BullishGreenLight,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    outlineVariant = Color(0xFFE5EAF3),
    error = BearishRedLight,
    onError = Color.White,
    errorContainer = BearishRedContainerLight,
    onErrorContainer = BearishRedLight
)

private val TerminalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AiForexTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TerminalDarkColorScheme else TerminalLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalTerminalColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TerminalTypography,
            shapes = TerminalShapes,
            content = content
        )
    }
}
