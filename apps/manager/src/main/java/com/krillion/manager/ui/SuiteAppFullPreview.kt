package com.krillion.manager.ui
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*

import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import com.krillion.core.designsystem.R as DesignR
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krillion.core.common.KrillionSuiteAppearance
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.LocalKrillionDockBottomPadding
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.withoutBottom
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionPrimaryFab
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.KrillionTheme
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.core.designsystem.theme.rememberThemeWaterTransitionState
import com.krillion.manager.R

internal data class SuitePreviewAppSpec(
    val id: String,
    val packageName: String,
    val label: String,
    val tabs: List<KrillionNavItem>,
    val hasFab: Boolean = false,
    val fabIcon: ImageVector = Icons.Outlined.Add,
    val hasSearchFab: Boolean = false,
)

internal fun buildSuitePreviewApps(): List<SuitePreviewAppSpec> = listOf(
    SuitePreviewAppSpec(
        id = "manager",
        packageName = "com.krillion.manager",
        label = "Krillion Manager",
        tabs = listOf(
            KrillionNavItem("Apps", Icons.Outlined.Apps, Icons.Rounded.Apps),
            KrillionNavItem("Appearance", Icons.Outlined.Palette, Icons.Rounded.Palette),
            KrillionNavItem("Backups", Icons.Outlined.Backup, Icons.Rounded.Backup),
            KrillionNavItem("History", Icons.Outlined.History, Icons.Rounded.History),
        ),
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "appmanager",
        packageName = "com.krillion.appmanager",
        label = "App Manager",
        tabs = listOf(
            KrillionNavItem("Packages", Icons.Outlined.Apps, Icons.Rounded.Apps),
            KrillionNavItem("Debloat", Icons.Outlined.CleaningServices, Icons.Rounded.CleaningServices),
            KrillionNavItem("AppOps", Icons.Outlined.Security, Icons.Rounded.Security),
            KrillionNavItem("Freezer", Icons.Outlined.AcUnit, Icons.Rounded.AcUnit),
            KrillionNavItem("Background", Icons.Outlined.Shield, Icons.Rounded.Shield),
        ),
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "calculator",
        packageName = "com.krillion.calculator",
        label = "Calculator",
        tabs = listOf(
            KrillionNavItem("Calculate", Icons.Outlined.Calculate, Icons.Rounded.Calculate),
            KrillionNavItem("Graphs", Icons.AutoMirrored.Outlined.ShowChart, Icons.AutoMirrored.Rounded.ShowChart),
            KrillionNavItem("Solver", Icons.Outlined.Functions, Icons.Rounded.Functions),
            KrillionNavItem("Tools", Icons.Outlined.SwapHoriz, Icons.Rounded.SwapHoriz),
        ),
    ),
    SuitePreviewAppSpec(
        id = "calendar",
        packageName = "com.krillion.calendar",
        label = "Calendar",
        tabs = listOf(
            KrillionNavItem("Month", Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
            KrillionNavItem("Week", Icons.Outlined.ViewWeek, Icons.Rounded.ViewWeek),
            KrillionNavItem("Agenda", Icons.Outlined.ViewAgenda, Icons.Rounded.ViewAgenda),
        ),
        hasFab = true,
    ),
    SuitePreviewAppSpec(
        id = "camera",
        packageName = "com.krillion.camera",
        label = "Camera",
        tabs = emptyList(),
    ),
    SuitePreviewAppSpec(
        id = "cleaner",
        packageName = "com.krillion.cleaner",
        label = "Cleaner",
        tabs = listOf(
            KrillionNavItem("Overview", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
            KrillionNavItem("Media", Icons.Outlined.PhotoLibrary, Icons.Rounded.PhotoLibrary),
            KrillionNavItem("Duplicates", Icons.Outlined.FileCopy, Icons.Rounded.FileCopy),
            KrillionNavItem("Storage", Icons.Outlined.PieChart, Icons.Rounded.PieChart),
        ),
    ),
    SuitePreviewAppSpec(
        id = "clock",
        packageName = "com.krillion.clock",
        label = "Clock",
        tabs = listOf(
            KrillionNavItem("Clock", Icons.Outlined.Schedule, Icons.Rounded.Schedule),
            KrillionNavItem("Alarms", Icons.Outlined.Alarm, Icons.Rounded.Alarm),
            KrillionNavItem("Timer", Icons.Outlined.Timer, Icons.Rounded.Timer),
            KrillionNavItem("Stopwatch", Icons.Outlined.History, Icons.Rounded.History),
        ),
        hasFab = true,
    ),
    SuitePreviewAppSpec(
        id = "email",
        packageName = "com.krillion.email",
        label = "Email",
        tabs = listOf(
            KrillionNavItem("Accounts", Icons.Outlined.ManageAccounts, Icons.Rounded.ManageAccounts),
            KrillionNavItem("Spam", Icons.Outlined.Block, Icons.Rounded.Block),
            KrillionNavItem("Privacy", Icons.Outlined.Shield, Icons.Rounded.Shield),
        ),
        hasFab = true,
        fabIcon = Icons.Outlined.Edit,
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "files",
        packageName = "com.krillion.files",
        label = "Files",
        tabs = listOf(
            KrillionNavItem("Browse", Icons.Outlined.Folder, Icons.Rounded.Folder),
            KrillionNavItem("LAN Share", Icons.Outlined.WifiTethering, Icons.Rounded.WifiTethering),
            KrillionNavItem("Storage", Icons.Outlined.Storage, Icons.Rounded.Storage),
            KrillionNavItem("Bookmarks", Icons.Outlined.BookmarkBorder, Icons.Rounded.Bookmark),
        ),
        hasFab = true,
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "gallery",
        packageName = "com.krillion.gallery",
        label = "Gallery",
        tabs = listOf(
            KrillionNavItem("Timeline", Icons.Outlined.PhotoLibrary, Icons.Rounded.PhotoLibrary),
            KrillionNavItem("Albums", Icons.Outlined.Collections, Icons.Rounded.Collections),
            KrillionNavItem("Groups", Icons.Outlined.Contacts, Icons.Rounded.Contacts),
        ),
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "launcher",
        packageName = "com.krillion.launcher",
        label = "Launcher",
        tabs = emptyList(),
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "keyboard",
        packageName = "com.krillion.keyboard",
        label = "Keyboard",
        tabs = listOf(
            KrillionNavItem("Setup", Icons.Outlined.Tune, Icons.Rounded.Tune),
            KrillionNavItem("Theme", Icons.Outlined.Palette, Icons.Rounded.Palette),
            KrillionNavItem("Typing", Icons.Outlined.Edit, Icons.Outlined.Edit),
            KrillionNavItem("Data", Icons.Outlined.Storage, Icons.Rounded.Storage),
        ),
    ),
    SuitePreviewAppSpec(
        id = "maps",
        packageName = "com.krillion.maps",
        label = "Maps",
        tabs = listOf(
            KrillionNavItem("Map", Icons.Outlined.Map, Icons.Rounded.Map),
            KrillionNavItem("Saved", Icons.Outlined.BookmarkBorder, Icons.Rounded.Bookmark),
            KrillionNavItem("Markers", Icons.Outlined.LocationOn, Icons.Rounded.LocationOn),
        ),
    ),
    SuitePreviewAppSpec(
        id = "messages",
        packageName = "com.krillion.messages",
        label = "Messages",
        tabs = listOf(
            KrillionNavItem("Inbox", Icons.Outlined.ChatBubbleOutline, Icons.Rounded.ChatBubble),
            KrillionNavItem("Wi-Fi", Icons.Outlined.WifiTethering, Icons.Rounded.WifiTethering),
            KrillionNavItem("Scheduled", Icons.Outlined.Schedule, Icons.Rounded.Schedule),
            KrillionNavItem("Spam", Icons.Outlined.Shield, Icons.Rounded.Shield),
        ),
        hasFab = true,
        fabIcon = Icons.Outlined.Edit,
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "music",
        packageName = "com.krillion.music",
        label = "Music",
        tabs = listOf(
            KrillionNavItem("Library", Icons.Outlined.LibraryMusic, Icons.Rounded.LibraryMusic),
            KrillionNavItem("Player", Icons.Outlined.PlayArrow, Icons.Rounded.PlayArrow),
            KrillionNavItem("Tags", Icons.Outlined.Edit, Icons.Outlined.Edit),
            KrillionNavItem("DSP / EQ", Icons.Outlined.Equalizer, Icons.Rounded.Equalizer),
        ),
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "notes",
        packageName = "com.krillion.notes",
        label = "Notes",
        tabs = listOf(
            KrillionNavItem("Notes", Icons.Outlined.Description, Icons.Rounded.Description),
            KrillionNavItem("Folders", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Rounded.MenuBook),
            KrillionNavItem("Graph", Icons.Outlined.AccountTree, Icons.Outlined.AccountTree),
            KrillionNavItem("Trash", Icons.Outlined.DeleteOutline, Icons.Rounded.Delete),
        ),
        hasFab = true,
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "reader",
        packageName = "com.krillion.reader",
        label = "Reader",
        tabs = listOf(
            KrillionNavItem("Library", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Rounded.MenuBook),
            KrillionNavItem("Shelves", Icons.Outlined.Collections, Icons.Rounded.Collections),
            KrillionNavItem("Browse", Icons.Outlined.Public, Icons.Rounded.Public),
            KrillionNavItem("History", Icons.Outlined.History, Icons.Rounded.History),
        ),
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "recorder",
        packageName = "com.krillion.recorder",
        label = "Recorder",
        tabs = listOf(
            KrillionNavItem("Record", Icons.Outlined.PlayArrow, Icons.Rounded.PlayArrow),
            KrillionNavItem("Recordings", Icons.Outlined.LibraryMusic, Icons.Rounded.LibraryMusic),
            KrillionNavItem("Trash", Icons.Outlined.DeleteOutline, Icons.Rounded.Delete),
        ),
    ),
    SuitePreviewAppSpec(
        id = "phone",
        packageName = "com.krillion.phone",
        label = "Phone",
        tabs = listOf(
            KrillionNavItem("Keypad", Icons.Outlined.Dialpad, Icons.Rounded.Dialpad),
            KrillionNavItem("Recents", Icons.Outlined.History, Icons.Rounded.History),
            KrillionNavItem("Contacts", Icons.Outlined.Contacts, Icons.Rounded.Contacts),
            KrillionNavItem("Blocker", Icons.Outlined.Block, Icons.Rounded.Block),
        ),
    ),
    SuitePreviewAppSpec(
        id = "habits",
        packageName = "com.krillion.habits",
        label = "Habits",
        tabs = listOf(
            KrillionNavItem("Today", Icons.Outlined.CheckCircle, Icons.Rounded.CheckCircle),
            KrillionNavItem("Check-in", Icons.Outlined.Favorite, Icons.Rounded.Favorite),
            KrillionNavItem("History", Icons.Outlined.History, Icons.Rounded.History),
            KrillionNavItem("Trends", Icons.Outlined.BarChart, Icons.Rounded.BarChart),
        ),
    ),
    SuitePreviewAppSpec(
        id = "automations",
        packageName = "com.krillion.automations",
        label = "Automations",
        tabs = listOf(
            KrillionNavItem("Routines", Icons.Outlined.Bolt, Icons.Rounded.Bolt),
            KrillionNavItem("Monitor", Icons.Outlined.Sensors, Icons.Rounded.Sensors),
            KrillionNavItem("History", Icons.Outlined.History, Icons.Rounded.History),
        ),
    ),
    SuitePreviewAppSpec(
        id = "systemtools",
        packageName = "com.krillion.systemtools",
        label = "SystemTools",
        tabs = listOf(
            KrillionNavItem("Terminal", Icons.Outlined.Terminal, Icons.Rounded.Terminal),
            KrillionNavItem("Monitor", Icons.Outlined.MonitorHeart, Icons.Rounded.MonitorHeart),
            KrillionNavItem("Hardware", Icons.Outlined.Memory, Icons.Rounded.Memory),
            KrillionNavItem("Diagnostics", Icons.Outlined.BatteryChargingFull, Icons.Rounded.BatteryChargingFull),
            KrillionNavItem("Tools", Icons.Outlined.Memory, Icons.Rounded.Memory),
        ),
    ),
    SuitePreviewAppSpec(
        id = "tasks",
        packageName = "com.krillion.tasks",
        label = "Tasks",
        tabs = listOf(
            KrillionNavItem("Tasks", Icons.Outlined.TaskAlt, Icons.Rounded.TaskAlt),
            KrillionNavItem("Lists", Icons.AutoMirrored.Outlined.List, Icons.AutoMirrored.Rounded.List),
            KrillionNavItem("Completed", Icons.Outlined.CheckCircle, Icons.Rounded.CheckCircle),
        ),
        hasFab = true,
        hasSearchFab = true,
    ),
    SuitePreviewAppSpec(
        id = "weather",
        packageName = "com.krillion.weather",
        label = "Weather",
        tabs = listOf(
            KrillionNavItem("Forecast", Icons.Outlined.Cloud, Icons.Rounded.Cloud),
            KrillionNavItem("Risk Map", Icons.Outlined.Map, Icons.Rounded.Map),
            KrillionNavItem("Locations", Icons.Outlined.LocationOn, Icons.Rounded.LocationOn),
            KrillionNavItem("Layout", Icons.Outlined.Tune, Icons.Rounded.Tune),
        ),
    ),
    SuitePreviewAppSpec(
        id = "vpn",
        packageName = "com.krillion.vpn",
        label = "Connections",
        tabs = listOf(
            KrillionNavItem("VPN", Icons.Outlined.Public, Icons.Rounded.Public),
            KrillionNavItem("Firewall", Icons.Outlined.Shield, Icons.Rounded.Shield),
            KrillionNavItem("Traffic", Icons.Outlined.Dashboard, Icons.Rounded.Dashboard),
        ),
    ),
)

@Composable
internal fun SuiteCompactAppPreviewBody(appSpec: SuitePreviewAppSpec) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val sampleRows = remember(appSpec.id) { sampleItemsForApp(appSpec.id) }
        sampleRows.take(2).forEachIndexed { idx, row ->
            KrillionBundledCard(
                accentStripeColor = if (idx == 0) MaterialTheme.colorScheme.primary else null,
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KrillionIconBadge(
                        icon = row.icon,
                        tint = if (idx == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 36.dp,
                        iconSize = 18.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = row.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = row.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    KrillionBadge(
                        text = row.badge,
                        highlighted = idx == 0,
                        showDot = true,
                    )
                }
            }
        }
    }
}

/**
 * Dialog em tela cheia exibindo uma simulação realista e interativa de qualquer um dos 20 apps Krillion
 * com o tema, estilo de card, dock e ordem de abas sendo editados em tempo real.
 */
@Composable
internal fun SuiteFullScreenPreviewDialog(
    appSpec: SuitePreviewAppSpec,
    allApps: List<SuitePreviewAppSpec>,
    editingDark: Boolean,
    appearance: KrillionSuiteAppearance,
    onSelectApp: (SuitePreviewAppSpec) -> Unit,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember(appSpec.id) { mutableIntStateOf(0) }
    val previewTransitionState = rememberThemeWaterTransitionState(isDarkTheme = editingDark) { }
    val resolvedAppearance = remember(appearance, appSpec.packageName) {
        appearance.resolveForPackage(appSpec.packageName)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        KrillionTheme(
            isDarkTheme = editingDark,
            dynamicColor = false,
            applySystemBars = false,
            suiteAppearance = resolvedAppearance,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                // Barra flutuante de controle do preview (permite trocar de app, tema e fechar)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KrillionDropdownSelector(
                                items = allApps,
                                selectedItem = appSpec,
                                itemLabel = { it.label },
                                onSelect = onSelectApp,
                                prefixLabel = appString(R.string.appearance_preview_app_label),
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = onToggleTheme,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (editingDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = onDismiss,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = appString(R.string.appearance_preview_close),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                // Tela completa simulada do app selecionado
                Scaffold(
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        if (appSpec.id != "camera" && appSpec.id != "launcher") {
                            val headerTitle = if (appSpec.tabs.isNotEmpty()) {
                                appSpec.tabs[selectedTab.coerceIn(0, appSpec.tabs.lastIndex)].label
                            } else {
                                appSpec.label
                            }
                            KrillionTopAppBar(
                                title = headerTitle,
                                showSettingsScreen = false,
                                themeTransitionState = previewTransitionState,
                                onOpenSettings = {},
                                onBackFromSettings = {},
                                actions = {
                                    IconButton(onClick = {}, modifier = Modifier.size(38.dp)) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = appString(DesignR.string.krillion_cd_refresh), modifier = Modifier.size(20.dp))
                                    }
                                },
                            )
                        }
                    },
                    bottomBar = {
                        if (appSpec.tabs.isNotEmpty()) {
                            KrillionGlideNavigationBar(
                                items = appSpec.tabs,
                                selectedIndex = selectedTab.coerceIn(0, appSpec.tabs.lastIndex),
                                onSelect = { selectedTab = it },
                                packageNameOverride = appSpec.packageName,
                                applyNavigationBarsPadding = false,
                            )
                        }
                    },
                    floatingActionButton = {
                        if (appSpec.hasFab || appSpec.hasSearchFab) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (appSpec.hasSearchFab) {
                                    KrillionExpandableSearchFab(
                                        expanded = false,
                                        query = "",
                                        placeholder = "Search",
                                        onExpandedChange = {},
                                        onQueryChange = {},
                                    )
                                }
                                if (appSpec.hasFab) {
                                    KrillionPrimaryFab(
                                        icon = appSpec.fabIcon,
                                        contentDescription = appSpec.label,
                                        onClick = {},
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalKrillionDockBottomPadding provides innerPadding.calculateBottomPadding(),
                    ) {
                        FullPreviewContent(
                            appSpec = appSpec,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding.withoutBottom()),
                        )
                    }
                }
            }
        }
    }
}

