package com.pulsecine.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class AppThemeId(val displayName: String, val swatchHex: Long, val isLight: Boolean = false) {
    OBSIDIAN_RED("Obsidian", 0xFFFF453A),
    AMOLED_BLACK("AMOLED", 0xFF000000),
    VIOLET("Violet", 0xFFA855F7),
    OCEAN_CYAN("Cyan", 0xFF06B6D4),
    MINIMAL_LIGHT("Light", 0xFFE11D48, isLight = true)
}

data class RumblexPalette(
    val id: AppThemeId,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val outline: Color,
    val primary: Color,
    val secondary: Color,
    val success: Color,
    val info: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val isLight: Boolean = false
)

fun paletteFor(id: AppThemeId): RumblexPalette = when (id) {
    AppThemeId.OBSIDIAN_RED -> RumblexPalette(
        id = id,
        background = Color(0xFF09090B),
        surface = Color(0xFF121216),
        surfaceElevated = Color(0xFF1B1B22),
        outline = Color(0xFF272730),
        primary = Color(0xFFFF453A),
        secondary = Color(0xFFFF9F0A),
        success = Color(0xFF30D158),
        info = Color(0xFF64D2FF),
        textPrimary = Color(0xFFF4F4F5),
        textSecondary = Color(0xFFA1A1AA)
    )
    AppThemeId.AMOLED_BLACK -> RumblexPalette(
        id = id,
        background = Color(0xFF000000),
        surface = Color(0xFF0C0C0E),
        surfaceElevated = Color(0xFF16161A),
        outline = Color(0xFF242429),
        primary = Color(0xFFFF453A),
        secondary = Color(0xFFFF9F0A),
        success = Color(0xFF30D158),
        info = Color(0xFF64D2FF),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFF9CA3AF)
    )
    AppThemeId.VIOLET -> RumblexPalette(
        id = id,
        background = Color(0xFF0A0910),
        surface = Color(0xFF13111C),
        surfaceElevated = Color(0xFF1D1A29),
        outline = Color(0xFF2E2A40),
        primary = Color(0xFFA855F7),
        secondary = Color(0xFFEC4899),
        success = Color(0xFF34D399),
        info = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF5F3FF),
        textSecondary = Color(0xFFA7A1BE)
    )
    AppThemeId.OCEAN_CYAN -> RumblexPalette(
        id = id,
        background = Color(0xFF070C10),
        surface = Color(0xFF0F161D),
        surfaceElevated = Color(0xFF17222D),
        outline = Color(0xFF243444),
        primary = Color(0xFF06B6D4),
        secondary = Color(0xFF38BDF8),
        success = Color(0xFF34D399),
        info = Color(0xFF818CF8),
        textPrimary = Color(0xFFECFEFF),
        textSecondary = Color(0xFF94A3B8)
    )
    AppThemeId.MINIMAL_LIGHT -> RumblexPalette(
        id = id,
        background = Color(0xFFF5F6F8),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFECEEF2),
        outline = Color(0xFFDADDE3),
        primary = Color(0xFFE11D48),
        secondary = Color(0xFFD97706),
        success = Color(0xFF16A34A),
        info = Color(0xFF0284C7),
        textPrimary = Color(0xFF111827),
        textSecondary = Color(0xFF6B7280),
        isLight = true
    )
}

private val LocalRumblexPalette = staticCompositionLocalOf { paletteFor(AppThemeId.OBSIDIAN_RED) }

object RumblexThemeTokens {
    val palette: RumblexPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalRumblexPalette.current
}

private val RumblexTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
)

@Composable
fun RumblexTheme(
    themeId: AppThemeId = AppThemeId.OBSIDIAN_RED,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeId)
    val colorScheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.secondary,
            onSecondary = Color.White,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.outline
        )
    } else {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            secondary = palette.secondary,
            onSecondary = Color(0xFF15120E),
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.outline
        )
    }

    CompositionLocalProvider(LocalRumblexPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RumblexTypography,
            content = content
        )
    }
}
