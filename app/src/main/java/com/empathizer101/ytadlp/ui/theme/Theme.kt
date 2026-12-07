package com.empathizer101.ytadlp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ArcticPalette {
    val BgApp = Color(0xFFEBF0F6)
    val BgCard = Color(0xFFF5F8FC)
    val BgHeader = Color(0xFF132238)
    val Accent = Color(0xFF98CCD3)
    val Primary = Color(0xFF364E68)
    val FgDark = Color(0xFF132238)
    val FgMuted = Color(0xFF364E68)
    val FgLight = Color(0xFFEBF0F6)
    val ConsoleBg = Color(0xFF132238)
    val ConsoleFg = Color(0xFFEBF0F6)
    val Danger = Color(0xFFB83B3B)

    // URL Session Status Colors
    val StatusNewBg = Color(0xFFF0F7FF)
    val StatusNewFg = Color(0xFF1D5FA7)
    val StatusActiveBg = Color(0xFFFFFBEB)
    val StatusActiveFg = Color(0xFFB45309)
    val StatusDoneBg = Color(0xFFE6F4EA)
    val StatusDoneFg = Color(0xFF1B5E20)
    val StatusFailedBg = Color(0xFFFDE8E8)
    val StatusFailedFg = Color(0xFF9B1C1C)
}

private val LightArcticScheme = lightColorScheme(
    primary = ArcticPalette.Primary,
    onPrimary = ArcticPalette.FgLight,
    primaryContainer = ArcticPalette.Accent,
    onPrimaryContainer = ArcticPalette.FgDark,
    secondary = ArcticPalette.Accent,
    onSecondary = ArcticPalette.FgDark,
    secondaryContainer = Color(0xFFDCE5F0),
    onSecondaryContainer = ArcticPalette.FgDark,
    background = ArcticPalette.BgApp,
    onBackground = ArcticPalette.FgDark,
    surface = ArcticPalette.BgCard,
    onSurface = ArcticPalette.FgDark,
    surfaceVariant = Color(0xFFDCE5F0),
    onSurfaceVariant = ArcticPalette.FgMuted,
    outline = ArcticPalette.Primary,
    error = ArcticPalette.Danger,
    onError = Color.White,
)

private val DarkNavyScheme = darkColorScheme(
    primary = ArcticPalette.Accent,
    onPrimary = ArcticPalette.BgHeader,
    primaryContainer = ArcticPalette.Primary,
    onPrimaryContainer = ArcticPalette.FgLight,
    secondary = ArcticPalette.Accent,
    onSecondary = ArcticPalette.BgHeader,
    background = Color(0xFF0E1726),
    onBackground = ArcticPalette.FgLight,
    surface = Color(0xFF16243A),
    onSurface = ArcticPalette.FgLight,
    surfaceVariant = Color(0xFF21334F),
    onSurfaceVariant = ArcticPalette.Accent,
    outline = ArcticPalette.Accent,
    error = Color(0xFFE57373),
    onError = Color(0xFF2B0000),
)

@Composable
fun YtAdlpTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkNavyScheme else LightArcticScheme,
        content = content,
    )
}
