package com.pulsecine.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PulseColors {
    val Background = Color(0xFF0E1014)
    val Surface = Color(0xFF171A20)
    val SurfaceElevated = Color(0xFF20242D)
    val Outline = Color(0xFF2D323E)
    val Primary = Color(0xFFFF3B30)       // F1 Coral Red
    val Secondary = Color(0xFFFF9500)     // Telemetry Amber
    val Success = Color(0xFF30D158)       // Active Green
    val Info = Color(0xFF64D2FF)          // Voice Gated Cyan
    val TextPrimary = Color(0xFFF5F7FA)
    val TextSecondary = Color(0xFF9BA3B4)
}

private val PulseDarkColorScheme = darkColorScheme(
    primary = PulseColors.Primary,
    onPrimary = Color.White,
    secondary = PulseColors.Secondary,
    onSecondary = Color(0xFF15120E),
    background = PulseColors.Background,
    onBackground = PulseColors.TextPrimary,
    surface = PulseColors.Surface,
    onSurface = PulseColors.TextPrimary,
    surfaceVariant = PulseColors.SurfaceElevated,
    onSurfaceVariant = PulseColors.TextSecondary,
    outline = PulseColors.Outline
)

private val PulseTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 30.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = PulseColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold,
        color = PulseColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = PulseColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        color = PulseColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.3.sp,
        color = PulseColors.TextPrimary
    )
)

@Composable
fun PulseCineTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PulseDarkColorScheme,
        typography = PulseTypography,
        content = content
    )
}
