package com.gyan.max.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// --- Black minimal palette (default theme) ---
val MaxBlack = Color(0xFF000000)
val MaxSurface = Color(0xFF202020)
val MaxSurface2 = Color(0xFF292929)
val MaxLine = Color(0xFF414141)
val MaxText = Color(0xFFF7F7F7)
val MaxMuted = Color(0xFFA4A4A4)
val MaxBlue = Color(0xFF3767F5)
val MaxBlueSoft = Color(0xFF9BB6FF)
val MaxDanger = Color(0xFFEF5555)

/** One full palette per theme mode, so every screen reads colours from here. */
data class MaxPalette(
    val background: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accentSoft: Color,
    val danger: Color,
    val userBubble: Color,
    val isLight: Boolean
)

fun maxPalette(themeMode: String): MaxPalette = when (themeMode) {
    "light" -> MaxPalette(
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF2F2F2),
        surface2 = Color(0xFFE8E8E8),
        line = Color(0xFFD9D9D9),
        text = Color(0xFF111111),
        muted = Color(0xFF666666),
        accent = MaxBlue,
        accentSoft = Color(0xFFDCE6FF),
        danger = Color(0xFFC93A2E),
        userBubble = Color(0xFFE8E8E8),
        isLight = true
    )
    "dark" -> MaxPalette(
        background = Color(0xFF121212),
        surface = Color(0xFF1E1E1E),
        surface2 = Color(0xFF262626),
        line = Color(0xFF3A3A3A),
        text = MaxText,
        muted = MaxMuted,
        accent = MaxBlue,
        accentSoft = Color(0xFF2B3A67),
        danger = MaxDanger,
        userBubble = Color(0xFF262626),
        isLight = false
    )
    else -> MaxPalette( // "black" — the default black minimal look
        background = MaxBlack,
        surface = MaxSurface,
        surface2 = MaxSurface2,
        line = MaxLine,
        text = MaxText,
        muted = MaxMuted,
        accent = MaxBlue,
        accentSoft = Color(0xFF233258),
        danger = MaxDanger,
        userBubble = MaxSurface2,
        isLight = false
    )
}

/** Font-size setting as a scale factor applied to message text. */
fun fontScale(fontSize: String): Float = when (fontSize) {
    "small" -> 0.9f
    "large" -> 1.15f
    else -> 1.0f // "normal"
}

@Composable
fun MaxTheme(themeMode: String, content: @Composable () -> Unit) {
    val palette = maxPalette(themeMode)
    val scheme = if (palette.isLight) {
        lightColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.text,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.muted,
            error = palette.danger
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            background = palette.background,
            surface = palette.surface,
            onBackground = palette.text,
            onSurface = palette.text,
            surfaceVariant = palette.surface2,
            onSurfaceVariant = palette.muted,
            error = palette.danger
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        content = content
    )
}
