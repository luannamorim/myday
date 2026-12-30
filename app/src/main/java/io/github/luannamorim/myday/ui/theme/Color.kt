package io.github.luannamorim.myday.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * MyDay color tokens. Graphite neutrals plus a single green accent reserved for "now" and
 * primary actions. Values are validated for WCAG contrast in ColorContrastTest.
 */
@Immutable
data class MyDayColors(
    val background: Color,
    val surface: Color,
    val surfaceRaised: Color,
    val outline: Color,
    val outlineStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentMuted: Color,
    val danger: Color,
    val warning: Color,
    val isDark: Boolean,
)

val DarkColors = MyDayColors(
    background = Color(0xFF0B0B0C),
    surface = Color(0xFF141416),
    surfaceRaised = Color(0xFF1C1C1F),
    outline = Color(0xFF2A2A2E),
    outlineStrong = Color(0xFF3A3A40),
    textPrimary = Color(0xFFF5F5F4),
    textSecondary = Color(0xFFA1A1A8),
    textTertiary = Color(0xFF6B6B73),
    accent = Color(0xFF47F55E),
    onAccent = Color(0xFF0B0B0C),
    accentMuted = Color(0x2447F55E),
    danger = Color(0xFFF2555A),
    warning = Color(0xFFF5A524),
    isDark = true,
)

val LightColors = MyDayColors(
    background = Color(0xFFFAFAF9),
    surface = Color(0xFFFFFFFF),
    surfaceRaised = Color(0xFFF2F2F0),
    outline = Color(0xFFE2E2DF),
    outlineStrong = Color(0xFFCBCBC7),
    textPrimary = Color(0xFF0B0B0C),
    textSecondary = Color(0xFF5A5A62),
    textTertiary = Color(0xFF8E8E95),
    accent = Color(0xFF15803D),
    onAccent = Color(0xFFFFFFFF),
    accentMuted = Color(0x1F15803D),
    danger = Color(0xFFCD2B31),
    warning = Color(0xFFB45309),
    isDark = false,
)

val LocalMyDayColors = staticCompositionLocalOf { DarkColors }
