package com.krillion.core.designsystem.components

import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.OutlinedTextField
import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.common.AppLanguage
import com.krillion.core.common.ThemePreferences
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.ThemeToggleIconButton
import com.krillion.core.designsystem.theme.ThemeWaterTransitionState

/**
 * Configuração para oferecer a opção "Definir como app padrão" dentro das Configurações.
 */
data class KrillionDefaultAppConfig(
    val title: String,
    val subtitle: String,
    val roleName: String? = null,
    val fallbackSettingsAction: String = Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS,
)

/**
 * Abre a solicitação de papel padrão do Android (RoleManager na API 29+) ou configurações do sistema.
 */
fun openDefaultAppRequest(context: Context, config: KrillionDefaultAppConfig, onRoleIntent: ((Intent) -> Unit)? = null) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && config.roleName != null) {
        val rm = context.getSystemService(RoleManager::class.java)
        if (rm != null && rm.isRoleAvailable(config.roleName)) {
            if (!rm.isRoleHeld(config.roleName)) {
                val roleIntent = rm.createRequestRoleIntent(config.roleName)
                if (onRoleIntent != null) {
                    onRoleIntent(roleIntent)
                    return
                }
            }
        }
    }
    runCatching {
        val intent = Intent(config.fallbackSettingsAction).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }
}

/**
 * Shared flash-free TopAppBar enforcing Krillion chrome ordering inside a Bundled obsidian pill capsule:
 * `[app-specific actions] -> [Theme toggle] -> [Grid/Sort (when provided)] -> [Settings]`,
 * paired with a bold editorial title and optional subtitle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrillionTopAppBar(
    title: String,
    showSettingsScreen: Boolean,
    themeTransitionState: ThemeWaterTransitionState,
    onOpenSettings: () -> Unit,
    onBackFromSettings: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onOpenGridSort: (() -> Unit)? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = if (showSettingsScreen) {
                            appString(R.string.krillion_settings_title)
                        } else {
                            title
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 23.sp,
                            letterSpacing = (-0.4).sp,
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!showSettingsScreen && !subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            },
            navigationIcon = {
                if (showSettingsScreen) {
                    IconButton(
                        onClick = onBackFromSettings,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .size(44.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = appString(R.string.krillion_cd_back),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                } else {
                    navigationIcon()
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
            ),
            actions = {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.padding(end = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                    ) {
                        if (!showSettingsScreen) {
                            actions()
                        }
                        ThemeToggleIconButton(
                            state = themeTransitionState,
                            switchToLightDescription = appString(R.string.krillion_cd_switch_to_light),
                            switchToDarkDescription = appString(R.string.krillion_cd_switch_to_dark),
                            modifier = Modifier.size(40.dp),
                        )
                        if (!showSettingsScreen && onOpenGridSort != null) {
                            IconButton(
                                onClick = onOpenGridSort,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GridView,
                                    contentDescription = appString(R.string.krillion_cd_grid_sort),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (!showSettingsScreen) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = appString(R.string.krillion_cd_settings),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            },
        )
    }
}

/**
 * Container card padronizado para agrupar itens dentro de `extraSections` de [KrillionSettingsScreen].
 */
@Composable
fun KrillionSettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            content = content,
        )
    }
}

private data class SettingEntry(val title: String, val subtitle: String?)
private val LocalSettingSections = compositionLocalOf<MutableMap<BringIntoViewRequester, SettingEntry>?> { null }

@Composable
internal fun Modifier.settingAnchor(title: String, subtitle: String? = null): Modifier {
    val sections = LocalSettingSections.current ?: return this
    val anchor = remember { BringIntoViewRequester() }
    DisposableEffect(title, subtitle, sections, anchor) {
        sections[anchor] = SettingEntry(title, subtitle)
        onDispose { sections.remove(anchor) }
    }
    return bringIntoViewRequester(anchor)
}

/**
 * Grupo visual padronizado de configurações com fundo secundário (`surfaceContainerLow`),
 * borda sutil e título destacado na cor primária (padrão Krillion Music).
 */
@Composable
fun KrillionSettingsGroup(
    title: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(contentSpace(14.dp)),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.settingAnchor(title)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

/**
 * Variante de [KrillionSettingsGroup] para linhas que já possuem padding horizontal interno
 * (como [KrillionPreferenceRow] e [KrillionSwitchRow]).
 */
@Composable
fun KrillionSettingsGroupRows(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.settingAnchor(title)
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
            )
            content()
        }
    }
}

