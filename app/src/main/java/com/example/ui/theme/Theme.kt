package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class YdtExtendedColors(
    val yamahaHeaderBg: Color,
    val okGreen: Color,
    val okContainer: Color,
    val warnAmber: Color,
    val warnContainer: Color,
    val faultRed: Color,
    val faultContainer: Color,
    val scopeBg: Color,
    val scopeGrid: Color,
    val scopeBorder: Color,
    val txCyan: Color,
    val rxGreen: Color,
    val tableRowAlt: Color
)

val LocalYdtColors = staticCompositionLocalOf {
    YdtExtendedColors(
        yamahaHeaderBg = YamahaBlue,
        okGreen = WorkshopGreen,
        okContainer = WorkshopGreenContainer,
        warnAmber = WorkshopAmber,
        warnContainer = WorkshopAmberContainer,
        faultRed = WorkshopRed,
        faultContainer = WorkshopRedContainer,
        scopeBg = ScopeCanvasBg,
        scopeGrid = ScopeGridLine,
        scopeBorder = ScopeBorder,
        txCyan = RacingCyanDark,
        rxGreen = WorkshopGreenBright,
        tableRowAlt = Color(0xFFF8FAFC)
    )
}

private val LightColorScheme = lightColorScheme(
    primary = YamahaBlue,
    onPrimary = Color.White,
    primaryContainer = YamahaBlueContainer,
    onPrimaryContainer = YamahaOnBlueContainer,
    secondary = RacingCyan,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = WorkshopAmber,
    onTertiary = Color.White,
    error = WorkshopRed,
    onError = Color.White,
    errorContainer = WorkshopRedContainer,
    onErrorContainer = Color(0xFF7F1D1D),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = YamahaBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF172554),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = RacingCyanDark,
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = WorkshopAmberBright,
    onTertiary = Color(0xFF451A03),
    error = WorkshopRedBright,
    onError = Color.White,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline
)

@Composable
fun YdtScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extended = if (darkTheme) {
        YdtExtendedColors(
            yamahaHeaderBg = Color(0xFF0A2A66),
            okGreen = WorkshopGreenBright,
            okContainer = Color(0xFF14532D),
            warnAmber = WorkshopAmberBright,
            warnContainer = Color(0xFF78350F),
            faultRed = WorkshopRedBright,
            faultContainer = Color(0xFF7F1D1D),
            scopeBg = ScopeCanvasBg,
            scopeGrid = ScopeGridLine,
            scopeBorder = ScopeBorder,
            txCyan = RacingCyanDark,
            rxGreen = WorkshopGreenBright,
            tableRowAlt = Color(0xFF162032)
        )
    } else {
        YdtExtendedColors(
            yamahaHeaderBg = YamahaBlue,
            okGreen = WorkshopGreen,
            okContainer = WorkshopGreenContainer,
            warnAmber = WorkshopAmber,
            warnContainer = WorkshopAmberContainer,
            faultRed = WorkshopRed,
            faultContainer = WorkshopRedContainer,
            scopeBg = ScopeCanvasBg,
            scopeGrid = ScopeGridLine,
            scopeBorder = ScopeBorder,
            txCyan = RacingCyanDark,
            rxGreen = WorkshopGreenBright,
            tableRowAlt = Color(0xFFF8FAFC)
        )
    }

    CompositionLocalProvider(LocalYdtColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
