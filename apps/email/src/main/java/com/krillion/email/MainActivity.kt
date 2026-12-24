package com.krillion.email

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.email.data.EmailRepository
import com.krillion.email.model.MailFolder

/**
 * Activity principal do Krillion Email com IMAP/SMTP direto, escudo contra rastreadores e filtros editáveis.
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { EmailRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(EmailTab.INBOX) }
        var selectedFolder by rememberSaveable { mutableStateOf(MailFolder.INBOX) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var openMessageId by rememberSaveable { mutableStateOf<String?>(null) }
        var showComposeDialog by rememberSaveable { mutableStateOf(false) }
        var replyDraftTo by rememberSaveable { mutableStateOf("") }
        var replyDraftSubject by rememberSaveable { mutableStateOf("") }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        hostContent {
            EmailApp(
                appState = appState,
                repository = repository,
                database = db,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedFolder = selectedFolder,
                onSelectFolder = { selectedFolder = it },
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                openMessageId = openMessageId,
                onOpenMessage = { openMessageId = it },
                showComposeDialog = showComposeDialog,
                replyDraftTo = replyDraftTo,
                replyDraftSubject = replyDraftSubject,
                onStartCompose = { to, subject ->
                    replyDraftTo = to
                    replyDraftSubject = subject
                    showComposeDialog = true
                },
                onCloseCompose = { showComposeDialog = false },
                showSettingsScreen = showSettingsScreen,
                onToggleSettings = { showSettingsScreen = it },
            )
        }
    }
}