/**
 * Shared full-screen Settings template used across Krillion apps, with Appearance, optional
 * default-app selector, optional app-specific [extraSections], About metadata, and language picker.
 */
@Composable
fun KrillionSettingsScreen(
    themePreferences: ThemePreferences,
    versionName: String,
    privacySummary: String,
    onDynamicColorChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    defaultAppConfig: KrillionDefaultAppConfig? = null,
    secondaryDefaultAppConfig: KrillionDefaultAppConfig? = null,
    showBatteryOptimizationOption: Boolean = false,
    extraSections: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var showLanguagePicker by rememberSaveable { mutableStateOf(false) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { }

    val sections = remember { androidx.compose.runtime.mutableStateMapOf<BringIntoViewRequester, SettingEntry>() }
    var query by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    CompositionLocalProvider(LocalSettingSections provides sections) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 6.dp, bottom = 24.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                label = { Text(appString(R.string.krillion_find_section)) },
                singleLine = true,
                trailingIcon = if (query.isNotEmpty()) {
                    { TextButton(onClick = { query = "" }) { Text(appString(R.string.krillion_search_clear)) } }
                } else null,
            )
            if (query.isNotBlank()) {
                val term = query.trim()
                val matches = sections.entries.filter { (_, entry) ->
                    entry.title.contains(term, ignoreCase = true) ||
                        entry.subtitle?.contains(term, ignoreCase = true) == true
                }.sortedBy { it.value.title }
                if (matches.isEmpty()) {
                    Text(appString(R.string.krillion_no_section), Modifier.padding(16.dp))
                }
                matches.forEach { (anchor, entry) ->
                    TextButton(onClick = {
                        keyboard?.hide()
                        scope.launch { anchor.bringIntoView() }
                    }, modifier = Modifier.fillMaxWidth()) { Text(entry.title) }
                }
            }
            KrillionSettingsGroupRows(title = appString(R.string.krillion_section_appearance)) {
                KrillionSwitchRow(
                    title = appString(R.string.krillion_pref_dynamic_color_title),
                    subtitle = appString(
                        if (supportsDynamicColor) {
                            R.string.krillion_pref_dynamic_color_on_sub
                        } else {
                            R.string.krillion_pref_dynamic_color_off_sub
                        },
                    ),
                    icon = Icons.Outlined.Palette,
                    checked = themePreferences.dynamicColor && supportsDynamicColor,
                    onCheckedChange = onDynamicColorChange,
                    enabled = supportsDynamicColor,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                KrillionPreferenceRow(
                    title = appString(R.string.krillion_pref_language_title),
                    subtitle = themePreferences.language.displayName,
                    icon = Icons.Outlined.Language,
                    onClick = { showLanguagePicker = true },
                )
            }

            if (defaultAppConfig != null || secondaryDefaultAppConfig != null) {
                KrillionSettingsGroupRows(title = appString(R.string.krillion_section_default_app)) {
                    if (defaultAppConfig != null) {
                        KrillionPreferenceRow(
                            title = defaultAppConfig.title,
                            subtitle = defaultAppConfig.subtitle,
                            icon = Icons.Outlined.StarOutline,
                            onClick = {
                                openDefaultAppRequest(
                                    context = context,
                                    config = defaultAppConfig,
                                    onRoleIntent = { roleIntent ->
                                        runCatching { roleLauncher.launch(roleIntent) }
                                    },
                                )
                            },
                        )
                    }
                    if (defaultAppConfig != null && secondaryDefaultAppConfig != null) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                    }
                    if (secondaryDefaultAppConfig != null) {
                        KrillionPreferenceRow(
                            title = secondaryDefaultAppConfig.title,
                            subtitle = secondaryDefaultAppConfig.subtitle,
                            icon = Icons.Outlined.StarOutline,
                            onClick = {
                                openDefaultAppRequest(
                                    context = context,
                                    config = secondaryDefaultAppConfig,
                                    onRoleIntent = { roleIntent ->
                                        runCatching { roleLauncher.launch(roleIntent) }
                                    },
                                )
                            },
                        )
                    }
                }
            }

            if (showBatteryOptimizationOption) {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                KrillionSettingsGroupRows(title = appString(R.string.krillion_section_battery)) {
                    KrillionPreferenceRow(
                        title = appString(R.string.krillion_pref_battery_title),
                        subtitle = appString(
                            if (ignoringBattery) {
                                R.string.krillion_pref_battery_unrestricted_sub
                            } else {
                                R.string.krillion_pref_battery_optimized_sub
                            },
                        ),
                        icon = Icons.Outlined.BatteryChargingFull,
                        onClick = {
                            val opened = runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    },
                                )
                            }.isSuccess
                            if (!opened) {
                                runCatching {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.parse("package:${context.packageName}"),
                                        ).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
            }

            if (extraSections != null) {
                extraSections()
            }

            KrillionSettingsGroupRows(title = appString(R.string.krillion_section_about)) {
                KrillionPreferenceRow(
                    title = appString(R.string.krillion_pref_version_title),
                    subtitle = versionName,
                    icon = Icons.Outlined.Info,
                    onClick = null,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                KrillionPreferenceRow(
                    title = appString(R.string.krillion_pref_license_title),
                    subtitle = appString(R.string.krillion_pref_license_sub),
                    icon = Icons.Outlined.Description,
                    onClick = null,
                )

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )

                KrillionPreferenceRow(
                    title = appString(R.string.krillion_pref_privacy_title),
                    subtitle = privacySummary,
                    icon = Icons.Outlined.Lock,
                    onClick = null,
                )
            }
        }
    }

    if (showLanguagePicker) {
        AlertDialog(
            onDismissRequest = { showLanguagePicker = false },
            title = { Text(appString(R.string.krillion_dialog_language_title)) },
            text = {
                Column {
                    AppLanguage.entries.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    role = Role.RadioButton,
                                    onClick = {
                                        onLanguageChange(lang)
                                        showLanguagePicker = false
                                    },
                                )
                                .padding(vertical = contentSpace(10.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = lang == themePreferences.language,
                                onClick = null,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = lang.displayName,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguagePicker = false }) {
                    Text(appString(R.string.krillion_btn_close))
                }
            },
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Applies `WindowManager.LayoutParams.FLAG_SECURE` while [enabled] is true so sensitive
 * screens (such as vaults and locked notes) block screenshots and hide previews in Recents.
 */
@Composable
fun KrillionSecureScreenEffect(enabled: Boolean) {
    val context = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    DisposableEffect(context, view, enabled) {
        val activityWindow = context.findActivity()?.window
        val dialogWindow = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window
        val windows = listOfNotNull(activityWindow, dialogWindow).distinct()
        if (enabled) {
            windows.forEach { it.addFlags(WindowManager.LayoutParams.FLAG_SECURE) }
        }
        onDispose {
            if (enabled) {
                windows.forEach { it.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
            }
        }
    }
}

/**
 * Shared SAF text writer running stream I/O off the main thread.
 */
@Composable
fun rememberKrillionTextDocumentWriter(
    mimeType: String,
    onProvideContent: suspend () -> String,
    onFinished: (Boolean) -> Unit = {},
): (suggestedFileName: String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(mimeType),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val content = onProvideContent()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }.isSuccess
            }
            onFinished(ok)
        }
    }
    return { fileName -> launcher.launch(fileName) }
}

