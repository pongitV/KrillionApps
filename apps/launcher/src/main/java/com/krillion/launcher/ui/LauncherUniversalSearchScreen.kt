package com.krillion.launcher.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.R
import com.krillion.launcher.data.LauncherCustomAppIcon
import com.krillion.launcher.data.LauncherUniversalSearchEngine
import com.krillion.launcher.data.UniversalFileCategory
import com.krillion.launcher.data.UniversalSearchResults
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherSearchConfig
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Tela dedicada de pesquisa universal estilo BundledNotes:
 * - Pesquisa na internet via Google sempre no topo
 * - Resultados separados por seções: Cálculo Rápido, Contatos, Arquivos e Documentos,
 *   Mídia, Agenda, Pastas e Configurações do Android (sem pesquisar apps).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LauncherUniversalSearchScreen(
    folders: List<LauncherFolder>,
    accentColor: Color,
    onOpenFolder: (LauncherFolder) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    includeApps: Boolean = false,
    installedApps: List<LauncherAppItem> = emptyList(),
    customLabels: Map<String, String> = emptyMap(),
    customIcons: Map<String, String> = emptyMap(),
    iconShape: Shape = CircleShape,
    onLaunchApp: (LauncherAppItem) -> Unit = {},
    onLongPressApp: (LauncherAppItem) -> Unit = {},
    searchConfig: LauncherSearchConfig = LauncherSearchConfig(),
    onUpdateSearchConfig: ((LauncherSearchConfig) -> LauncherSearchConfig) -> Unit = {},
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    val isPt = remember { Locale.getDefault().language.startsWith("pt", ignoreCase = true) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var query by remember { mutableStateOf("") }
    var permTick by remember { mutableIntStateOf(0) }
    var results by remember { mutableStateOf(UniversalSearchResults()) }
    var suite by remember { mutableStateOf(emptyList<com.krillion.core.integration.SuiteResult>()) }
    var visible by remember { mutableStateOf(true) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { visible = true }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_PAUSE) { visible = false; suite = emptyList() }
    LaunchedEffect(query, visible) {
        suite = emptyList()
        if (!visible || query.trim().length < 2) return@LaunchedEffect
        delay(200)
        suite = com.krillion.core.integration.searchSuite(context, query.trim())
    }

    // Pre-index normalized app labels so filtering happens synchronously on the exact same keystroke frame
    val indexedApps = remember(installedApps, customLabels) {
        installedApps.map { app ->
            val displayLabel = customLabels[app.packageName] ?: app.label
            Triple(
                app,
                LauncherUniversalSearchEngine.normalizeSearchText(displayLabel),
                app.packageName.lowercase(Locale.US),
            )
        }
    }

    val instantApps = remember(query, includeApps, searchConfig.searchApps, indexedApps) {
        if (!includeApps || !searchConfig.searchApps) return@remember emptyList()
        val normQuery = LauncherUniversalSearchEngine.normalizeSearchText(query)
        if (normQuery.isEmpty()) return@remember emptyList()
        val prefixMatches = mutableListOf<Pair<LauncherAppItem, String>>()
        val otherMatches = mutableListOf<Pair<LauncherAppItem, String>>()
        for ((app, normLabel, lowerPkg) in indexedApps) {
            when {
                normLabel.startsWith(normQuery) -> prefixMatches += app to normLabel
                normLabel.contains(normQuery) || lowerPkg.contains(normQuery) -> otherMatches += app to normLabel
            }
        }
        prefixMatches.sortBy { it.second }
        otherMatches.sortBy { it.second }
        (prefixMatches + otherMatches).take(12).map { it.first }
    }

    val instantDirectUrl = remember(query, searchConfig.searchWeb) {
        if (searchConfig.searchWeb) LauncherUniversalSearchEngine.detectDirectUrl(query) else null
    }

    fun clearAndDismiss() {
        keyboardController?.hide()
        query = ""
        results = UniversalSearchResults()
        onDismiss()
    }

    val hasContacts = remember(permTick) { LauncherUniversalSearchEngine.hasContactsPermission(context) }
    val hasMedia = remember(permTick) { LauncherUniversalSearchEngine.hasMediaPermission(context) }
    val hasAllFiles = remember(permTick) { LauncherUniversalSearchEngine.hasAllFilesPermission(context) }
    val hasFilesAccess = hasMedia || hasAllFiles
    val hasCalendar = remember(permTick) { LauncherUniversalSearchEngine.hasCalendarPermission(context) }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { permTick++ }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { permTick++ }

    val calendarPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { permTick++ }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        permTick++
    }

    LaunchedEffect(Unit) {
        delay(80)
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query, folders, permTick, searchConfig) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            results = UniversalSearchResults()
            return@LaunchedEffect
        }
        // Exibe primeiro as fontes locais, sem aguardar os provedores do Android.
        results = LauncherUniversalSearchEngine.searchAll(
            context = context, query = trimmed, folders = folders,
            searchConfig = searchConfig.copy(
                searchCalendar = false, searchContacts = false,
                searchFiles = false, searchMedia = false,
            ),
        )
        delay(120)
        results = LauncherUniversalSearchEngine.searchAll(
            context = context,
            query = trimmed,
            folders = folders,
            includeApps = false,
            installedApps = emptyList(),
            customLabels = emptyMap(),
            searchConfig = searchConfig,
        )
    }

    fun launchGoogle(q: String) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        val url = LauncherUniversalSearchEngine.buildGoogleSearchUrl(clean)
        clearAndDismiss()
        LauncherUniversalSearchEngine.openUrlInBrowser(context, url)
    }

    fun saveQueryIfNeeded(@Suppress("UNUSED_PARAMETER") q: String) = Unit

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Cabeçalho com botão voltar circular obsidiano + campo de busca em pílula
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(48.dp),
                    onClick = ::clearAndDismiss,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = appString(DesignR.string.krillion_cd_back),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = appString(
                                        if (includeApps) R.string.universal_search_hint_home else R.string.universal_search_hint,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(accentColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        when {
                                            searchConfig.searchWeb -> launchGoogle(query)
                                            includeApps && searchConfig.searchApps && instantApps.isNotEmpty() -> {
                                                val firstApp = instantApps.first()
                                                clearAndDismiss()
                                                onLaunchApp(firstApp)
                                            }
                                            else -> keyboardController?.hide()
                                        }
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = appString(DesignR.string.krillion_search_clear),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (query.isBlank()) {
                    item(key = "sources_header") {
                        KrillionSectionHeader(title = appString(R.string.universal_section_sources))
                    }
                    item(key = "sources_card") {
                        KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SearchSourceRow(
                                    icon = Icons.Outlined.Public,
                                    title = appString(R.string.search_source_web),
                                    subtitle = appString(R.string.search_source_web_sub),
                                    enabled = searchConfig.searchWeb,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchWeb = enabled) } },
                                    accentColor = accentColor,
                                )
                                SearchSourceRow(
                                    icon = Icons.Outlined.Apps,
                                    title = appString(R.string.search_source_apps),
                                    subtitle = appString(R.string.search_source_apps_sub),
                                    enabled = searchConfig.searchApps,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchApps = enabled) } },
                                    accentColor = accentColor,
                                )
                                SearchSourceRow(
                                    icon = Icons.Outlined.Calculate,
                                    title = appString(R.string.search_source_math),
                                    subtitle = appString(R.string.search_source_math_sub),
                                    enabled = searchConfig.searchMath,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchMath = enabled) } },
                                    accentColor = accentColor,
                                )
                                SearchSourceRow(
                                    icon = Icons.Outlined.Person,
                                    title = appString(R.string.universal_perm_contacts_title),
                                    subtitle = appString(R.string.universal_perm_contacts_sub),
                                    enabled = searchConfig.searchContacts,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchContacts = enabled) } },
                                    needsPermission = true,
                                    granted = hasContacts,
                                    accentColor = accentColor,
                                    onRequest = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) },
                                )
                                SearchSourceRow(
                                    icon = Icons.Outlined.Description,
                                    title = appString(R.string.search_source_files),
                                    subtitle = appString(R.string.search_source_files_sub),
                                    enabled = searchConfig.searchFiles,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchFiles = enabled) } },
                                    needsPermission = true,
                                    granted = hasFilesAccess,
                                    accentColor = accentColor,
                                    extraActionLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasAllFiles) {
                                        appString(R.string.universal_perm_all_files_btn)
                                    } else {
                                        null
                                    },
                                    onExtraAction = { LauncherUniversalSearchEngine.openAllFilesAccessSettings(context) },
                                    onRequest = { mediaPermLauncher.launch(LauncherUniversalSearchEngine.requiredMediaPermissions()) },
                                )
                                SearchSourceRow(
                                    icon = Icons.Outlined.Image,
                                    title = appString(R.string.search_source_media),
                                    subtitle = appString(R.string.search_source_media_sub),
                                    enabled = searchConfig.searchMedia,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchMedia = enabled) } },
                                    needsPermission = true,
                                    granted = hasFilesAccess,
                                    accentColor = accentColor,
                                    onRequest = { mediaPermLauncher.launch(LauncherUniversalSearchEngine.requiredMediaPermissions()) },
                                )
                                SearchSourceRow(
                                    icon = Icons.Outlined.Event,
                                    title = appString(R.string.universal_perm_calendar_title),
                                    subtitle = appString(R.string.universal_perm_calendar_sub),
                                    enabled = searchConfig.searchCalendar,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchCalendar = enabled) } },
                                    needsPermission = true,
                                    granted = hasCalendar,
                                    accentColor = accentColor,
                                    onRequest = { calendarPermLauncher.launch(Manifest.permission.READ_CALENDAR) },
                                )
                                SearchSourceRow(
                                    icon = Icons.Outlined.Settings,
                                    title = appString(R.string.search_source_settings),
                                    subtitle = appString(R.string.search_source_settings_sub),
                                    enabled = searchConfig.searchSettings,
                                    onToggle = { enabled -> onUpdateSearchConfig { it.copy(searchSettings = enabled) } },
                                    accentColor = accentColor,
                                )
                            }
                        }
                    }
                } else {
                    // 1. Internet / Google SEMPRE NO TOPO
                    if (searchConfig.searchWeb) {
                        item(key = "hdr_web") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_web))
                        }
                        item(key = "google_search_card") {
                            KrillionBundledCard(
                                onClick = { launchGoogle(query) },
                                selected = true,
                                accentColor = accentColor,
                                accentStripeColor = accentColor,
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    KrillionIconBadge(icon = Icons.Outlined.Public, tint = accentColor)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = appString(R.string.universal_google_action, query.trim()),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = appString(R.string.universal_google_sub),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        (instantDirectUrl ?: results.directUrl)?.let { url ->
                            item(key = "direct_url_card") {
                                KrillionBundledCard(
                                    onClick = {
                                        saveQueryIfNeeded(query)
                                        clearAndDismiss()
                                        LauncherUniversalSearchEngine.openUrlInBrowser(context, url)
                                    },
                                    contentPadding = PaddingValues(14.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        KrillionIconBadge(icon = Icons.Outlined.Language, tint = accentColor)
                                        Text(
                                            text = appString(R.string.universal_open_url, url),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 1.5. Aplicativos instantâneos (sem delay / zero IO)
                    if (includeApps && searchConfig.searchApps && instantApps.isNotEmpty()) {
                        item(key = "hdr_apps") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_apps))
                        }
                        items(items = instantApps, key = { "app_${it.packageName}" }) { app ->
                            val label = customLabels[app.packageName] ?: app.label
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .combinedClickable(
                                        onClick = {
                                            keyboardController?.hide()
                                            query = ""
                                            results = UniversalSearchResults()
                                            onLaunchApp(app)
                                        },
                                        onLongClick = { onLongPressApp(app) },
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    LauncherCustomAppIcon(
                                        packageName = app.packageName,
                                        customIconSpec = customIcons[app.packageName],
                                        contentDescription = label,
                                        modifier = Modifier.size(40.dp).clip(iconShape),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // 2. Cálculo rápido
                    if (searchConfig.searchMath) results.mathResult?.let { math ->
                        item(key = "hdr_math") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_math))
                        }
                        item(key = "math_card") {
                            KrillionBundledCard(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("calc", math))
                                    Toast.makeText(
                                        context,
                                        appResources.getString(R.string.universal_copied_result),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                },
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    KrillionIconBadge(icon = Icons.Outlined.Calculate, tint = accentColor)
                                    Text(
                                        text = "= $math",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = accentColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = appString(R.string.universal_copy_result),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 3. Contatos
                    if (searchConfig.searchContacts && !hasContacts) {
                        item(key = "contacts_perm") {
                            InlineSourcePromptCard(
                                icon = Icons.Outlined.Person,
                                title = appString(R.string.universal_perm_contacts_title),
                                subtitle = appString(R.string.universal_perm_contacts_sub),
                                accentColor = accentColor,
                                onAllow = { contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS) },
                            )
                        }
                    } else if (searchConfig.searchContacts && results.contacts.isNotEmpty()) {
                        item(key = "hdr_contacts") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_contacts, results.contacts.size))
                        }
                        items(results.contacts, key = { "c_${it.id}_${it.phone}" }) { contact ->
                            KrillionBundledCard(
                                onClick = {
                                    saveQueryIfNeeded(query)
                                    LauncherUniversalSearchEngine.openContact(context, contact)
                                },
                                contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = accentColor.copy(alpha = 0.16f),
                                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = contact.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accentColor,
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (contact.phone.isNotBlank()) {
                                            Text(
                                                text = contact.phone,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                    if (contact.phone.isNotBlank()) {
                                        IconButton(
                                            onClick = {
                                                saveQueryIfNeeded(query)
                                                LauncherUniversalSearchEngine.dialPhone(context, contact.phone)
                                            },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Call,
                                                contentDescription = appString(R.string.universal_cd_call),
                                                tint = accentColor,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                saveQueryIfNeeded(query)
                                                LauncherUniversalSearchEngine.sendSms(context, contact.phone)
                                            },
                                            modifier = Modifier.size(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Message,
                                                contentDescription = appString(R.string.universal_cd_sms),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Arquivos e Documentos
                    if ((searchConfig.searchFiles || searchConfig.searchMedia) && !hasFilesAccess) {
                        item(key = "files_perm") {
                            InlineSourcePromptCard(
                                icon = Icons.Outlined.Description,
                                title = appString(R.string.universal_perm_files_title),
                                subtitle = appString(R.string.universal_perm_files_sub),
                                accentColor = accentColor,
                                onAllow = { mediaPermLauncher.launch(LauncherUniversalSearchEngine.requiredMediaPermissions()) },
                            )
                        }
                    } else if (searchConfig.searchFiles && results.files.isNotEmpty()) {
                        item(key = "hdr_files") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_files, results.files.size))
                        }
                        items(results.files, key = { it.id }) { file ->
                            UniversalFileRowCard(
                                file = file,
                                accentColor = accentColor,
                                onClick = {
                                    saveQueryIfNeeded(query)
                                    LauncherUniversalSearchEngine.openFileHit(context, file)
                                },
                            )
                        }
                    }

                    // 5. Mídia (imagens, vídeos, áudio)
                    if (searchConfig.searchMedia && hasFilesAccess && results.media.isNotEmpty()) {
                        item(key = "hdr_media") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_media, results.media.size))
                        }
                        items(results.media, key = { it.id }) { mediaItem ->
                            UniversalFileRowCard(
                                file = mediaItem,
                                accentColor = accentColor,
                                onClick = {
                                    saveQueryIfNeeded(query)
                                    LauncherUniversalSearchEngine.openFileHit(context, mediaItem)
                                },
                            )
                        }
                    }

                    // 6. Agenda
                    if (searchConfig.searchCalendar && hasCalendar && results.calendarEvents.isNotEmpty()) {
                        item(key = "hdr_calendar") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_calendar, results.calendarEvents.size))
                        }
                        items(results.calendarEvents, key = { "ev_${it.eventId}" }) { ev ->
                            KrillionBundledCard(
                                onClick = {
                                    saveQueryIfNeeded(query)
                                    LauncherUniversalSearchEngine.openCalendarEvent(context, ev.eventId)
                                },
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    KrillionIconBadge(icon = Icons.Outlined.Event, tint = accentColor)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ev.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val detail = listOf(ev.timeLabel, ev.location)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • ")
                                        if (detail.isNotBlank()) {
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    items(suite, key = { "suite_${it.pkg}_${it.id}" }) { hit ->
                        KrillionBundledCard(onClick = { hit.open(context) }, contentPadding = PaddingValues(14.dp)) {
                            Column {
                                Text(appString(if (hit.pkg.endsWith(".notes")) R.string.suite_notes else R.string.suite_tasks),
                                    style = MaterialTheme.typography.labelSmall, color = accentColor)
                                Text(hit.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    // 8. Configurações do sistema
                    if (searchConfig.searchSettings && results.settings.isNotEmpty()) {
                        item(key = "hdr_settings") {
                            KrillionSectionHeader(title = appString(R.string.universal_section_settings, results.settings.size))
                        }
                        items(results.settings, key = { "st_${it.id}" }) { shortcut ->
                            KrillionBundledCard(
                                onClick = {
                                    saveQueryIfNeeded(query)
                                    LauncherUniversalSearchEngine.openSystemSetting(context, shortcut)
                                },
                                contentPadding = PaddingValues(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    KrillionIconBadge(icon = Icons.Outlined.Settings, tint = accentColor)
                                    Text(
                                        text = shortcut.localizedTitle(isPt),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    val hasVisibleLocalResults = suite.isNotEmpty() ||
                        (includeApps && searchConfig.searchApps && instantApps.isNotEmpty()) ||
                            (searchConfig.searchMath && results.mathResult != null) ||
                            (searchConfig.searchContacts && hasContacts && results.contacts.isNotEmpty()) ||
                            (searchConfig.searchFiles && hasFilesAccess && results.files.isNotEmpty()) ||
                            (searchConfig.searchMedia && hasFilesAccess && results.media.isNotEmpty()) ||
                            (searchConfig.searchCalendar && hasCalendar && results.calendarEvents.isNotEmpty()) ||
                            (searchConfig.searchSettings && results.settings.isNotEmpty())
                    val noPromptVisible =
                        (!searchConfig.searchContacts || hasContacts) &&
                            (!(searchConfig.searchFiles || searchConfig.searchMedia) || hasFilesAccess)
                    if (!hasVisibleLocalResults && noPromptVisible) {
                        item(key = "no_local") {
                            Text(
                                text = appString(
                                    if (searchConfig.searchWeb) R.string.universal_no_local_results
                                    else R.string.universal_no_results_web_off,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UniversalFileRowCard(
    file: com.krillion.launcher.data.UniversalFileHit,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val icon = when (file.category) {
        UniversalFileCategory.IMAGE -> Icons.Outlined.Image
        UniversalFileCategory.VIDEO -> Icons.Outlined.VideoFile
        UniversalFileCategory.AUDIO -> Icons.Outlined.AudioFile
        UniversalFileCategory.DOCUMENT -> Icons.Outlined.Description
        UniversalFileCategory.OTHER -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }
    KrillionBundledCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KrillionIconBadge(icon = icon, tint = accentColor)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (file.subtitle.isNotBlank()) {
                    Text(
                        text = file.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchSourceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    accentColor: Color,
    needsPermission: Boolean = false,
    granted: Boolean = true,
    onRequest: (() -> Unit)? = null,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null,
) {
    val contentAlpha = if (enabled) 1f else 0.48f
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KrillionIconBadge(
                icon = icon,
                tint = accentColor.copy(alpha = contentAlpha),
                size = 38.dp,
                iconSize = 18.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    maxLines = 2,
                )
            }
            KrillionSwitch(
                checked = enabled,
                onCheckedChange = onToggle,
                checkedTrackColor = accentColor,
                checkedThumbColor = resolveAutoContentColor(accentColor),
            )
        }
        val showGrantButton = !granted && onRequest != null
        val showExtraAction = extraActionLabel != null && onExtraAction != null
        if (enabled && needsPermission && (showGrantButton || showExtraAction)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 50.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showGrantButton) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier.clickable(onClick = onRequest),
                    ) {
                        Text(
                            text = appString(R.string.universal_perm_grant),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                if (showExtraAction) {
                    TextButton(
                        onClick = onExtraAction,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    ) {
                        Text(extraActionLabel, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineSourcePromptCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onAllow: () -> Unit,
) {
    KrillionBundledCard(
        onClick = onAllow,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            KrillionIconBadge(icon = icon, tint = accentColor, size = 36.dp, iconSize = 18.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = appString(R.string.universal_perm_grant),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
        }
    }
}
