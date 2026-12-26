package com.krillion.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.krillion.core.common.KrillionThemePalette

// Pure White Light ColorScheme + light shrimp-gray tones
val KrillionLightColorScheme = lightColorScheme(
    primary = Color(0xFF5A5E66),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6E8EC),
    onPrimaryContainer = Color(0xFF1E2024),
    secondary = Color(0xFF6F747D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFECEEF1),
    onSecondaryContainer = Color(0xFF22252A),
    tertiary = Color(0xFF828790),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF0F2F5),
    onTertiaryContainer = Color(0xFF26292E),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color.White,
    onBackground = Color(0xFF1B1D21),
    surface = Color.White,
    onSurface = Color(0xFF1B1D21),
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFF4B4F57),
    outline = Color(0xFF7A7E86),
    outlineVariant = Color(0xFFDCE0E6),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF0F2F5),
    surfaceContainerHigh = Color(0xFFE8EAEE),
    surfaceContainerHighest = Color(0xFFDFE2E7),
)

// Pure AMOLED Black Dark ColorScheme + bold luminous shrimp-orange tones (Bundled obsidian elevation)
val KrillionDarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF7222),
    onPrimary = Color(0xFF1A0700),
    primaryContainer = Color(0xFF2E1508),
    onPrimaryContainer = Color(0xFFFF9B5C),
    secondary = Color(0xFFFF944D),
    onSecondary = Color(0xFF210B00),
    secondaryContainer = Color(0xFF19191F),
    onSecondaryContainer = Color(0xFFF3ECE8),
    tertiary = Color(0xFFFFA952),
    onTertiary = Color(0xFF241100),
    tertiaryContainer = Color(0xFF261A10),
    onTertiaryContainer = Color(0xFFFFD8B0),
    error = Color(0xFFFF6E6E),
    onError = Color(0xFF3E0003),
    errorContainer = Color(0xFF341114),
    onErrorContainer = Color(0xFFFFB4AB),
    background = Color.Black,
    onBackground = Color(0xFFF4F1F0),
    surface = Color.Black,
    onSurface = Color(0xFFF4F1F0),
    surfaceTint = Color.Transparent,
    surfaceVariant = Color(0xFF121216),
    onSurfaceVariant = Color(0xFFC2BCBA),
    outline = Color(0xFF34343D),
    outlineVariant = Color(0xFF23232A),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0C0C0E),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF18181E),
    surfaceContainerHighest = Color(0xFF212128),
)

/**
 * Forces pure white background/surface while keeping light gray containers and dynamic accents.
 */
fun ColorScheme.toPureWhiteColorScheme(): ColorScheme = copy(
    background = Color.White,
    surface = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF0F2F5),
    surfaceContainerHigh = Color(0xFFE8EAEE),
    surfaceContainerHighest = Color(0xFFDFE2E7),
)

/**
 * Converts a dark [ColorScheme] into a pure black AMOLED scheme with crisp obsidian cards.
 */
fun ColorScheme.toAmoledColorScheme(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceTint = Color.Transparent,
    surfaceVariant = Color(0xFF121216),
    outline = Color(0xFF34343D),
    outlineVariant = Color(0xFF23232A),
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0C0C0E),
    surfaceContainer = Color(0xFF121216),
    surfaceContainerHigh = Color(0xFF18181E),
    surfaceContainerHighest = Color(0xFF212128),
)

/**
 * Converte `#RRGGBB` em Compose [Color] com fallback seguro.
 */
fun parseSuiteColorHex(hex: String, fallbackHex: String): Color =
    Color(KrillionThemePalette.parseRgbInt(hex, fallbackHex))

/**
 * Aplica uma paleta global customizada (criada no Krillion Manager) garantindo contraste legível.
 */
fun ColorScheme.applySuitePalette(
    palette: KrillionThemePalette,
    isDark: Boolean,
): ColorScheme {
    val fallback = if (isDark) KrillionThemePalette.DefaultDark else KrillionThemePalette.DefaultLight
    val accent = parseSuiteColorHex(palette.accentHex, fallback.accentHex)
    val bg = parseSuiteColorHex(palette.backgroundHex, fallback.backgroundHex)
    val card = parseSuiteColorHex(palette.cardSurfaceHex, fallback.cardSurfaceHex)
    val border = parseSuiteColorHex(palette.cardBorderHex, fallback.cardBorderHex)

    val onAccent = if (accent.luminance() > 0.42f) Color(0xFF141110) else Color.White
    val onBg = if (bg.luminance() > 0.5f) Color(0xFF1B1D21) else Color(0xFFF4F1F0)
    val onBgVariant = if (bg.luminance() > 0.5f) Color(0xFF4B4F57) else Color(0xFFC2BCBA)
    val containerBase = lerp(bg, accent, if (isDark) 0.18f else 0.14f)
    val onContainer = if (isDark) lerp(accent, Color.White, 0.25f) else lerp(accent, Color.Black, 0.45f)
    val highMix = if (isDark) Color.White else Color.Black
    val lowSurface = lerp(bg, card, 0.6f)
    val highSurface = lerp(card, highMix, if (isDark) 0.05f else 0.04f)
    val highestSurface = lerp(card, highMix, if (isDark) 0.10f else 0.08f)

    return copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = containerBase,
        onPrimaryContainer = onContainer,
        secondary = lerp(accent, highMix, 0.18f),
        onSecondary = onAccent,
        secondaryContainer = lerp(card, highMix, 0.04f),
        onSecondaryContainer = onBg,
        background = bg,
        onBackground = onBg,
        surface = bg,
        onSurface = onBg,
        surfaceTint = Color.Transparent,
        surfaceVariant = card,
        onSurfaceVariant = onBgVariant,
        outline = lerp(border, highMix, 0.16f),
        outlineVariant = border,
        surfaceContainerLowest = bg,
        surfaceContainerLow = lowSurface,
        surfaceContainer = card,
        surfaceContainerHigh = highSurface,
        surfaceContainerHighest = highestSurface,
    )
}

/**
 * Shared semantic status colors tuned for WCAG AA contrast across light and AMOLED dark themes.
 */
data class KrillionSemanticColors(
    val success: Color,
    val warning: Color,
    val info: Color,
    val danger: Color,
    val priorityHigh: Color,
    val priorityMedium: Color,
    val priorityLow: Color,
    val otpHighlight: Color,
)

val KrillionLightSemanticColors = KrillionSemanticColors(
    success = Color(0xFF2E7D32),
    warning = Color(0xFFEF6C00),
    info = Color(0xFF1565C0),
    danger = Color(0xFFC62828),
    priorityHigh = Color(0xFFC62828),
    priorityMedium = Color(0xFFEF6C00),
    priorityLow = Color(0xFF1565C0),
    otpHighlight = Color(0xFF00695C),
)

val KrillionDarkSemanticColors = KrillionSemanticColors(
    success = Color(0xFF66BB6A),
    warning = Color(0xFFFFB74D),
    info = Color(0xFF64B5F6),
    danger = Color(0xFFEF5350),
    priorityHigh = Color(0xFFFF6E6E),
    priorityMedium = Color(0xFFFFB74D),
    priorityLow = Color(0xFF64B5F6),
    otpHighlight = Color(0xFFFF8C3B),
)
