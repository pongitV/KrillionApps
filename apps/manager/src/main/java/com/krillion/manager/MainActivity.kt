package com.krillion.manager

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.manager.data.DEFAULT_GITHUB_REPO
import com.krillion.manager.data.GitHubUpdateChecker
import com.krillion.manager.data.InstalledAppsInspector
import com.krillion.manager.data.ManagerPreferencesRepository
import com.krillion.manager.data.UpdateCheckResult
import com.krillion.manager.model.AppCategory
import com.krillion.manager.model.KrillionAppCatalog
import kotlinx.coroutines.launch

open class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val managerRepository = remember { ManagerPreferencesRepository(applicationContext) }
        val githubRepo by managerRepository.githubRepo
            .collectAsStateWithLifecycle(initialValue = DEFAULT_GITHUB_REPO)
        val coroutineScope = rememberCoroutineScope()

        // UI state hoisted above hostContent so both water-transition layers stay synced
        var selectedTab by rememberSaveable { mutableStateOf(ManagerTab.APPS) }
        var selectedCategory by rememberSaveable { mutableStateOf(AppCategory.ALL) }
        var selectedAppId by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var showRepoDialog by rememberSaveable { mutableStateOf(false) }

        var installedMap by remember {
            mutableStateOf(
                InstalledAppsInspector.inspectAll(applicationContext, KrillionAppCatalog.allApps),
            )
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

        hostContent {
            KrillionManagerApp(
                appState = appState,
                githubRepo = githubRepo,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                selectedAppId = selectedAppId,
                onSelectAppId = { selectedAppId = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                showRepoDialog = showRepoDialog,
                onShowRepoDialog = { showRepoDialog = it },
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
            )
        }
    }
}

class LauncherDark : MainActivity()

class LauncherLight : MainActivity()
