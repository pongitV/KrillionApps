package com.krillion.core.designsystem.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.ThemeMode

val LocalKrillionIsDark = compositionLocalOf { true }
val LocalKrillionSemanticColors = compositionLocalOf { KrillionDarkSemanticColors }
val LocalKrillionSuiteAppearance = compositionLocalOf { KrillionSuiteAppearance.Default }
val LocalKrillionHighRefreshRate = compositionLocalOf { false }
val LocalKrillionReducedMotion = compositionLocalOf { false }

/**
 * Shared Material 3 theme for all Krillion apps.
 * - Dark mode uses pure AMOLED Black (`#000000`) or the suite palette synced from Manager.
 * - Light mode uses pure White (`#FFFFFF`) or the suite palette synced from Manager.
 */
@Composable
fun KrillionTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    applySystemBars: Boolean = true,
    suiteAppearance: KrillionSuiteAppearance = KrillionSuiteAppearance.Default,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    KrillionTheme(
        isDarkTheme = themeMode == ThemeMode.DARK,
        dynamicColor = dynamicColor,
        applySystemBars = applySystemBars,
        suiteAppearance = suiteAppearance,
        reducedMotion = reducedMotion,
        content = content,
    )
}

@Composable
fun KrillionTheme(
    isDarkTheme: Boolean,
    dynamicColor: Boolean = false,
    applySystemBars: Boolean = true,
    suiteAppearance: KrillionSuiteAppearance = KrillionSuiteAppearance.Default,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDarkTheme -> KrillionDarkColorScheme
        else -> KrillionLightColorScheme
    }

    val baseColorScheme = when {
        !dynamicColor -> baseScheme.applySuitePalette(
            palette = suiteAppearance.paletteFor(isDarkTheme),
            isDark = isDarkTheme,
        )
        isDarkTheme -> baseScheme.toAmoledColorScheme()
        else -> baseScheme.toPureWhiteColorScheme()
    }
    val colorScheme = if (suiteAppearance.highContrast) {
        if (isDarkTheme) {
            baseColorScheme.copy(
                outline = androidx.compose.ui.graphics.Color(0xFFB8C0CC),
                outlineVariant = androidx.compose.ui.graphics.Color(0xFF7C8594),
            )
        } else {
            baseColorScheme.copy(
                outline = androidx.compose.ui.graphics.Color(0xFF1F2937),
                outlineVariant = androidx.compose.ui.graphics.Color(0xFF4B5563),
            )
        }
    } else {
        baseColorScheme
    }

    val view = LocalView.current
    if (applySystemBars && !view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    val semanticColors = if (isDarkTheme) KrillionDarkSemanticColors else KrillionLightSemanticColors

    CompositionLocalProvider(
        LocalKrillionIsDark provides isDarkTheme,
        LocalKrillionSemanticColors provides semanticColors,
        LocalKrillionSuiteAppearance provides suiteAppearance,
        LocalKrillionHighRefreshRate provides suiteAppearance.highRefreshRate120Hz,
        LocalKrillionReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KrillionTypography,
            shapes = KrillionShapes,
            content = content,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
