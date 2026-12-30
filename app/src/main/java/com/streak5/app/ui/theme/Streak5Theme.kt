package com.streak5.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Streak5Colors {
    val Background = Color(0xFF0A0A0A)
    val Surface = Color(0xFF141414)
    val Border = Color(0xFF262626)
    val Primary = Color(0xFFFFFFFF)
    val Secondary = Color(0xFFA3A3A3)
    val Muted = Color(0xFF525252)
    val DoneText = Color(0xFF737373)
    val OnWhite = Color(0xFF0A0A0A)

    fun shadeForFraction(fraction: Float): Color {
        val f = fraction.coerceIn(0f, 1f)
        return when {
            f <= 0f -> Surface
            f >= 1f -> Primary
            f < 0.25f -> Color(0xFF2B2B2B)
            f < 0.50f -> Color(0xFF474747)
            f < 0.75f -> Color(0xFF737373)
            else -> Color(0xFFA3A3A3)
        }
    }
}

private val MonochromeColorScheme = darkColorScheme(
    primary = Streak5Colors.Primary,
    onPrimary = Streak5Colors.OnWhite,
    primaryContainer = Streak5Colors.Surface,
    onPrimaryContainer = Streak5Colors.Primary,
    secondary = Streak5Colors.Secondary,
    onSecondary = Streak5Colors.OnWhite,
    secondaryContainer = Streak5Colors.Surface,
    onSecondaryContainer = Streak5Colors.Primary,
    tertiary = Streak5Colors.Secondary,
    onTertiary = Streak5Colors.OnWhite,
    background = Streak5Colors.Background,
    onBackground = Streak5Colors.Primary,
    surface = Streak5Colors.Surface,
    onSurface = Streak5Colors.Primary,
    surfaceVariant = Streak5Colors.Surface,
    onSurfaceVariant = Streak5Colors.Secondary,
    surfaceContainerLowest = Streak5Colors.Background,
    surfaceContainerLow = Streak5Colors.Surface,
    surfaceContainer = Streak5Colors.Surface,
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF202020),
    outline = Streak5Colors.Border,
    outlineVariant = Streak5Colors.Border,
    error = Streak5Colors.Primary,
    onError = Streak5Colors.OnWhite
)

private val MonochromeTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.1.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.8.sp
    )
)

@Composable
fun Streak5Theme(
    content: @Composable () -> Unit
) {
    // Strict monochrome: dynamicColor is permanently disabled.
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        typography = MonochromeTypography,
        content = content
    )
}
