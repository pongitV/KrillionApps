package com.krillion.messages

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.messages.data.MessagesRepository
import com.krillion.messages.data.SmsStoreBridge
import com.krillion.messages.model.SmsContactOption
import com.krillion.messages.model.SmsItem
import com.krillion.messages.model.SmsThreadSummary
import com.krillion.messages.wifi.KrillionWifiChatEngine

/**
 * Activity principal do Krillion Messages com caixa SMS/MMS, exclusão real sincronizada,
 * pastas, seleção múltipla, extração de OTP, anti-spam e Krillion Wi-Fi Chat E2EE.
 */
class MainActivity : KrillionActivity() {
    private var incomingThreadAddress by mutableStateOf<String?>(null)
    private var incomingComposeAddress by mutableStateOf<String?>(null)
    private var incomingComposeBody by mutableStateOf<String?>(null)
    private var openComposeRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        KrillionShizukuBridge.init(applicationContext)
        handleIncomingIntent(intent)
        super.onCreate(savedInstanceState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val threadExtra = intent.getStringExtra(EXTRA_THREAD_ADDRESS)?.trim()
        if (!threadExtra.isNullOrBlank()) {
            incomingThreadAddress = threadExtra
            return
        }
        val action = intent.action
        if (action == Intent.ACTION_SENDTO || action == Intent.ACTION_SEND) {
            val rawScheme = intent.data?.schemeSpecificPart?.substringBefore('?')?.trim().orEmpty()
            val body = intent.getStringExtra("sms_body")
                ?: intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: ""
            if (rawScheme.isNotBlank() || body.isNotBlank()) {
                incomingComposeAddress = rawScheme
                incomingComposeBody = body
                openComposeRequested = true
            }
        }
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { MessagesRepository(applicationContext) }
        val db by repository.database.collectAsStateWithLifecycle()
        val wifiEngine = remember { KrillionWifiChatEngine.getInstance(applicationContext) }
        val wifiStore by wifiEngine.store.collectAsStateWithLifecycle()
        val wifiRuntime by wifiEngine.runtime.collectAsStateWithLifecycle()
        val shizukuState by KrillionShizukuBridge.state.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable { mutableStateOf(MessagesTab.INBOX) }
        var selectedFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var selectedFolderId by rememberSaveable { mutableStateOf<String?>(null) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var openThreadAddress by rememberSaveable { mutableStateOf<String?>(null) }
        var openWifiPeerId by rememberSaveable { mutableStateOf<String?>(null) }
        var showComposeDialog by rememberSaveable { mutableStateOf(false) }
        var initialComposeRecipient by rememberSaveable { mutableStateOf("") }
        var initialComposeBody by rememberSaveable { mutableStateOf("") }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var refreshNonce by remember { mutableIntStateOf(0) }

        LaunchedEffect(incomingThreadAddress) {
            val addr = incomingThreadAddress
            if (!addr.isNullOrBlank()) {
                openThreadAddress = addr
                incomingThreadAddress = null
            }
        }

        LaunchedEffect(openComposeRequested) {
            if (openComposeRequested) {
                initialComposeRecipient = incomingComposeAddress.orEmpty()
                initialComposeBody = incomingComposeBody.orEmpty()
                showComposeDialog = true
                openComposeRequested = false
                incomingComposeAddress = null
                incomingComposeBody = null
            }
        }

        var allMessages by remember { mutableStateOf<List<SmsItem>>(emptyList()) }
        var threads by remember { mutableStateOf<List<SmsThreadSummary>>(emptyList()) }
        var contacts by remember { mutableStateOf<List<SmsContactOption>>(emptyList()) }

        val hasReadSmsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        val hasSendSmsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED
        val hasContactsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

        LaunchedEffect(refreshNonce, hasReadSmsPerm, hasContactsPerm) {
            if (hasReadSmsPerm) {
                val (msgs, threadList) = SmsStoreBridge.queryAllMessages(applicationContext, hasContactsPerm)
                allMessages = msgs
                threads = threadList
            } else {
                allMessages = emptyList()
                threads = emptyList()
            }
            contacts = SmsStoreBridge.queryContacts(applicationContext, hasContactsPerm)
        }

        hostContent {
            MessagesApp(
                appState = appState,
                repository = repository,
                database = db,
                wifiEngine = wifiEngine,
                wifiStore = wifiStore,
                wifiRuntime = wifiRuntime,
                shizukuState = shizukuState,
                allMessages = allMessages,
                threads = threads,
                contacts = contacts,
                hasReadSmsPerm = hasReadSmsPerm,
                hasSendSmsPerm = hasSendSmsPerm,
                hasContactsPerm = hasContactsPerm,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedFilterId = selectedFilterId,
                onSelectFilter = { selectedFilterId = it },
                selectedFolderId = selectedFolderId,
                onSelectFolder = { selectedFolderId = it },
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                openThreadAddress = openThreadAddress,
                onOpenThread = { openThreadAddress = it },
                openWifiPeerId = openWifiPeerId,
                onOpenWifiPeer = { openWifiPeerId = it },
                showComposeDialog = showComposeDialog,
                initialComposeRecipient = initialComposeRecipient,
                initialComposeBody = initialComposeBody,
                onToggleComposeDialog = { open ->
                    if (!open) {
                        initialComposeRecipient = ""
                        initialComposeBody = ""
                    }
                    showComposeDialog = open
                },
                onOpenComposeWith = { recipient, body ->
                    initialComposeRecipient = recipient
                    initialComposeBody = body
                    openWifiPeerId = null
                    openThreadAddress = null
                    showComposeDialog = true
                },
                showSettingsScreen = showSettingsScreen,
                onToggleSettings = { showSettingsScreen = it },
                onRefresh = { refreshNonce++ },
            )
        }
    }

    companion object {
        const val EXTRA_THREAD_ADDRESS = "extra_thread_address"
    }
}
