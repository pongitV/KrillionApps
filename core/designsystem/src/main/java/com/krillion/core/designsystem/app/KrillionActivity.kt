package com.krillion.core.designsystem.app

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.AppLanguage
import com.krillion.core.common.LauncherIconSwitcher
import com.krillion.core.common.ThemeMode
import com.krillion.core.common.ThemePreferences
import com.krillion.core.common.ThemePreferencesRepository
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.locale.ProvideAppLanguage
import com.krillion.core.designsystem.theme.KrillionWaterThemeHost
import com.krillion.core.designsystem.theme.ThemeWaterTransitionState
import com.krillion.core.designsystem.theme.rememberThemeWaterTransitionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class KrillionAppState(
    val themePreferences: ThemePreferences,
    val themeTransitionState: ThemeWaterTransitionState,
    val onDynamicColorChange: (Boolean) -> Unit,
    val onLanguageChange: (AppLanguage) -> Unit,
)

/**
 * Shared base Activity for Krillion apps.
 *
 * Applies the matching dark/light launch theme before `super.onCreate`, shows the standard
 * Krillion spinning-shrimp cold-start splash overlay, keeps Recent Tasks metadata in sync with
 * the active theme icon, manages edge-to-edge display and persisted preferences, and switches
 * launcher components safely in [onStop].
 */
abstract class KrillionActivity : ComponentActivity() {
    private lateinit var themeRepository: ThemePreferencesRepository
    private var desiredIconIsDark: Boolean? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        val initialIsDark = ThemePreferencesRepository.isDarkThemeSync(applicationContext)
        setTheme(if (initialIsDark) R.style.Theme_Krillion_Dark else R.style.Theme_Krillion_Light)

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.setBackgroundDrawable(ColorDrawable(if (initialIsDark) Color.BLACK else Color.WHITE))
        LauncherIconSwitcher.applyTaskDescription(this, initialIsDark)
        themeRepository = ThemePreferencesRepository(applicationContext)

        setContent {
            val initialPreferences = remember(initialIsDark) {
                ThemePreferences(
                    themeMode = if (initialIsDark) ThemeMode.DARK else ThemeMode.LIGHT,
                )
            }
            val themePreferences by themeRepository.themePreferences.collectAsStateWithLifecycle(
                initialValue = initialPreferences,
            )
            val scope = rememberCoroutineScope()
            val isDarkTheme = themePreferences.themeMode == ThemeMode.DARK
            SideEffect { desiredIconIsDark = isDarkTheme }

            LaunchedEffect(isDarkTheme) {
                ThemePreferencesRepository.cacheThemeModeSync(
                    applicationContext,
                    if (isDarkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
                )
                window.setBackgroundDrawable(
                    ColorDrawable(if (isDarkTheme) Color.BLACK else Color.WHITE),
                )
                LauncherIconSwitcher.applyTaskDescription(this@KrillionActivity, isDarkTheme)
            }

            var showLaunchSplash by remember { mutableStateOf(savedInstanceState == null) }
            LaunchedEffect(Unit) {
                if (showLaunchSplash) {
                    delay(700L)
                    showLaunchSplash = false
                }
            }

            val themeTransitionState = rememberThemeWaterTransitionState(
                isDarkTheme = isDarkTheme,
            ) { committedDark ->
                desiredIconIsDark = committedDark
                ThemePreferencesRepository.cacheThemeModeSync(
                    applicationContext,
                    if (committedDark) ThemeMode.DARK else ThemeMode.LIGHT,
                )
                LauncherIconSwitcher.applyTaskDescription(this@KrillionActivity, committedDark)
                scope.launch {
                    themeRepository.setThemeMode(
                        if (committedDark) ThemeMode.DARK else ThemeMode.LIGHT,
                    )
                }
            }

            val appState = KrillionAppState(
                themePreferences = themePreferences,
                themeTransitionState = themeTransitionState,
                onDynamicColorChange = { enabled ->
                    scope.launch { themeRepository.setDynamicColor(enabled) }
                },
                onLanguageChange = { language ->
                    scope.launch { themeRepository.setLanguage(language) }
                },
            )

            KrillionContent(appState = appState) { screenContent ->
                ProvideAppLanguage(language = themePreferences.language) {
                    KrillionWaterThemeHost(
                        state = themeTransitionState,
                        dynamicColor = themePreferences.dynamicColor,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            screenContent()

                            AnimatedVisibility(
                                visible = showLaunchSplash,
                                exit = fadeOut(animationSpec = tween(durationMillis = 260)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.background)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {},
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    KrillionLoadingSpinner(size = 104.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val isDark = desiredIconIsDark ?: return
        // Apply launcher component swap only after leaving the foreground.
        if (!isChangingConfigurations) {
            LauncherIconSwitcher.applyThemeIcon(
                context = applicationContext,
                isDark = isDark,
            )
        }
    }

    /**
     * Subclasses hoist their `rememberSaveable` UI state here above [hostContent], then wrap
     * their root composable inside `hostContent { ... }` so both water-transition layers stay in sync.
     */
    @Composable
    protected abstract fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    )
}
