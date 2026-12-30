package com.krillion.email

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.email.data.EmailRepository
import com.krillion.email.data.EmailSyncScheduler
import com.krillion.email.model.MailFolder

/**
 * Activity principal do Krillion Email com Hub de Contas, IMAP/SMTP direto, anti-spam e escudo de privacidade.
 */
class MainActivity : KrillionActivity() {
    private var incomingTo by mutableStateOf<String?>(null)
    private var incomingSubject by mutableStateOf<String?>(null)
    private var incomingBody by mutableStateOf<String?>(null)
    private var openComposeRequested by mutableStateOf(false)
    private var incomingAccountScope by mutableStateOf<String?>(null)
    private var incomingOpenMessageId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        handleMailIntent(intent)
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleMailIntent(intent)
    }

    private fun handleMailIntent(intent: Intent?) {
        if (intent == null) return
        intent.getStringExtra(EXTRA_ACCOUNT_ID)?.takeIf { it.isNotBlank() }?.let { accId ->
            incomingAccountScope = accId
        }
        intent.getStringExtra(EXTRA_MESSAGE_ID)?.takeIf { it.isNotBlank() }?.let { msgId ->
            incomingOpenMessageId = msgId
        }
        val action = intent.action ?: return
        if (action == Intent.ACTION_SENDTO || action == Intent.ACTION_VIEW) {
            val data: Uri = intent.data ?: return
            if (!data.scheme.equals("mailto", ignoreCase = true)) return
            val schemePart = data.schemeSpecificPart.orEmpty()
            val toPart = schemePart.substringBefore('?').trim()
            val query = schemePart.substringAfter('?', "")
            val params = query.split('&')
                .mapNotNull { kv ->
                    val idx = kv.indexOf('=')
                    if (idx <= 0) null
                    else Uri.decode(kv.substring(0, idx)).lowercase() to Uri.decode(kv.substring(idx + 1))
                }
                .toMap()
            incomingTo = toPart.ifBlank { params["to"].orEmpty() }
            incomingSubject = params["subject"] ?: intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
            incomingBody = params["body"] ?: intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            openComposeRequested = true
        } else if (action == Intent.ACTION_SEND) {
            val emails = intent.getStringArrayExtra(Intent.EXTRA_EMAIL)?.joinToString(", ").orEmpty()
            incomingTo = emails
            incomingSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()
            incomingBody = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            openComposeRequested = true
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { EmailRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(EmailTab.ACCOUNTS) }
        var activeAccountScope by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedFolder by rememberSaveable { mutableStateOf(MailFolder.INBOX) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var openMessageId by rememberSaveable { mutableStateOf<String?>(null) }
        var showComposeDialog by rememberSaveable { mutableStateOf(false) }
        var replyDraftTo by rememberSaveable { mutableStateOf("") }
        var replyDraftSubject by rememberSaveable { mutableStateOf("") }
        var replyDraftBody by rememberSaveable { mutableStateOf("") }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        LaunchedEffect(db.accounts.size) {
            EmailSyncScheduler.ensureScheduledIfHasAccounts(applicationContext, db.accounts.isNotEmpty())
        }

        LaunchedEffect(incomingAccountScope, incomingOpenMessageId) {
            incomingAccountScope?.let { scope ->
                selectedTab = EmailTab.ACCOUNTS
                activeAccountScope = scope
                selectedFolder = MailFolder.INBOX
                showSettingsScreen = false
                incomingAccountScope = null
            }
            incomingOpenMessageId?.let { msgId ->
                openMessageId = msgId
                incomingOpenMessageId = null
            }
        }

        LaunchedEffect(openComposeRequested) {
            if (openComposeRequested) {
                replyDraftTo = incomingTo.orEmpty()
                replyDraftSubject = incomingSubject.orEmpty()
                replyDraftBody = incomingBody.orEmpty()
                showComposeDialog = true
                openComposeRequested = false
                incomingTo = null
                incomingSubject = null
                incomingBody = null
            }
        }

        hostContent {
            EmailApp(
                appState = appState,
                repository = repository,
                database = db,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                activeAccountScope = activeAccountScope,
                onSelectAccountScope = { activeAccountScope = it },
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
                replyDraftBody = replyDraftBody,
                onStartCompose = { to, subject ->
                    replyDraftTo = to
                    replyDraftSubject = subject
                    replyDraftBody = ""
                    showComposeDialog = true
                },
                onCloseCompose = {
                    showComposeDialog = false
                    replyDraftBody = ""
                },
                showSettingsScreen = showSettingsScreen,
                onToggleSettings = { showSettingsScreen = it },
            )
        }
    }

    companion object {
        const val EXTRA_ACCOUNT_ID = "krillion_email_account_id"
        const val EXTRA_MESSAGE_ID = "krillion_email_message_id"
    }
}
