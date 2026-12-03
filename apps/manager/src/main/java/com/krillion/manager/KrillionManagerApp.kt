package com.krillion.manager

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.common.AppLanguage
import com.krillion.core.common.ThemePreferences
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionPreferenceRow
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.ThemeToggleIconButton
import com.krillion.core.designsystem.theme.ThemeWaterTransitionState
import com.krillion.manager.data.GitHubRelease
import com.krillion.manager.data.InstalledAppInfo
import com.krillion.manager.data.InstalledAppsInspector
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.data.UpdateError
import com.krillion.manager.model.AppCategory
import com.krillion.manager.model.KrillionAppCatalog
import com.krillion.manager.model.KrillionAppSpec
import kotlinx.coroutines.launch

enum class ManagerTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    APPS(
        labelRes = R.string.tab_apps,
        selectedIcon = Icons.Rounded.Apps,
        unselectedIcon = Icons.Outlined.Apps,
    ),
    UPDATES(
        labelRes = R.string.tab_updates,
        selectedIcon = Icons.Rounded.SystemUpdate,
        unselectedIcon = Icons.Outlined.SystemUpdate,
    ),
    SETTINGS(
        labelRes = R.string.tab_settings,
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings,
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KrillionManagerApp(
    waterState: ThemeWaterTransitionState,
    themePreferences: ThemePreferences,
    githubRepo: String,
    selectedTab: ManagerTab,
    onSelectTab: (ManagerTab) -> Unit,
    selectedCategory: AppCategory,
    onSelectCategory: (AppCategory) -> Unit,
    selectedAppId: String?,
    onSelectAppId: (String?) -> Unit,
    showRepoDialog: Boolean,
    onShowRepoDialog: (Boolean) -> Unit,
    showLanguageDialog: Boolean,
    onShowLanguageDialog: (Boolean) -> Unit,
    installedMap: Map<String, InstalledAppInfo>,
    updateResult: UpdateCheckResult,
    onRefreshInstalled: () -> Unit,
    onCheckUpdates: () -> Unit,
    onSaveGithubRepo: (String) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    fun showMessage(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val selectedApp = remember(selectedAppId) {
        KrillionAppCatalog.allApps.find { it.id == selectedAppId }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                    title = {
                        Text(
                            text = when (selectedTab) {
                                ManagerTab.APPS -> appString(R.string.app_name)
                                ManagerTab.UPDATES -> appString(R.string.tab_updates)
                                ManagerTab.SETTINGS -> appString(R.string.tab_settings)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        ThemeToggleIconButton(
                            state = waterState,
                            switchToLightDescription = appString(R.string.cd_switch_to_light),
                            switchToDarkDescription = appString(R.string.cd_switch_to_dark),
                        )
                        IconButton(
                            onClick = {
                                onRefreshInstalled()
                                showMessage(appResources.getString(R.string.msg_apps_refreshed))
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = appString(R.string.cd_refresh_apps),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                ManagerTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val tabLabel = appString(tab.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tabLabel,
                            )
                        },
                        label = { Text(tabLabel) },
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        when (selectedTab) {
            ManagerTab.APPS -> AppsCatalogScreen(
                installedMap = installedMap,
                selectedCategory = selectedCategory,
                onSelectCategory = onSelectCategory,
                onAppClick = { onSelectAppId(it.id) },
                modifier = Modifier.padding(innerPadding),
            )

            ManagerTab.UPDATES -> UpdatesScreen(
                githubRepo = githubRepo,
                updateResult = updateResult,
                onCheckUpdates = onCheckUpdates,
                onConfigureRepo = { onShowRepoDialog(true) },
                onOpenUrl = { url ->
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            },
                        )
                    }.onFailure {
                        showMessage(appResources.getString(R.string.msg_cannot_open_browser))
                    }
                },
                modifier = Modifier.padding(innerPadding),
            )

            ManagerTab.SETTINGS -> SettingsScreen(
                themePreferences = themePreferences,
                githubRepo = githubRepo,
                onDynamicColorChange = onDynamicColorChange,
                onEditLanguage = { onShowLanguageDialog(true) },
                onEditGithubRepo = { onShowRepoDialog(true) },
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (selectedApp != null) {
        val info = installedMap[selectedApp.packageName] ?: InstalledAppInfo(installed = false)
        AppDetailsSheet(
            app = selectedApp,
            info = info,
            onDismiss = { onSelectAppId(null) },
            onOpenApp = {
                if (!InstalledAppsInspector.openApp(context, selectedApp.packageName)) {
                    showMessage(appResources.getString(R.string.msg_cannot_open_app))
                }
            },
            onOpenSystemSettings = {
                InstalledAppsInspector.openAppSystemSettings(context, selectedApp.packageName)
            },
        )
    }

    if (showRepoDialog) {
        GitHubRepoDialog(
            currentRepo = githubRepo,
            onDismiss = { onShowRepoDialog(false) },
            onSave = { newRepo ->
                onSaveGithubRepo(newRepo)
                onShowRepoDialog(false)
                showMessage(
                    if (newRepo.isBlank()) {
                        appResources.getString(R.string.msg_repo_removed)
                    } else {
                        appResources.getString(R.string.msg_repo_saved, newRepo)
                    },
                )
            },
        )
    }

    if (showLanguageDialog) {
        LanguageDialog(
            currentLanguage = themePreferences.language,
            onDismiss = { onShowLanguageDialog(false) },
            onSelectLanguage = { lang ->
                onLanguageChange(lang)
                onShowLanguageDialog(false)
            },
        )
    }
}

@Composable
private fun AppsCatalogScreen(
    installedMap: Map<String, InstalledAppInfo>,
    selectedCategory: AppCategory,
    onSelectCategory: (AppCategory) -> Unit,
    onAppClick: (KrillionAppSpec) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allApps = KrillionAppCatalog.allApps
    val installedCount = installedMap.values.count { it.installed }
    val filteredApps = remember(selectedCategory) {
        if (selectedCategory == AppCategory.ALL) {
            allApps
        } else {
            allApps.filter { it.category == selectedCategory }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "summary_card") {
            ManagerSummaryCard(
                installedCount = installedCount,
                totalCount = allApps.size,
            )
        }

        item(key = "category_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppCategory.entries.forEach { category ->
                    FilterChip(
                        selected = category == selectedCategory,
                        onClick = { onSelectCategory(category) },
                        label = { Text(appString(category.labelRes)) },
                    )
                }
            }
        }

        items(items = filteredApps, key = { it.id }) { app ->
            val info = installedMap[app.packageName] ?: InstalledAppInfo(installed = false)
            AppCatalogCard(
                app = app,
                info = info,
                onClick = { onAppClick(app) },
            )
        }
    }
}

@Composable
private fun ManagerSummaryCard(
    installedCount: Int,
    totalCount: Int,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_krillion_logo),
                        contentDescription = appString(R.string.cd_krillion_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.summary_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = appString(R.string.summary_installed_count, installedCount, totalCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppCatalogCard(
    app: KrillionAppSpec,
    info: InstalledAppInfo,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (info.installed) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = app.icon,
                    contentDescription = null,
                    tint = if (info.installed) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(10.dp),
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = appString(app.nameRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (info.installed) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ) {
                        Text(
                            text = if (info.installed) {
                                "v${info.versionName ?: "?"}"
                            } else {
                                appString(R.string.status_not_installed)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (info.installed) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = appString(app.descriptionRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AppDetailsSheet(
    app: KrillionAppSpec,
    info: InstalledAppInfo,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(52.dp),
                ) {
                    Icon(
                        imageVector = app.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(app.nameRes),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = appString(app.descriptionRes),
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfoBadge(appString(R.string.badge_category, appString(app.category.labelRes)))
                InfoBadge(
                    if (info.installed) {
                        appString(
                            R.string.badge_installed_version,
                            info.versionName ?: "?",
                            info.versionCode ?: 0L,
                        )
                    } else {
                        appString(R.string.badge_status_not_installed)
                    },
                )
                InfoBadge(
                    appString(
                        if (app.requiresNetwork) {
                            R.string.badge_optional_network
                        } else {
                            R.string.badge_offline
                        },
                    ),
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            if (info.installed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (info.isLaunchable) {
                        Button(
                            onClick = onOpenApp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(appString(R.string.btn_open_app))
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSystemSettings,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(appString(R.string.btn_android_details))
                    }
                }
            } else {
                Text(
                    text = appString(R.string.msg_not_built_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun InfoBadge(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun UpdatesScreen(
    githubRepo: String,
    updateResult: UpdateCheckResult,
    onCheckUpdates: () -> Unit,
    onConfigureRepo: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = appString(R.string.updates_repo_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (githubRepo.isBlank()) {
                        appString(R.string.updates_repo_not_set)
                    } else {
                        githubRepo
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onCheckUpdates,
                        enabled = updateResult !is UpdateCheckResult.Loading,
                    ) {
                        Text(appString(R.string.btn_check_now))
                    }
                    OutlinedButton(onClick = onConfigureRepo) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(appString(R.string.btn_configure))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (updateResult) {
            UpdateCheckResult.Idle -> {
                KrillionEmptyState(
                    icon = Icons.Outlined.SystemUpdate,
                    title = appString(R.string.updates_ready_title),
                    subtitle = appString(R.string.updates_ready_subtitle, githubRepo),
                    actionLabel = appString(R.string.btn_check_now),
                    onAction = onCheckUpdates,
                )
            }

            UpdateCheckResult.RepoNotConfigured -> {
                KrillionEmptyState(
                    icon = Icons.Outlined.CloudOff,
                    title = appString(R.string.updates_no_repo_title),
                    subtitle = appString(R.string.updates_no_repo_subtitle),
                    actionLabel = appString(R.string.btn_set_repository),
                    onAction = onConfigureRepo,
                )
            }

            UpdateCheckResult.Loading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = appString(R.string.updates_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            is UpdateCheckResult.Error -> {
                val message = when (val err = updateResult.error) {
                    UpdateError.InvalidFormat -> appString(R.string.err_repo_invalid)
                    is UpdateError.NotFound -> appString(R.string.err_repo_not_found, err.repoSlug)
                    is UpdateError.HttpError -> appString(R.string.err_github_http, err.code)
                    is UpdateError.NetworkError -> appString(
                        R.string.err_github_network,
                        err.detail ?: appString(R.string.err_unknown),
                    )
                }
                KrillionEmptyState(
                    icon = Icons.Outlined.CloudOff,
                    title = appString(R.string.updates_error_title),
                    subtitle = message,
                    actionLabel = appString(R.string.btn_try_again),
                    onAction = onCheckUpdates,
                )
            }

            is UpdateCheckResult.Success -> {
                if (updateResult.releases.isEmpty()) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.SystemUpdate,
                        title = appString(R.string.updates_empty_title),
                        subtitle = appString(R.string.updates_empty_subtitle, githubRepo),
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(items = updateResult.releases, key = { it.tagName }) { release ->
                            ReleaseCard(
                                release = release,
                                onOpenUrl = onOpenUrl,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseCard(
    release: GitHubRelease,
    onOpenUrl: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = release.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = release.tagName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (release.publishedAt.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = appString(R.string.updates_published_on, release.publishedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (release.apkAssets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                release.apkAssets.forEach { asset ->
                    TextButton(
                        onClick = { onOpenUrl(asset.downloadUrl) },
                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(asset.name)
                    }
                }
            } else if (release.htmlUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { onOpenUrl(release.htmlUrl) },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(appString(R.string.btn_view_release_github))
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    themePreferences: ThemePreferences,
    githubRepo: String,
    onDynamicColorChange: (Boolean) -> Unit,
    onEditLanguage: () -> Unit,
    onEditGithubRepo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        KrillionSectionHeader(title = appString(R.string.section_appearance))

        KrillionSwitchRow(
            title = appString(R.string.pref_dynamic_color_title),
            subtitle = appString(
                if (supportsDynamicColor) {
                    R.string.pref_dynamic_color_on_sub
                } else {
                    R.string.pref_dynamic_color_off_sub
                },
            ),
            icon = Icons.Outlined.Palette,
            checked = themePreferences.dynamicColor && supportsDynamicColor,
            onCheckedChange = onDynamicColorChange,
            enabled = supportsDynamicColor,
        )

        KrillionPreferenceRow(
            title = appString(R.string.pref_language_title),
            subtitle = themePreferences.language.displayName,
            icon = Icons.Outlined.Language,
            onClick = onEditLanguage,
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        KrillionSectionHeader(title = appString(R.string.section_updates))

        KrillionPreferenceRow(
            title = appString(R.string.pref_github_repo_title),
            subtitle = githubRepo.ifBlank { appString(R.string.pref_github_repo_unset) },
            icon = Icons.Outlined.SystemUpdate,
            onClick = onEditGithubRepo,
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        KrillionSectionHeader(title = appString(R.string.section_about))

        KrillionPreferenceRow(
            title = appString(R.string.pref_version_title),
            subtitle = BuildConfig.VERSION_NAME,
            icon = Icons.Outlined.Info,
            onClick = {},
        )

        KrillionPreferenceRow(
            title = appString(R.string.pref_license_title),
            subtitle = appString(R.string.pref_license_sub),
            icon = Icons.Outlined.Description,
            onClick = {},
        )

        KrillionPreferenceRow(
            title = appString(R.string.pref_privacy_title),
            subtitle = appString(R.string.pref_privacy_sub),
            icon = Icons.Outlined.Lock,
            onClick = {},
        )
    }
}

@Composable
private fun GitHubRepoDialog(
    currentRepo: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(currentRepo) { mutableStateOf(currentRepo) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_repo_title)) },
        text = {
            Column {
                Text(
                    text = appString(R.string.dialog_repo_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(appString(R.string.dialog_repo_label)) },
                    placeholder = { Text(appString(R.string.dialog_repo_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text.trim()) }) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.btn_cancel))
            }
        },
    )
}

@Composable
private fun LanguageDialog(
    currentLanguage: AppLanguage,
    onDismiss: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_language_title)) },
        text = {
            Column {
                AppLanguage.entries.forEach { language ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                role = Role.RadioButton,
                                onClick = { onSelectLanguage(language) },
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = language == currentLanguage,
                            onClick = null,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = language.displayName,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.btn_cancel))
            }
        },
    )
}
