package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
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

@Immutable
data class AlertColors(
    val safeContent: Color,
    val safeContainer: Color,
    val warning2WeeksContent: Color,
    val warning2WeeksContainer: Color,
    val finalWarning1WeekContent: Color,
    val finalWarning1WeekContainer: Color,
    val expiredContent: Color,
    val expiredContainer: Color
)

val LocalAlertColors = staticCompositionLocalOf {
    AlertColors(
        safeContent = SafeGreen,
        safeContainer = SafeGreenBgLight,
        warning2WeeksContent = Warning2WeeksAmber,
        warning2WeeksContainer = Warning2WeeksBgLight,
        finalWarning1WeekContent = FinalWarning1WeekRed,
        finalWarning1WeekContainer = FinalWarning1WeekBgLight,
        expiredContent = ExpiredCrimson,
        expiredContainer = ExpiredBgLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = TealSecondary,
    onSecondary = TealOnSecondary,
    secondaryContainer = TealSecondaryContainer,
    onSecondaryContainer = TealOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = AmberOnTertiary,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = MarketBackgroundLight,
    onBackground = MarketOnSurfaceLight,
    surface = MarketSurfaceLight,
    onSurface = MarketOnSurfaceLight,
    surfaceVariant = MarketSurfaceVariantLight,
    onSurfaceVariant = MarketOnSurfaceVariantLight,
    outline = MarketOutlineLight,
    error = FinalWarning1WeekRed,
    onError = Color.White,
    errorContainer = FinalWarning1WeekBgLight,
    onErrorContainer = ExpiredCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = EmeraldOnPrimaryContainerDark,
    secondary = TealSecondaryDark,
    onSecondary = TealOnSecondaryDark,
    secondaryContainer = TealSecondaryContainerDark,
    onSecondaryContainer = TealOnSecondaryContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = AmberOnTertiaryDark,
    tertiaryContainer = AmberTertiaryContainerDark,
    onTertiaryContainer = AmberOnTertiaryContainerDark,
    background = MarketBackgroundDark,
    onBackground = MarketOnSurfaceDark,
    surface = MarketSurfaceDark,
    onSurface = MarketOnSurfaceDark,
    surfaceVariant = MarketSurfaceVariantDark,
    onSurfaceVariant = MarketOnSurfaceVariantDark,
    outline = MarketOutlineDark,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A),
    errorContainer = FinalWarning1WeekBgDark,
    onErrorContainer = Color(0xFFFEE2E2)
)

private val MarketShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MarketInventoryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val alertColors = if (darkTheme) {
        AlertColors(
            safeContent = Color(0xFF34D399),
            safeContainer = SafeGreenBgDark,
            warning2WeeksContent = Color(0xFFFCD34D),
            warning2WeeksContainer = Warning2WeeksBgDark,
            finalWarning1WeekContent = Color(0xFFFCA5A5),
            finalWarning1WeekContainer = FinalWarning1WeekBgDark,
            expiredContent = Color(0xFFFECACA),
            expiredContainer = ExpiredBgDark
        )
    } else {
        AlertColors(
            safeContent = SafeGreen,
            safeContainer = SafeGreenBgLight,
            warning2WeeksContent = Warning2WeeksAmber,
            warning2WeeksContainer = Warning2WeeksBgLight,
            finalWarning1WeekContent = FinalWarning1WeekRed,
            finalWarning1WeekContainer = FinalWarning1WeekBgLight,
            expiredContent = ExpiredCrimson,
            expiredContainer = ExpiredBgLight
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MarketShapes
    ) {
        CompositionLocalProvider(
            LocalAlertColors provides alertColors,
            LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}
