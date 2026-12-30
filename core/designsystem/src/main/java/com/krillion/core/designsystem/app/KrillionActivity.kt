package com.krillion.core.designsystem.app

import android.content.Intent
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.krillion.core.common.AppLanguage
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.common.KrillionSuiteThemeContract
import com.krillion.core.common.KrillionSuiteThemeSync
import com.krillion.core.common.KrillionThemePalette
import com.krillion.core.common.LauncherIconSwitcher
import com.krillion.core.common.SharedTextPayload
import com.krillion.core.common.ThemeMode
import com.krillion.core.common.ThemePreferences
import com.krillion.core.common.ThemePreferencesRepository
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.components.KrillionLoadingSpinner
import com.krillion.core.designsystem.locale.ProvideAppLanguage
import com.krillion.core.designsystem.theme.KrillionWaterThemeHost
import com.krillion.core.designsystem.theme.ThemeWaterTransitionState
import com.krillion.core.designsystem.theme.rememberThemeWaterTransitionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class KrillionAppState(
    val themePreferences: ThemePreferences,
    val themeTransitionState: ThemeWaterTransitionState,
    val onDynamicColorChange: (Boolean) -> Unit,
    val onLanguageChange: (AppLanguage) -> Unit,
    val incomingSharedPayload: SharedTextPayload? = null,
    val onConsumeSharedPayload: () -> Unit = {},
    val suiteAppearance: KrillionSuiteAppearance = KrillionSuiteAppearance.Default,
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
    private var isInForeground: Boolean = false
    // Payload recebido via ACTION_SEND de outros apps da suíte (ex.: Calculadora/Relógio -> Notas)
    private var pendingSharedPayload by mutableStateOf<SharedTextPayload?>(null)

    /** Permite janelas transparentes sobre o wallpaper do sistema (ex.: Krillion Launcher). */
    protected open val useTransparentWallpaperWindow: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val initialIsDark = ThemePreferencesRepository.isDarkThemeSync(applicationContext)
        val initialDynamicColor = ThemePreferencesRepository.isDynamicColorSync(applicationContext)
        desiredIconIsDark = initialIsDark
        pendingSharedPayload = KrillionShareHelper.extractSharedText(applicationContext, intent)
        if (!useTransparentWallpaperWindow) {
            setTheme(if (initialIsDark) R.style.Theme_Krillion_Dark else R.style.Theme_Krillion_Light)
        }

        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !useTransparentWallpaperWindow) {
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                splashScreenView.remove()
            }
        }
        enableEdgeToEdge()
        // Garante que todas as janelas reportem WindowInsets.ime (evita fallback para ADJUST_PAN).
        @Suppress("DEPRECATION")
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        if (useTransparentWallpaperWindow) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        } else {
            window.setBackgroundDrawable(ColorDrawable(if (initialIsDark) Color.BLACK else Color.WHITE))
        }
        LauncherIconSwitcher.applyTaskDescription(this, initialIsDark)
        themeRepository = ThemePreferencesRepository(applicationContext)

        setContent {
            val initialPreferences = remember(initialIsDark, initialDynamicColor) {
                ThemePreferences(
                    themeMode = if (initialIsDark) ThemeMode.DARK else ThemeMode.LIGHT,
                    dynamicColor = initialDynamicColor,
                )
            }
            val themePreferences by themeRepository.themePreferences.collectAsStateWithLifecycle(
                initialValue = initialPreferences,
            )
            val scope = rememberCoroutineScope()
            val isDarkTheme = themePreferences.themeMode == ThemeMode.DARK
            var suiteAppearance by remember {
                mutableStateOf(KrillionSuiteThemeSync.loadCachedSync(applicationContext))
            }
            var reducedMotion by remember {
                mutableStateOf(readSystemReducedMotion())
            }
            val effectiveAppearance = remember(suiteAppearance) {
                suiteAppearance.resolveForPackage(applicationContext.packageName)
            }

            fun refreshSuiteAppearance() {
                reducedMotion = readSystemReducedMotion()
                scope.launch {
                    val latest = withContext(Dispatchers.IO) {
                        KrillionSuiteThemeSync.fetchFromManagerOrCache(applicationContext)
                    }
                    if (latest != suiteAppearance) {
                        suiteAppearance = latest
                    }
                }
            }

            LaunchedEffect(effectiveAppearance.highRefreshRate120Hz) {
                applyDisplayRefreshRate(effectiveAppearance.highRefreshRate120Hz)
            }

            LaunchedEffect(Unit) {
                refreshSuiteAppearance()
            }

            LifecycleEventEffect(Lifecycle.Event.ON_START) {
                refreshSuiteAppearance()
            }

            DisposableEffect(applicationContext) {
                val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        refreshSuiteAppearance()
                    }
                }
                runCatching {
                    applicationContext.contentResolver.registerContentObserver(
                        KrillionSuiteThemeContract.CONTENT_URI,
                        true,
                        observer,
                    )
                }
                onDispose {
                    runCatching {
                        applicationContext.contentResolver.unregisterContentObserver(observer)
                    }
                }
            }

            LaunchedEffect(isDarkTheme, themePreferences.dynamicColor, effectiveAppearance) {
                ThemePreferencesRepository.cacheThemeModeSync(
                    applicationContext,
                    if (isDarkTheme) ThemeMode.DARK else ThemeMode.LIGHT,
                )
                ThemePreferencesRepository.cacheDynamicColorSync(
                    applicationContext,
                    themePreferences.dynamicColor,
                )
                if (useTransparentWallpaperWindow) {
                    window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                } else {
                    val bgColorInt = if (themePreferences.dynamicColor) {
                        if (isDarkTheme) Color.BLACK else Color.WHITE
                    } else {
                        val pal = effectiveAppearance.paletteFor(isDarkTheme)
                        val fb = if (isDarkTheme) {
                            KrillionThemePalette.DefaultDark.backgroundHex
                        } else {
                            KrillionThemePalette.DefaultLight.backgroundHex
                        }
                        KrillionThemePalette.parseRgbInt(pal.backgroundHex, fb)
                    }
                    window.setBackgroundDrawable(ColorDrawable(bgColorInt))
                }
                LauncherIconSwitcher.applyTaskDescription(this@KrillionActivity, isDarkTheme)
            }

            var showLaunchSplash by remember {
                mutableStateOf(!useTransparentWallpaperWindow && savedInstanceState == null)
            }
            LaunchedEffect(Unit) {
                if (showLaunchSplash) {
                    // Transição rápida mantendo a arte de camarão apenas no instante inicial de carga
                    delay(45L)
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
                if (!isInForeground) {
                    LauncherIconSwitcher.applyThemeIcon(applicationContext, committedDark)
                }
            }
            val targetIsDark = themeTransitionState.targetIsDark
            SideEffect { desiredIconIsDark = targetIsDark }

            val appState = KrillionAppState(
                themePreferences = themePreferences,
                themeTransitionState = themeTransitionState,
                onDynamicColorChange = { enabled ->
                    scope.launch { themeRepository.setDynamicColor(enabled) }
                },
                onLanguageChange = { language ->
                    scope.launch { themeRepository.setLanguage(language) }
                },
                incomingSharedPayload = pendingSharedPayload,
                onConsumeSharedPayload = { pendingSharedPayload = null },
                suiteAppearance = suiteAppearance,
            )

            KrillionContent(appState = appState) { screenContent ->
                val resolvedLanguage = when (effectiveAppearance.globalLanguageCode.lowercase()) {
                    "en", "en-us", "en_us" -> AppLanguage.EN_US
                    "pt-br", "pt_br", "pt" -> AppLanguage.PT_BR
                    else -> themePreferences.language
                }
                ProvideAppLanguage(language = resolvedLanguage) {
                    KrillionWaterThemeHost(
                        state = themeTransitionState,
                        dynamicColor = themePreferences.dynamicColor,
                        suiteAppearance = effectiveAppearance,
                        reducedMotion = reducedMotion,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            screenContent()

                            AnimatedVisibility(
                                visible = showLaunchSplash,
                                exit = fadeOut(animationSpec = tween(durationMillis = 80)),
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        KrillionShareHelper.extractSharedText(applicationContext, intent)?.let { payload ->
            pendingSharedPayload = payload
        }
    }

    private fun readSystemReducedMotion(): Boolean = runCatching {
        Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) == 0f
    }.getOrDefault(false)

    private fun applyDisplayRefreshRate(enable120Hz: Boolean) {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val currentMode = activeDisplay.mode
            val attrs = window.attributes
            if (enable120Hz) {
                val bestMode = activeDisplay.supportedModes
                    .filter {
                        it.physicalWidth == currentMode.physicalWidth &&
                            it.physicalHeight == currentMode.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: activeDisplay.supportedModes.maxByOrNull { it.refreshRate }
                if (bestMode != null) {
                    attrs.preferredDisplayModeId = bestMode.modeId
                    attrs.preferredRefreshRate = bestMode.refreshRate
                }
            } else {
                attrs.preferredDisplayModeId = 0
                attrs.preferredRefreshRate = 0f
            }
            window.attributes = attrs
        }
    }

    override fun onStart() {
        super.onStart()
        isInForeground = true
    }

    override fun onPause() {
        super.onPause()
        syncIconAndThemeOnExit()
    }

    override fun onStop() {
        super.onStop()
        isInForeground = false
        syncIconAndThemeOnExit()
    }

    private fun syncIconAndThemeOnExit() {
        val isDark = desiredIconIsDark ?: return
        // Aplica a troca do ícone ao sair do primeiro plano mantendo a persistência sincronizada
        if (!isChangingConfigurations) {
            if (isDark != ThemePreferencesRepository.isDarkThemeSync(applicationContext)) {
                val mode = if (isDark) ThemeMode.DARK else ThemeMode.LIGHT
                ThemePreferencesRepository.cacheThemeModeSync(applicationContext, mode)
                lifecycleScope.launch {
                    themeRepository.setThemeMode(mode)
                }
            }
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
