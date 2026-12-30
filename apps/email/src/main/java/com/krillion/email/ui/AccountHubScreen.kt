package com.krillion.email.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AllInbox
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.appString
import com.krillion.email.R
import com.krillion.email.data.EmailSyncScheduler
import com.krillion.email.model.ALL_ACCOUNTS_SCOPE
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailProviderDirectory
import com.krillion.email.model.EmailSubscriptionEngine
import com.krillion.email.model.LOCAL_ACCOUNT_SCOPE
import com.krillion.email.model.MailAccount
import com.krillion.email.model.MailFolder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private val ACCOUNT_AVATAR_COLORS = listOf(
    Color(0xFF1E88E5),
    Color(0xFF00897B),
    Color(0xFF8E24AA),
    Color(0xFFD81B60),
    Color(0xFFFB8C00),
    Color(0xFF43A047),
    Color(0xFF3949AB),
)

@Composable
fun AccountHubScreen(
    database: EmailDatabase,
    syncing: Boolean,
    onOpenAccount: (String) -> Unit,
    onOpenConnectWizard: () -> Unit,
    onSyncAll: () -> Unit,
    onSyncAccount: (MailAccount) -> Unit,
    onToggleNotifications: (String, Boolean) -> Unit,
    onDeleteAccount: (String) -> Unit,
) {
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<MailAccount?>(null) }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var bgSyncScheduled by remember { mutableStateOf(EmailSyncScheduler.isScheduled(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifGranted = granted
        if (granted && database.accounts.isNotEmpty()) {
            bgSyncScheduled = EmailSyncScheduler.schedulePeriodicSync(context, 15L)
        }
    }

    val totalUnread = remember(database.messages) {
        database.messages.count { it.folder == MailFolder.INBOX && !it.isRead }
    }
    val totalSubscriptions = remember(database.messages, database.unsubscribedSenders, database.blockedSenders, database.blockedDomains) {
        EmailSubscriptionEngine.buildSubscriptions(database.messages, ALL_ACCOUNTS_SCOPE, database).size
    }
    val localMessages = remember(database.messages) {
        database.messages.filter { it.accountId == LOCAL_ACCOUNT_SCOPE }
    }
    val localUnread = remember(localMessages) {
        localMessages.count { it.folder == MailFolder.INBOX && !it.isRead }
    }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = appString(R.string.hub_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = appString(R.string.hub_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if ((!notifGranted || (database.accounts.isNotEmpty() && !bgSyncScheduled))) {
            item {
                Surface(
                    shape = RoundedCornerShape(KrillionTokens.CardRadius),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = appString(R.string.hub_notif_banner_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            text = appString(R.string.hub_notif_banner_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifGranted) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    bgSyncScheduled = EmailSyncScheduler.schedulePeriodicSync(context, 15L)
                                }
                            },
                        ) {
                            Text(appString(R.string.hub_enable_notif_btn))
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onOpenConnectWizard,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appString(R.string.hub_add_account_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (database.accounts.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onSyncAll,
                        enabled = !syncing,
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (syncing) appString(R.string.syncing_msg) else appString(R.string.sync_all))
                    }
                }
            }
        }

        item {
            KrillionBundledCard(
                onClick = { onOpenAccount(ALL_ACCOUNTS_SCOPE) },
                selected = totalUnread > 0,
                accentStripeColor = MaterialTheme.colorScheme.primary,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KrillionIconBadge(
                        icon = Icons.Outlined.AllInbox,
                        tint = MaterialTheme.colorScheme.primary,
                        size = 44.dp,
                        iconSize = 22.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = appString(R.string.all_accounts_label),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            KrillionBadge(
                                text = appString(R.string.hub_unread_fmt, totalUnread),
                                highlighted = totalUnread > 0,
                            )
                            if (totalSubscriptions > 0) {
                                KrillionBadge(
                                    text = appString(R.string.hub_subs_fmt, totalSubscriptions),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            KrillionSectionHeader(title = appString(R.string.accounts_section))
        }

        if (database.accounts.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(KrillionTokens.CardRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = appString(R.string.no_accounts_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(database.accounts, key = { it.id }) { account ->
                val unread = database.messages.count {
                    it.accountId == account.id && it.folder == MailFolder.INBOX && !it.isRead
                }
                val subsCount = remember(database.messages, account.id, database.unsubscribedSenders) {
                    EmailSubscriptionEngine.buildSubscriptions(database.messages, account.id, database).size
                }
                val providerBadge = remember(account.imapHost, account.emailAddress) {
                    EmailProviderDirectory.providerBadgeForAccount(account)
                }
                val avatarColor = remember(account.id) {
                    ACCOUNT_AVATAR_COLORS[abs(account.id.hashCode()) % ACCOUNT_AVATAR_COLORS.size]
                }
                val initial = (account.displayName.ifBlank { account.emailAddress }).firstOrNull()?.uppercaseChar()?.toString() ?: "M"

                KrillionBundledCard(
                    onClick = { onOpenAccount(account.id) },
                    selected = unread > 0,
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(avatarColor.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = avatarColor,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = account.displayName.ifBlank { account.emailAddress },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = account.emailAddress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            KrillionBadge(text = providerBadge, highlighted = true)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                KrillionBadge(
                                    text = appString(R.string.hub_unread_fmt, unread),
                                    highlighted = unread > 0,
                                )
                                if (subsCount > 0) {
                                    KrillionBadge(text = appString(R.string.hub_subs_fmt, subsCount))
                                }
                                if (account.lastSyncedMillis > 0L) {
                                    Text(
                                        text = formatSyncTime(account.lastSyncedMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onToggleNotifications(account.id, !account.notificationsEnabled) },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = if (account.notificationsEnabled) {
                                            Icons.Outlined.NotificationsActive
                                        } else {
                                            Icons.Outlined.NotificationsOff
                                        },
                                        contentDescription = appString(
                                            if (account.notificationsEnabled) R.string.hub_notif_on else R.string.hub_notif_off,
                                        ),
                                        tint = if (account.notificationsEnabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { onSyncAccount(account) },
                                    enabled = !syncing,
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = appString(R.string.btn_sync_now),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDelete = account },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(R.string.delete_forever_btn),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (database.accounts.isEmpty() || localMessages.isNotEmpty()) {
            item {
                KrillionBundledCard(
                    onClick = { onOpenAccount(LOCAL_ACCOUNT_SCOPE) },
                    contentPadding = PaddingValues(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KrillionIconBadge(
                            icon = Icons.Outlined.Inbox,
                            tint = MaterialTheme.colorScheme.secondary,
                            size = 42.dp,
                            iconSize = 20.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = appString(R.string.hub_local_mailbox),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appString(R.string.hub_local_mailbox_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (localUnread > 0) {
                            KrillionBadge(text = appString(R.string.hub_unread_fmt, localUnread), highlighted = true)
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { acc ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(appString(R.string.hub_delete_account_title)) },
            text = { Text(appString(R.string.hub_delete_account_body, acc.emailAddress.ifBlank { acc.displayName })) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(acc.id)
                        pendingDelete = null
                    },
                ) {
                    Text(appString(R.string.delete_forever_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

private fun formatSyncTime(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(millis))
}
