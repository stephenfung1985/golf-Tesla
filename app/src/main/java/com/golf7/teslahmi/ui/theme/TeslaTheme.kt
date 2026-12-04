package com.golf7.teslahmi.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

data class TeslaPalette(
    val isDark: Boolean,
    val background: Color,
    val drivingPanelBg: Color,
    val dockBg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentBlue: Color,
    val alertRed: Color,
    val okGreen: Color,
    val roadSurface: Color,
    val laneLine: Color
)

val TeslaDayPalette = TeslaPalette(
    isDark = false,
    background = Color(0xFFFFFFFF),
    drivingPanelBg = Color(0xFFF5F6F7),
    dockBg = Color(0xFFF2F3F5),
    cardBg = Color(0xF5FFFFFF),
    cardBorder = Color(0xFFE2E4E8),
    textPrimary = Color(0xFF171A20),
    textSecondary = Color(0xFF5C5E62),
    accentBlue = Color(0xFF3E6AE1),
    alertRed = Color(0xFFE31937),
    okGreen = Color(0xFF2E9E5B),
    roadSurface = Color(0xFFECEEF1),
    laneLine = Color(0xFFB8BDC7)
)

val TeslaNightPalette = TeslaPalette(
    isDark = true,
    background = Color(0xFF000000),
    drivingPanelBg = Color(0xFF121316),
    dockBg = Color(0xFF0D0E10),
    cardBg = Color(0xF21A1B1F),
    cardBorder = Color(0xFF2C2E35),
    textPrimary = Color(0xFFF4F5F7),
    textSecondary = Color(0xFF9EA2AB),
    accentBlue = Color(0xFF3E6AE1),
    alertRed = Color(0xFFFF3B30),
    okGreen = Color(0xFF34C759),
    roadSurface = Color(0xFF181A1F),
    laneLine = Color(0xFF424754)
)

val LocalTeslaPalette = staticCompositionLocalOf { TeslaDayPalette }

private val TeslaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 66.sp,
        letterSpacing = (-2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp
    )
)

@Composable
fun TeslaHmiTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) TeslaNightPalette else TeslaDayPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accentBlue,
            background = palette.background,
            surface = palette.cardBg,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            background = palette.background,
            surface = palette.cardBg,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(LocalTeslaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TeslaTypography,
            content = content
        )
    }
}
