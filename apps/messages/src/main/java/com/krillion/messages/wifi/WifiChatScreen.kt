package com.krillion.messages.wifi

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.messages.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ReactionOptions: List<Pair<String, ImageVector>> = listOf(
    "thumbs_up" to Icons.Outlined.ThumbUp,
    "heart" to Icons.Outlined.Favorite,
    "check" to Icons.Outlined.CheckCircle,
    "star" to Icons.Outlined.Star,
)

private fun reactionIconFor(key: String?): ImageVector? =
    ReactionOptions.firstOrNull { it.first == key }?.second

private fun formatWifiDate(millis: Long): String {
    if (millis <= 0L) return ""
    return com.krillion.core.common.KrillionFormatters.formatShortDateTime(millis)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WifiChatTab(
    engine: KrillionWifiChatEngine,
    store: WifiChatStore,
    runtime: WifiRuntimeState,
    onOpenPeer: (String) -> Unit,
) {
    val context = LocalContext.current
    var showAddPeerDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var selectedPeerIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }

    val now = System.currentTimeMillis()
    val onlinePeers = remember(store.peers, now, runtime.running) {
        if (!runtime.running) emptyList() else store.peers.filter { it.isOnline(now) }
    }
    val conversationPeers = remember(store.peers, store.messages) {
        val activeIds = store.messages.mapTo(HashSet()) { it.peerId }
        store.peers.filter { it.peerId in activeIds || it.isManual }
            .sortedByDescending { p ->
                store.messages.filter { it.peerId == p.peerId }.maxOfOrNull { it.timestampMillis } ?: p.lastSeenMillis
            }
    }

    BackHandler(enabled = selectedPeerIds.isNotEmpty()) { selectedPeerIds = emptySet() }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 92.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(KrillionTokens.CardRadius),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, if (runtime.running) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KrillionIconBadge(
                            icon = Icons.Outlined.Wifi,
                            tint = if (runtime.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 40.dp,
                            iconSize = 20.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(appString(R.string.wifi_chat_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = appString(R.string.wifi_chat_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        KrillionSwitch(
                            checked = store.enabled,
                            onCheckedChange = { engine.setEnabled(it) },
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (runtime.running && runtime.localIp.isNotBlank()) {
                                    "${runtime.localIp}:${runtime.localPort}"
                                } else {
                                    appString(R.string.wifi_status_off)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (runtime.running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = appString(R.string.wifi_e2ee_fp_fmt, runtime.fingerprint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = { showProfileDialog = true }) {
                            Text(appString(R.string.wifi_edit_profile))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showAddPeerDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(appString(R.string.wifi_add_peer))
                        }
                        if (selectedPeerIds.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { confirmDeleteSelected = true },
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${selectedPeerIds.size}")
                            }
                        }
                    }
                }
            }
        }

        if (onlinePeers.isNotEmpty()) {
            item { KrillionSectionHeader(title = appString(R.string.wifi_nearby_section)) }
            items(onlinePeers, key = { "online_${it.peerId}" }) { peer ->
                val sem = LocalKrillionSemanticColors.current
                KrillionBundledCard(
                    onClick = { onOpenPeer(peer.peerId) },
                    accentStripeColor = sem.success,
                    contentPadding = PaddingValues(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(sem.success),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peer.displayName, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${peer.ip}:${peer.port}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.wifi_conversations_section)) }

        if (conversationPeers.isEmpty()) {
            item {
                KrillionEmptyState(
                    icon = Icons.Outlined.Wifi,
                    title = appString(R.string.wifi_empty_title),
                    subtitle = appString(R.string.wifi_empty_body),
                )
            }
        } else {
            items(conversationPeers, key = { "conv_${it.peerId}" }) { peer ->
                val peerMsgs = store.messages.filter { it.peerId == peer.peerId }
                val last = peerMsgs.maxByOrNull { it.timestampMillis }
                val unread = peerMsgs.count { it.isIncoming && !it.isRead }
                val isOnline = runtime.running && peer.isOnline(now)
                val isSelected = peer.peerId in selectedPeerIds
                val sem = LocalKrillionSemanticColors.current

                Surface(
                    shape = RoundedCornerShape(KrillionTokens.CardRadius),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                if (selectedPeerIds.isNotEmpty()) {
                                    selectedPeerIds = if (isSelected) selectedPeerIds - peer.peerId else selectedPeerIds + peer.peerId
                                } else {
                                    onOpenPeer(peer.peerId)
                                }
                            },
                            onLongClick = {
                                selectedPeerIds = if (isSelected) selectedPeerIds - peer.peerId else selectedPeerIds + peer.peerId
                            },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            KrillionIconBadge(
                                icon = if (isSelected) Icons.Outlined.Check else Icons.Outlined.Wifi,
                                tint = if (isSelected || isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 40.dp,
                                iconSize = 18.dp,
                            )
                            if (isOnline && !isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(sem.success),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = peer.displayName,
                                    fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = formatWifiDate(last?.timestampMillis ?: peer.lastSeenMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = last?.text ?: "${peer.ip}:${peer.port}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (unread > 0) {
                                    KrillionBadge(text = unread.toString())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddPeerDialog) {
        var ip by remember { mutableStateOf("") }
        var port by remember { mutableStateOf(KrillionWifiChatEngine.DEFAULT_TCP_PORT.toString()) }
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddPeerDialog = false },
            title = { Text(appString(R.string.wifi_add_peer)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ip,
                        onValueChange = { ip = it },
                        label = { Text(appString(R.string.wifi_peer_ip_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter(Char::isDigit) },
                        label = { Text(appString(R.string.wifi_peer_port_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(appString(R.string.wifi_peer_name_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(appString(R.string.wifi_peer_phone_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = ip.isNotBlank(),
                    onClick = {
                        if (!store.enabled) engine.setEnabled(true)
                        val added = engine.addManualPeer(
                            ip = ip,
                            port = port.toIntOrNull() ?: KrillionWifiChatEngine.DEFAULT_TCP_PORT,
                            displayName = name,
                            phoneNumber = phone,
                        )
                        showAddPeerDialog = false
                        if (added != null) {
                            Toast.makeText(context, R.string.wifi_peer_added_msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                ) {
                    Text(appString(DesignR.string.krillion_btn_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPeerDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    if (showProfileDialog) {
        var alias by remember(store.alias) { mutableStateOf(store.alias) }
        var myPhone by remember(store.myPhone) { mutableStateOf(store.myPhone) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text(appString(R.string.wifi_edit_profile)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it },
                        label = { Text(appString(R.string.wifi_alias_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = myPhone,
                        onValueChange = { myPhone = it },
                        label = { Text(appString(R.string.wifi_my_phone_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        engine.updateProfile(alias, myPhone)
                        showProfileDialog = false
                    },
                ) {
                    Text(appString(DesignR.string.krillion_btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    if (confirmDeleteSelected) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_selected_title, selectedPeerIds.size),
            message = appString(R.string.wifi_confirm_delete_peers_msg, selectedPeerIds.size),
            onConfirm = {
                engine.removePeers(selectedPeerIds)
                selectedPeerIds = emptySet()
                confirmDeleteSelected = false
            },
            onDismiss = { confirmDeleteSelected = false },
            confirmLabel = appString(R.string.btn_delete),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WifiConversationScreen(
    engine: KrillionWifiChatEngine,
    peer: WifiPeer,
    messages: List<WifiChatMessage>,
    runtime: WifiRuntimeState,
    onBack: () -> Unit,
    onFallbackSms: (String, String) -> Unit,
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var reactionTarget by remember { mutableStateOf<WifiChatMessage?>(null) }
    val listState = rememberLazyListState()

    val isOnline = runtime.running && peer.isOnline()
    val isTyping = (runtime.typingPeerIds[peer.peerId] ?: 0L) > (System.currentTimeMillis() - 5_000L)

    val attachLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            engine.sendAttachment(peer.peerId, uri, draft)
            draft = ""
        }
    }

    DisposableEffect(peer.peerId) {
        engine.activePeerId = peer.peerId
        engine.markPeerRead(peer.peerId)
        onDispose {
            if (engine.activePeerId == peer.peerId) {
                engine.activePeerId = null
            }
        }
    }

    LaunchedEffect(messages.size) {
        engine.markPeerRead(peer.peerId)
        if (messages.isNotEmpty()) {
            listState.scrollToItem(messages.lastIndex)
        }
    }

    BackHandler(enabled = selectedIds.isNotEmpty()) { selectedIds = emptySet() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (selectedIds.isNotEmpty()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    navigationIcon = {
                        IconButton(onClick = { selectedIds = emptySet() }) {
                            Icon(Icons.Outlined.Close, contentDescription = appString(DesignR.string.krillion_btn_cancel))
                        }
                    },
                    title = { Text(appString(R.string.selected_count_fmt, selectedIds.size)) },
                    actions = {
                        IconButton(
                            onClick = {
                                selectedIds = if (selectedIds.size == messages.size) emptySet() else messages.mapTo(HashSet()) { it.id }
                            },
                        ) {
                            Icon(Icons.Outlined.SelectAll, contentDescription = appString(R.string.btn_select_all))
                        }
                        IconButton(
                            onClick = {
                                val text = messages.filter { it.id in selectedIds }.sortedBy { it.timestampMillis }.joinToString("\n") { it.text }
                                com.krillion.core.common.KrillionClipboard.copyText(
                                    context = context,
                                    label = "Krillion Wi-Fi",
                                    text = text,
                                    toastResId = R.string.copied_selected_msg,
                                    sensitive = true,
                                )
                                selectedIds = emptySet()
                            },
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = appString(R.string.btn_copy_selected))
                        }
                        IconButton(onClick = { confirmDeleteSelected = true }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.btn_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    },
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(R.string.cd_back))
                        }
                    },
                    title = {
                        Column {
                            Text(peer.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = when {
                                        isTyping -> appString(R.string.wifi_typing_label)
                                        isOnline -> appString(R.string.wifi_online_label)
                                        else -> appString(R.string.wifi_offline_label)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isTyping || isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    actions = {
                        if (peer.phoneNumber.isNotBlank()) {
                            IconButton(onClick = { onFallbackSms(peer.phoneNumber, draft) }) {
                                Icon(Icons.Outlined.Sms, contentDescription = appString(R.string.wifi_fallback_sms))
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding(),
            ) {
                Column {
                    if (!isOnline && peer.phoneNumber.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = appString(R.string.wifi_offline_sms_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { onFallbackSms(peer.phoneNumber, draft) }) {
                                Text(appString(R.string.wifi_fallback_sms))
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = { attachLauncher.launch(arrayOf("*/*")) }) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = appString(R.string.wifi_attach_cd))
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = {
                                draft = it
                                if (it.isNotBlank()) engine.sendTyping(peer.peerId)
                            },
                            placeholder = { Text(appString(R.string.wifi_message_hint)) },
                            maxLines = 4,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            enabled = draft.isNotBlank(),
                            onClick = {
                                if (draft.isNotBlank()) {
                                    engine.sendTextMessage(peer.peerId, draft)
                                    draft = ""
                                }
                            },
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                contentDescription = appString(R.string.send_now),
                                tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                KrillionEmptyState(
                    icon = Icons.Outlined.Lock,
                    title = appString(R.string.wifi_chat_empty_thread),
                    subtitle = appString(R.string.wifi_e2ee_fp_fmt, KrillionWifiCrypto.fingerprint(peer.publicKeyBase64).ifBlank { runtime.fingerprint }),
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                items(messages, key = { it.id }) { m ->
                    val isSelected = m.id in selectedIds
                    val bubbleBg = when {
                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        m.isIncoming -> MaterialTheme.colorScheme.surfaceContainerLow
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                    val reactionVec = reactionIconFor(m.reactionKey)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (m.isIncoming) Arrangement.Start else Arrangement.End,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bubbleBg,
                            border = BorderStroke(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .widthIn(max = 300.dp)
                                .combinedClickable(
                                    onClick = {
                                        if (selectedIds.isNotEmpty()) {
                                            selectedIds = if (isSelected) selectedIds - m.id else selectedIds + m.id
                                        } else {
                                            reactionTarget = m
                                        }
                                    },
                                    onLongClick = {
                                        selectedIds = if (isSelected) selectedIds - m.id else selectedIds + m.id
                                    },
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (!m.attachmentName.isNullOrBlank()) {
                                    AssistChip(
                                        onClick = {
                                            val path = m.attachmentPath ?: return@AssistChip
                                            val file = File(path)
                                            if (!file.exists()) return@AssistChip
                                            runCatching {
                                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW)
                                                        .setDataAndType(uri, m.attachmentMime ?: "*/*")
                                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }.onFailure {
                                                Toast.makeText(context, m.attachmentName, Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        label = { Text(m.attachmentName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        leadingIcon = { Icon(Icons.Outlined.InsertDriveFile, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    )
                                }
                                Text(m.text, style = MaterialTheme.typography.bodyMedium)
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (reactionVec != null) {
                                        Icon(
                                            imageVector = reactionVec,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    Text(
                                        text = formatWifiDate(m.timestampMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!m.isIncoming) {
                                        val (statusIcon, statusTint) = when (m.status) {
                                            WifiMsgStatus.SENDING -> Icons.Outlined.Schedule to MaterialTheme.colorScheme.onSurfaceVariant
                                            WifiMsgStatus.SENT -> Icons.Outlined.Check to MaterialTheme.colorScheme.onSurfaceVariant
                                            WifiMsgStatus.DELIVERED -> Icons.Outlined.DoneAll to MaterialTheme.colorScheme.onSurfaceVariant
                                            WifiMsgStatus.READ -> Icons.Outlined.DoneAll to MaterialTheme.colorScheme.primary
                                            WifiMsgStatus.FAILED -> Icons.Outlined.ErrorOutline to MaterialTheme.colorScheme.error
                                        }
                                        Icon(
                                            imageVector = statusIcon,
                                            contentDescription = null,
                                            tint = statusTint,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    reactionTarget?.let { msg ->
        AlertDialog(
            onDismissRequest = { reactionTarget = null },
            title = { Text(appString(R.string.wifi_react_title)) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ReactionOptions.forEach { (key, vec) ->
                        IconButton(
                            onClick = {
                                val nextKey = if (msg.reactionKey == key) null else key
                                engine.sendReaction(peer.peerId, msg.id, nextKey)
                                reactionTarget = null
                            },
                        ) {
                            Icon(
                                imageVector = vec,
                                contentDescription = key,
                                tint = if (msg.reactionKey == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { reactionTarget = null }) {
                    Text(appString(DesignR.string.krillion_btn_close))
                }
            },
        )
    }

    if (confirmDeleteSelected) {
        KrillionConfirmDialog(
            title = appString(R.string.confirm_delete_selected_title, selectedIds.size),
            message = appString(R.string.confirm_delete_selected_msgs_body, selectedIds.size),
            onConfirm = {
                engine.deleteMessages(peer.peerId, selectedIds, notifyPeer = true)
                selectedIds = emptySet()
                confirmDeleteSelected = false
            },
            onDismiss = { confirmDeleteSelected = false },
            confirmLabel = appString(R.string.btn_delete),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
        )
    }
}
