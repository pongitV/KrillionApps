package com.krillion.manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.ThemeMode
import com.krillion.core.common.ThemePreferences
import com.krillion.core.common.ThemePreferencesRepository
import com.krillion.core.designsystem.locale.ProvideAppLanguage
import com.krillion.core.designsystem.theme.KrillionWaterThemeHost
import com.krillion.core.designsystem.theme.rememberThemeWaterTransitionState
import com.krillion.manager.data.DEFAULT_GITHUB_REPO
import com.krillion.manager.data.GitHubUpdateChecker
import com.krillion.manager.data.InstalledAppsInspector
import com.krillion.manager.data.ManagerPreferencesRepository
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.model.AppCategory
import com.krillion.manager.model.KrillionAppCatalog
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeRepository = remember { ThemePreferencesRepository(applicationContext) }
            val managerRepository = remember { ManagerPreferencesRepository(applicationContext) }

            val themePreferences by themeRepository.themePreferences
                .collectAsStateWithLifecycle(initialValue = ThemePreferences())
            val githubRepo by managerRepository.githubRepo
                .collectAsStateWithLifecycle(initialValue = DEFAULT_GITHUB_REPO)

            val coroutineScope = rememberCoroutineScope()

            val waterState = rememberThemeWaterTransitionState(
                isDarkTheme = themePreferences.themeMode == ThemeMode.DARK,
                onThemeCommitted = { isDark ->
                    coroutineScope.launch {
                        themeRepository.setThemeMode(if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                    }
                },
            )

            // UI state hoisted above KrillionWaterThemeHost so both transition layers stay synced
            var selectedTab by rememberSaveable { mutableStateOf(ManagerTab.APPS) }
            var selectedCategory by rememberSaveable { mutableStateOf(AppCategory.ALL) }
            var selectedAppId by rememberSaveable { mutableStateOf<String?>(null) }
            var showRepoDialog by rememberSaveable { mutableStateOf(false) }
            var showLanguageDialog by rememberSaveable { mutableStateOf(false) }

            var installedMap by remember {
                mutableStateOf(InstalledAppsInspector.inspectAll(applicationContext, KrillionAppCatalog.allApps))
            }
            var updateResult by remember {
                mutableStateOf<UpdateCheckResult>(
                    if (githubRepo.isBlank()) UpdateCheckResult.RepoNotConfigured else UpdateCheckResult.Idle,
                )
            }

            fun refreshInstalled() {
                installedMap = InstalledAppsInspector.inspectAll(
                    applicationContext,
                    KrillionAppCatalog.allApps,
                )
            }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                refreshInstalled()
            }

            fun triggerUpdateCheck(repoOverride: String = githubRepo) {
                if (repoOverride.isBlank()) {
                    updateResult = UpdateCheckResult.RepoNotConfigured
                    return
                }
                updateResult = UpdateCheckResult.Loading
                coroutineScope.launch {
                    updateResult = GitHubUpdateChecker.checkReleases(repoOverride)
                }
            }

            ProvideAppLanguage(language = themePreferences.language) {
                KrillionWaterThemeHost(
                    state = waterState,
                    dynamicColor = themePreferences.dynamicColor,
                ) {
                    KrillionManagerApp(
                        waterState = waterState,
                        themePreferences = themePreferences,
                        githubRepo = githubRepo,
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        selectedCategory = selectedCategory,
                        onSelectCategory = { selectedCategory = it },
                        selectedAppId = selectedAppId,
                        onSelectAppId = { selectedAppId = it },
                        showRepoDialog = showRepoDialog,
                        onShowRepoDialog = { showRepoDialog = it },
                        showLanguageDialog = showLanguageDialog,
                        onShowLanguageDialog = { showLanguageDialog = it },
                        installedMap = installedMap,
                        updateResult = updateResult,
                        onRefreshInstalled = ::refreshInstalled,
                        onCheckUpdates = {
                            selectedTab = ManagerTab.UPDATES
                            triggerUpdateCheck()
                        },
                        onSaveGithubRepo = { newRepo ->
                            coroutineScope.launch {
                                managerRepository.setGithubRepo(newRepo)
                                updateResult = if (newRepo.isBlank()) {
                                    UpdateCheckResult.RepoNotConfigured
                                } else {
                                    UpdateCheckResult.Idle
                                }
                            }
                        },
                        onDynamicColorChange = { enabled ->
                            coroutineScope.launch { themeRepository.setDynamicColor(enabled) }
                        },
                        onLanguageChange = { lang ->
                            coroutineScope.launch { themeRepository.setLanguage(lang) }
                        },
                    )
                }
            }
        }
    }
}