private data class SamplePreviewRow(
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
)

private fun sampleItemsForApp(id: String): List<SamplePreviewRow> = when (id) {
    "manager" -> listOf(
        SamplePreviewRow("App Freezer", "Freeze background apps cleanly", "v0.2.5", Icons.Outlined.AcUnit),
        SamplePreviewRow("Notes", "Rich markdown, checklists and graph", "v0.2.5", Icons.Outlined.Description),
        SamplePreviewRow("Tasks", "Priorities, subtasks and reminders", "v0.2.5", Icons.Outlined.TaskAlt),
        SamplePreviewRow("Weather", "Forecast via Open-Meteo", "v0.2.5", Icons.Outlined.Cloud),
    )
    "freezer" -> listOf(
        SamplePreviewRow("Social App", "com.example.social", "Active", Icons.Outlined.AcUnit),
        SamplePreviewRow("Shopping App", "com.example.shop", "Frozen", Icons.Outlined.AcUnit),
        SamplePreviewRow("Maps Helper", "com.example.maps", "Active", Icons.Outlined.AcUnit),
    )
    "appmanager" -> listOf(
        SamplePreviewRow("System Browser", "com.android.browser • 42 MB", "Recommended", Icons.Outlined.Apps),
        SamplePreviewRow("Feedback Tool", "com.google.feedback • 6.4 MB", "Safe", Icons.Outlined.CleaningServices),
        SamplePreviewRow("Print Spooler", "com.android.print • 1.8 MB", "System", Icons.Outlined.Shield),
    )
    "files" -> listOf(
        SamplePreviewRow("Documents", "Folder • 12 items", "Local", Icons.Outlined.Folder),
        SamplePreviewRow("Vacation.jpg", "Image • 3.8 MB", "JPG", Icons.Outlined.Image),
        SamplePreviewRow("Podcast.mp3", "Audio • 18.2 MB", "MP3", Icons.Outlined.AudioFile),
        SamplePreviewRow("Clip.mp4", "Video • 64.5 MB", "MP4", Icons.Outlined.VideoFile),
    )
    "email" -> listOf(
        SamplePreviewRow("Weekly Digest", "No tracking pixels found", "Clean", Icons.Outlined.Email),
        SamplePreviewRow("Project Update", "2 trackers blocked locally", "2 blocked", Icons.Outlined.Shield),
        SamplePreviewRow("Invoice PDF", "Attachment ready offline", "PDF", Icons.Outlined.Description),
    )
    "messages" -> listOf(
        SamplePreviewRow("Bank Alert", "Your code is 482910", "OTP", Icons.Outlined.Lock),
        SamplePreviewRow("Lucas", "See you at 19:30 today!", "Pinned", Icons.Outlined.ChatBubbleOutline),
        SamplePreviewRow("Delivery", "Package arrives tomorrow", "New", Icons.Outlined.ChatBubbleOutline),
    )
    "tasks" -> listOf(
        SamplePreviewRow("Finish design review", "Due today • 2 subtasks", "Urgent", Icons.Outlined.TaskAlt),
        SamplePreviewRow("Buy coffee beans", "Groceries list", "Medium", Icons.Outlined.CheckCircle),
        SamplePreviewRow("Clean downloads folder", "Weekly recurring task", "Low", Icons.Outlined.Event),
    )
    "notes" -> listOf(
        SamplePreviewRow("Project Roadmap", "Live preview of your theme palette", "Pinned", Icons.Outlined.Description),
        SamplePreviewRow("Reading Notes", "3 backlinks in Knowledge Graph", "#books", Icons.AutoMirrored.Outlined.MenuBook),
        SamplePreviewRow("Daily Checklist", "2/4 items completed", "List", Icons.Outlined.CheckCircle),
    )
    "music" -> listOf(
        SamplePreviewRow("Midnight Waves", "FLAC • 24-bit / 96 kHz", "Hi-Res", Icons.Outlined.LibraryMusic),
        SamplePreviewRow("Amber Horizon", "MP3 • 320 kbps", "3:42", Icons.Outlined.AudioFile),
        SamplePreviewRow("Studio Pulse", "OPUS • 160 kbps", "4:15", Icons.Outlined.Equalizer),
    )
    "gallery" -> listOf(
        SamplePreviewRow("Camera", "148 photos • 12 videos", "Album", Icons.Outlined.PhotoLibrary),
        SamplePreviewRow("Downloads", "34 items", "Album", Icons.Outlined.Collections),
    )
    "cleaner" -> listOf(
        SamplePreviewRow("CorpseFinder", "Residual app folders", "124 MB", Icons.Outlined.DeleteOutline),
        SamplePreviewRow("SystemCleaner", "Temporary logs and cache", "380 MB", Icons.Outlined.CleaningServices),
        SamplePreviewRow("Duplicates", "18 duplicate files", "96 MB", Icons.Outlined.FileCopy),
    )
    "clock" -> listOf(
        SamplePreviewRow("07:00", "Weekdays • Morning alarm", "Active", Icons.Outlined.Alarm),
        SamplePreviewRow("UTC", "London / Greenwich", "22:30", Icons.Outlined.Schedule),
        SamplePreviewRow("Tokyo", "UTC+9", "07:30", Icons.Outlined.Schedule),
    )
    "calendar" -> listOf(
        SamplePreviewRow("Design Sync", "10:00 - 11:00 • Work", "Today", Icons.Outlined.Event),
        SamplePreviewRow("Gym Session", "18:30 - 19:30 • Health", "Repeat", Icons.Outlined.CalendarMonth),
    )
    "habits" -> listOf(SamplePreviewRow("Morning walk", "08:00", "Mon", Icons.Outlined.CheckCircle))
    "automations" -> listOf(SamplePreviewRow("Morning walk", "08:00", "Mon", Icons.Outlined.Bolt))
    "systemtools" -> listOf(SamplePreviewRow("ADB shell", "uid=2000(shell)", "Shizuku", Icons.Outlined.Terminal))
    "sysinfo" -> listOf(
        SamplePreviewRow("Android 16 (API 36)", "Security patch 2025-07-05", "64-bit", Icons.Outlined.Memory),
        SamplePreviewRow("Battery Health", "Good • 32 C • 88%", "Charging", Icons.Outlined.BatteryChargingFull),
        SamplePreviewRow("Sensors", "24 hardware sensors active", "Live", Icons.Outlined.Sensors),
    )
    "weather" -> listOf(
        SamplePreviewRow("São Paulo, Brazil", "Feels like 29 C • Humidity 68%", "26 C", Icons.Outlined.WbSunny),
        SamplePreviewRow("Next 24 Hours", "Partly cloudy with evening breeze", "10% rain", Icons.Outlined.Cloud),
    )
    "vpn" -> listOf(
        SamplePreviewRow("WireGuard Tunnel", "CH-Secure • 185.159.157.10", "Protected", Icons.Outlined.Shield),
        SamplePreviewRow("Traffic", "wlan0 • 2.4 MB/s", "Active", Icons.Outlined.Block),
    )
    else -> listOf(
        SamplePreviewRow("Sample Card", "Live theme and layout preview", "Active", Icons.Outlined.Palette),
        SamplePreviewRow("Secondary Item", "Synced across all Krillion apps", "Ready", Icons.Outlined.CheckCircle),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullPreviewContent(
    appSpec: SuitePreviewAppSpec,
    modifier: Modifier = Modifier,
) {
    val sem = LocalKrillionSemanticColors.current
    when (appSpec.id) {
        "calculator" -> {
            Column(
                modifier = modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KrillionBundledCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "128 × 4",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "512",
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                        )
                    }
                }
                val keyRows = listOf(
                    listOf("C", "BACKSPACE", "%", "÷"),
                    listOf("7", "8", "9", "×"),
                    listOf("4", "5", "6", "−"),
                    listOf("1", "2", "3", "+"),
                    listOf("0", ".", "="),
                )
                keyRows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { k ->
                            val isEq = k == "="
                            val isOp = k in setOf("%", "÷", "×", "−", "+")
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isEq -> MaterialTheme.colorScheme.primary
                                    isOp -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = if (isEq) null else BorderStroke(
                                    1.dp,
                                    if (isOp) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(if (k == "0") 2f else 1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (k == "BACKSPACE") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        Text(
                                            text = k,
                                            fontSize = 20.sp,
                                            fontWeight = if (isEq || isOp) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                isEq -> MaterialTheme.colorScheme.onPrimary
                                                isOp -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        "phone" -> {
            Column(
                modifier = modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spacer(modifier = Modifier.weight(1f))
                KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                    Text(
                        text = "+55 11 99999-0000",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                val rows = listOf(
                    listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                    listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                    listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
                    listOf("*" to "", "0" to "+", "#" to ""),
                )
                rows.forEach { r ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        r.forEach { (d, sub) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(d, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                    Text(sub.ifBlank { " " }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = {},
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Icon(Icons.Outlined.Call, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Call", fontWeight = FontWeight.Bold)
                }
            }
        }

        "weather" -> {
            LazyColumn(
                modifier = modifier,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF1D8FE1), Color(0xFF0E7490)),
                                        ),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WbSunny,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(64.dp),
                                )
                            }
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("São Paulo, Brazil", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                Text("26°C", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                                Text("Feels like 29°C • H 31° • L 20°", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                item {
                    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                        KrillionSectionHeader(title = "Next 24 Hours", modifier = Modifier.padding(horizontal = 0.dp))
                        Text("Partly cloudy • Low rain probability", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        "camera" -> {
            Box(
                modifier = modifier
                    .background(Color.Black)
                    .padding(20.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Text("Grid", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                        Text("HDR", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                        Text("4:3", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                    }
                }
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(72.dp).align(Alignment.Center),
                )
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.BottomCenter)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }

        "launcher" -> {
            Column(
                modifier = modifier.padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("19:45", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(Icons.Outlined.Description, Icons.Outlined.TaskAlt, Icons.Outlined.Folder, Icons.Outlined.Cloud).forEach { ic ->
                        KrillionIconBadge(icon = ic, size = 56.dp, iconSize = 26.dp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        listOf(Icons.Outlined.Call, Icons.Outlined.ChatBubbleOutline, Icons.Outlined.CameraAlt, Icons.Outlined.Settings).forEach { ic ->
                            KrillionIconBadge(icon = ic, size = 44.dp, iconSize = 22.dp)
                        }
                    }
                }
            }
        }

        else -> {
            val rows = remember(appSpec.id) { sampleItemsForApp(appSpec.id) }
            LazyColumn(
                modifier = modifier,
                contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 120.dp)),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    KrillionSectionHeader(
                        title = appSpec.label,
                        trailingBadge = "${rows.size} items",
                        modifier = Modifier.padding(horizontal = 0.dp),
                    )
                }
                items(rows.size, key = { "${appSpec.id}_$it" }) { idx ->
                    val row = rows[idx]
                    val stripe = when (idx % 3) {
                        0 -> MaterialTheme.colorScheme.primary
                        1 -> sem.info
                        else -> null
                    }
                    KrillionBundledCard(
                        accentStripeColor = stripe,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KrillionIconBadge(
                                icon = row.icon,
                                tint = stripe ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 40.dp,
                                iconSize = 20.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = row.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = row.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (appSpec.id == "freezer") {
                                val frozen = row.badge.equals("Frozen", ignoreCase = true)
                                val tint = if (frozen) sem.info else MaterialTheme.colorScheme.primary
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = tint.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.AcUnit, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                                    }
                                }
                            } else {
                                KrillionBadge(
                                    text = row.badge,
                                    accentColor = if (idx == 0) MaterialTheme.colorScheme.primary else if (idx == 1) sem.info else null,
                                    showDot = true,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
