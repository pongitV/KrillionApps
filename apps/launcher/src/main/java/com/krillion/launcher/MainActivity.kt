package com.krillion.launcher

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.launcher.data.InstalledLauncherAppsLoader
import com.krillion.launcher.data.LauncherRepository

/**
 * Activity principal do Krillion Launcher com suporte a wallpaper real, AppWidgetHost e papel padrão HOME.
 */
class MainActivity : KrillionActivity() {

    override val useTransparentWallpaperWindow: Boolean = true

    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var appWidgetManager: AppWidgetManager
    private lateinit var launcherViewModel: LauncherViewModel
    private lateinit var repository: LauncherRepository

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetPage: Int = 0
    private var openSearchTrigger by mutableIntStateOf(0)

    private fun handleSearchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(
                com.krillion.launcher.widget.LauncherSearchWidgetProvider.EXTRA_OPEN_UNIVERSAL_SEARCH,
                false,
            ) == true
        ) {
            intent.removeExtra(com.krillion.launcher.widget.LauncherSearchWidgetProvider.EXTRA_OPEN_UNIVERSAL_SEARCH)
            openSearchTrigger++
        }
    }

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        val widgetId = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val info = appWidgetManager.getAppWidgetInfo(widgetId)
            if (info?.configure != null) {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                pendingWidgetId = widgetId
                runCatching { configureWidgetLauncher.launch(cfgIntent) }.onFailure {
                    repository.addWidgetPlacement(pendingWidgetPage, widgetId)
                }
            } else {
                repository.addWidgetPlacement(pendingWidgetPage, widgetId)
            }
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private val configureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val widgetId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidgetId) ?: pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            repository.addWidgetPlacement(pendingWidgetPage, widgetId)
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        appWidgetHost = AppWidgetHost(applicationContext, APP_WIDGET_HOST_ID)
        appWidgetManager = AppWidgetManager.getInstance(applicationContext)
        launcherViewModel = ViewModelProvider(this)[LauncherViewModel::class.java]
        repository = launcherViewModel.repository
        handleSearchIntent(intent)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSearchIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onStop() {
        runCatching { appWidgetHost.stopListening() }
        super.onStop()
    }

    private fun startWidgetPicker(page: Int) {
        val widgetId = runCatching { appWidgetHost.allocateAppWidgetId() }
            .getOrDefault(AppWidgetManager.INVALID_APPWIDGET_ID)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        pendingWidgetId = widgetId
        pendingWidgetPage = page
        val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        runCatching { pickWidgetLauncher.launch(pickIntent) }.onFailure {
            runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    private val reconfigureWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        // Nao remove widget existente se o usuario cancelar a reconfiguracao
    }

    private fun reconfigureWidget(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val info = runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull() ?: return
        if (info.configure != null) {
            runCatching {
                appWidgetHost.startAppWidgetConfigureActivityForResult(
                    this,
                    appWidgetId,
                    0,
                    REQUEST_RECONFIGURE_WIDGET,
                    null,
                )
            }.onFailure {
                val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                    component = info.configure
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                runCatching { reconfigureWidgetLauncher.launch(cfgIntent) }
            }
        } else {
            InstalledLauncherAppsLoader.launchApp(applicationContext, info.provider.packageName)
        }
    }

    private fun deleteWidgetId(widgetId: Int) {
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost.deleteAppWidgetId(widgetId) }
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val database by launcherViewModel.database.collectAsStateWithLifecycle()
        val installedApps by launcherViewModel.installedApps.collectAsStateWithLifecycle()
        var refreshNonce by remember { mutableIntStateOf(0) }
        var isDefaultHome by remember { mutableStateOf(InstalledLauncherAppsLoader.isDefaultHomeLauncher(applicationContext)) }
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var showDrawer by rememberSaveable { mutableStateOf(false) }

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    isDefaultHome = InstalledLauncherAppsLoader.isDefaultHomeLauncher(applicationContext)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        DisposableEffect(Unit) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    refreshNonce++
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            ContextCompat.registerReceiver(
                applicationContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            onDispose { runCatching { applicationContext.unregisterReceiver(receiver) } }
        }

        LaunchedEffect(refreshNonce) {
            launcherViewModel.refreshInstalledApps()
        }

        hostContent {
            LauncherApp(
                appState = appState,
                database = database,
                apps = installedApps,
                repository = repository,
                appWidgetHost = appWidgetHost,
                appWidgetManager = appWidgetManager,
                isDefaultHome = isDefaultHome,
                onPickWidget = ::startWidgetPicker,
                onConfigureWidget = ::reconfigureWidget,
                onDeleteWidgetId = ::deleteWidgetId,
                showDrawer = showDrawer,
                onShowDrawer = { showDrawer = it },
                showSettingsScreen = showSettings,
                onShowSettingsScreen = { showSettings = it },
                openSearchTrigger = openSearchTrigger,
                onRefresh = { refreshNonce++ },
            )
        }
    }

    companion object {
        private const val APP_WIDGET_HOST_ID = 1024
        private const val REQUEST_RECONFIGURE_WIDGET = 1042
    }
}
