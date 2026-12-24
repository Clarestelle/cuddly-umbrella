package dev.pyktstudio.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

data class IdeColors(
    val canvas: Color,
    val surface: Color,
    val surfaceHover: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentMuted: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val activeLine: Color,
    val keyword: Color,
    val stringLit: Color,
    val numberLit: Color,
    val comment: Color,
    val functionName: Color,
    val builtin: Color,
    val isDark: Boolean
)

val DarkIdeColors = IdeColors(
    canvas = Color(0xFF14161A),
    surface = Color(0xFF1B1E24),
    surfaceHover = Color(0xFF232730),
    border = Color(0xFF2A2F3A),
    textPrimary = Color(0xFFE5E7EB),
    textSecondary = Color(0xFF94A3B8),
    accent = Color(0xFF3B82F6),
    accentMuted = Color(0x1F3B82F6),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFF87171),
    activeLine = Color(0xFF1E222B),
    keyword = Color(0xFFC084FC),
    stringLit = Color(0xFF86EFAC),
    numberLit = Color(0xFFFDBA74),
    comment = Color(0xFF64748B),
    functionName = Color(0xFF60A5FA),
    builtin = Color(0xFF38BDF8),
    isDark = true
)

val LightIdeColors = IdeColors(
    canvas = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F5F7),
    surfaceHover = Color(0xFFE9ECF1),
    border = Color(0xFFE2E5EB),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    accent = Color(0xFF2563EB),
    accentMuted = Color(0x1A2563EB),
    success = Color(0xFF15803D),
    warning = Color(0xFFB45309),
    error = Color(0xFFDC2626),
    activeLine = Color(0xFFF1F5F9),
    keyword = Color(0xFF7C3AED),
    stringLit = Color(0xFF15803D),
    numberLit = Color(0xFFC2410C),
    comment = Color(0xFF64748B),
    functionName = Color(0xFF1D4ED8),
    builtin = Color(0xFF0369A1),
    isDark = false
)

val LocalIdeColors = staticCompositionLocalOf { DarkIdeColors }

val MonoFontFamily: FontFamily = FontFamily.Monospace

@Composable
fun PyKtIdeTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val ideColors = if (darkTheme) DarkIdeColors else LightIdeColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = ideColors.accent,
            background = ideColors.canvas,
            surface = ideColors.surface,
            onBackground = ideColors.textPrimary,
            onSurface = ideColors.textPrimary,
            error = ideColors.error
        )
    } else {
        lightColorScheme(
            primary = ideColors.accent,
            background = ideColors.canvas,
            surface = ideColors.surface,
            onBackground = ideColors.textPrimary,
            onSurface = ideColors.textPrimary,
            error = ideColors.error
        )
    }

    CompositionLocalProvider(LocalIdeColors provides ideColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content
        )
    }
}
