package com.mazokazorb.archivetube.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.mazokazorb.archivetube.model.AccentColorOption
import com.mazokazorb.archivetube.model.AppThemeMode

data class AppPalette(
    val background: Color,
    val sidebar: Color,
    val card: Color,
    val cardElevated: Color,
    val accentBlue: Color,
    val accentRed: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val isDark: Boolean
)

private fun buildPalette(themeMode: AppThemeMode, accent: AccentColorOption): AppPalette {
    val accentColor = Color(accent.hex)
    return when (themeMode) {
        AppThemeMode.DARK -> AppPalette(
            background = Color(0xFF0F1216),
            sidebar = Color(0xFF171B22),
            card = Color(0xFF202630),
            cardElevated = Color(0xFF2A3240),
            accentBlue = accentColor,
            accentRed = Color(0xFFFF3B30),
            textPrimary = Color(0xFFF1F3F5),
            textSecondary = Color(0xFF9AA4B2),
            divider = Color(0xFF2D3542),
            isDark = true
        )
        AppThemeMode.OLED -> AppPalette(
            background = Color(0xFF000000),
            sidebar = Color(0xFF08080A),
            card = Color(0xFF111317),
            cardElevated = Color(0xFF1B1F26),
            accentBlue = accentColor,
            accentRed = Color(0xFFFF3B30),
            textPrimary = Color(0xFFFFFFFF),
            textSecondary = Color(0xFF9BA3AF),
            divider = Color(0xFF1E232B),
            isDark = true
        )
        AppThemeMode.LIGHT -> AppPalette(
            background = Color(0xFFF4F6F9),
            sidebar = Color(0xFFFFFFFF),
            card = Color(0xFFFFFFFF),
            cardElevated = Color(0xFFE6ECF4),
            accentBlue = accentColor,
            accentRed = Color(0xFFD92D20),
            textPrimary = Color(0xFF111827),
            textSecondary = Color(0xFF4B5563),
            divider = Color(0xFFD1D9E6),
            isDark = false
        )
    }
}

val LocalAppPalette = staticCompositionLocalOf {
    buildPalette(AppThemeMode.DARK, AccentColorOption.BLUE)
}

object AppColors {
    val Background: Color @Composable get() = LocalAppPalette.current.background
    val Sidebar: Color @Composable get() = LocalAppPalette.current.sidebar
    val Card: Color @Composable get() = LocalAppPalette.current.card
    val CardElevated: Color @Composable get() = LocalAppPalette.current.cardElevated
    val AccentBlue: Color @Composable get() = LocalAppPalette.current.accentBlue
    val AccentRed: Color @Composable get() = LocalAppPalette.current.accentRed
    val TextPrimary: Color @Composable get() = LocalAppPalette.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalAppPalette.current.textSecondary
    val Divider: Color @Composable get() = LocalAppPalette.current.divider
}

@Composable
fun ArchiveTubeTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentColor: AccentColorOption = AccentColorOption.BLUE,
    content: @Composable () -> Unit
) {
    val palette = buildPalette(themeMode, accentColor)

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accentBlue,
            onPrimary = Color(0xFF081421),
            secondary = palette.accentRed,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.sidebar,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.textSecondary
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            onPrimary = Color.White,
            secondary = palette.accentRed,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.sidebar,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.card,
            onSurfaceVariant = palette.textSecondary
        )
    }

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