/**
 * Shared SAF text reader running stream I/O off the main thread.
 */
@Composable
fun rememberKrillionTextDocumentReader(
    onReadContent: suspend (String) -> Boolean,
    onFinished: (Boolean) -> Unit = {},
    mimeTypes: Array<String> = arrayOf("*/*"),
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        .orEmpty()
                }.getOrDefault("")
            }
            val ok = raw.isNotBlank() && runCatching { onReadContent(raw) }.getOrDefault(false)
            onFinished(ok)
        }
    }
    return { launcher.launch(mimeTypes) }
}

/**
 * Shared SAF JSON backup export/import launchers removing duplicated stream boilerplate across apps.
 */
data class KrillionJsonBackupLaunchers(
    val launchExport: (suggestedFileName: String) -> Unit,
    val launchImport: () -> Unit,
)

@Composable
fun rememberKrillionJsonBackupLaunchers(
    onExportJson: suspend () -> String,
    onImportJson: suspend (String) -> Boolean,
    onExportFinished: (Boolean) -> Unit = {},
    onImportFinished: (Boolean) -> Unit = {},
): KrillionJsonBackupLaunchers {
    val exportFn = rememberKrillionTextDocumentWriter(
        mimeType = "application/json",
        onProvideContent = onExportJson,
        onFinished = onExportFinished,
    )
    val importFn = rememberKrillionTextDocumentReader(
        onReadContent = onImportJson,
        onFinished = onImportFinished,
        mimeTypes = arrayOf("*/*"),
    )
    return KrillionJsonBackupLaunchers(
        launchExport = exportFn,
        launchImport = importFn,
    )
}
