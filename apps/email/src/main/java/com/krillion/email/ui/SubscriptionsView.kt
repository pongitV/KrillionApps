package com.krillion.email.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Unsubscribe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBadge
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionConfirmDialog
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.email.R
import com.krillion.email.data.DirectMailClient
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.EmailPrivacyEngine
import com.krillion.email.model.EmailSubscriptionEngine
import com.krillion.email.model.EmailSubscriptionGroup
import kotlinx.coroutines.launch

@Composable
fun SubscriptionsView(
    database: EmailDatabase,
    accountScope: String?,
    onUnsubscribed: (String) -> Unit,
    onBlockSender: (String) -> Unit,
    onDeleteAllFromSender: (String) -> Unit,
    onViewSenderMessages: (String) -> Unit,
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val scope = rememberCoroutineScope()
    val sem = LocalKrillionSemanticColors.current

    val groups = remember(
        database.messages,
        accountScope,
        database.unsubscribedSenders,
        database.blockedSenders,
        database.blockedDomains,
    ) {
        EmailSubscriptionEngine.buildSubscriptions(database.messages, accountScope, database)
    }

    var pendingUnsub by remember { mutableStateOf<EmailSubscriptionGroup?>(null) }
    var pendingDelete by remember { mutableStateOf<EmailSubscriptionGroup?>(null) }

    if (groups.isEmpty()) {
        KrillionEmptyState(
            icon = Icons.Outlined.Unsubscribe,
            title = appString(R.string.subs_empty_title),
            subtitle = appString(R.string.subs_empty_body),
        )
        return
    }

    val totalEmails = remember(groups) { groups.sumOf { it.messageCount } }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(KrillionTokens.CardRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KrillionIconBadge(
                        icon = Icons.Outlined.Unsubscribe,
                        tint = MaterialTheme.colorScheme.primary,
                        size = 40.dp,
                        iconSize = 20.dp,
                    )
                    Column {
                        Text(
                            text = appString(R.string.subs_summary_fmt, groups.size, totalEmails),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = appString(R.string.subs_summary_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        items(groups, key = { it.senderEmail }) { sub ->
            KrillionBundledCard(
                onClick = { onViewSenderMessages(sub.senderEmail) },
                contentPadding = PaddingValues(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sub.senderDisplayName.ifBlank { sub.senderEmail },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = sub.senderEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        KrillionBadge(
                            text = "${sub.messageCount}",
                            highlighted = sub.unreadCount > 0,
                        )
                    }

                    Text(
                        text = sub.latestSubject,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        when {
                            sub.isBlocked -> KrillionBadge(
                                text = appString(R.string.subs_status_blocked),
                                accentColor = sem.danger,
                                showDot = true,
                            )
                            sub.isUnsubscribed -> KrillionBadge(
                                text = appString(R.string.subs_status_unsubscribed),
                                accentColor = sem.success,
                                showDot = true,
                            )
                            sub.unsubscribeUrl.isNotBlank() || sub.unsubscribeMailto.isNotBlank() -> KrillionBadge(
                                text = appString(R.string.subs_status_direct_unsub),
                                highlighted = true,
                            )
                            else -> KrillionBadge(text = appString(R.string.subs_status_newsletter))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (!sub.isUnsubscribed && (sub.unsubscribeUrl.isNotBlank() || sub.unsubscribeMailto.isNotBlank())) {
                            Button(
                                onClick = { pendingUnsub = sub },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Unsubscribe, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(appString(R.string.subs_unsub_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onViewSenderMessages(sub.senderEmail) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(appString(R.string.subs_view_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (!sub.isBlocked) {
                            OutlinedButton(onClick = { onBlockSender(sub.senderEmail) }) {
                                Icon(Icons.Outlined.Block, contentDescription = appString(R.string.subs_block_btn), modifier = Modifier.size(16.dp))
                            }
                        }
                        OutlinedButton(onClick = { pendingDelete = sub }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.subs_delete_all_btn), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    pendingUnsub?.let { sub ->
        val cleanUrl = remember(sub.unsubscribeUrl) {
            if (sub.unsubscribeUrl.isNotBlank()) {
                EmailPrivacyEngine.cleanTrackingUrl(sub.unsubscribeUrl, strict = database.stripTrackingParamsStrict)
            } else {
                ""
            }
        }
        AlertDialog(
            onDismissRequest = { pendingUnsub = null },
            title = { Text(appString(R.string.subs_unsub_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(appString(R.string.subs_unsub_confirm_body, sub.senderEmail))
                    if (cleanUrl.isNotBlank()) {
                        Text(
                            text = cleanUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (sub.unsubscribeMailto.isNotBlank()) {
                        Text(
                            text = "mailto:${sub.unsubscribeMailto}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            confirmButton = {
                KrillionHoldToConfirmButton(
                    insideConfirmationDialog = true,
                    label = appString(R.string.subs_unsub_btn),
                    icon = Icons.Outlined.Unsubscribe,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    fillColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    filledContentColor = MaterialTheme.colorScheme.onPrimary,
                    onConfirmed = {
                        pendingUnsub = null
                        if (cleanUrl.isNotBlank()) {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                            onUnsubscribed(sub.senderEmail)
                            Toast.makeText(context, appRes.getString(R.string.subs_unsub_marked_msg), Toast.LENGTH_SHORT).show()
                        } else if (sub.unsubscribeMailto.isNotBlank()) {
                            val senderAcc = database.accounts.firstOrNull { it.id in sub.accountIds } ?: database.accounts.firstOrNull()
                            if (senderAcc != null) {
                                scope.launch {
                                    val res = DirectMailClient.sendEmail(
                                        account = senderAcc,
                                        toAddress = sub.unsubscribeMailto,
                                        subject = "Unsubscribe",
                                        body = "Please unsubscribe this email address.",
                                        minimalHeaders = database.minimalOutgoingHeaders,
                                    )
                                    if (res.ok) {
                                        onUnsubscribed(sub.senderEmail)
                                        Toast.makeText(context, appRes.getString(R.string.subs_unsub_marked_msg), Toast.LENGTH_SHORT).show()
                                    } else {
                                        Toast.makeText(context, res.statusMessage, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                onUnsubscribed(sub.senderEmail)
                                Toast.makeText(context, appRes.getString(R.string.subs_unsub_marked_msg), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingUnsub = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }

    pendingDelete?.let { sub ->
        KrillionConfirmDialog(
            title = appString(R.string.subs_delete_all_title),
            message = appString(R.string.subs_delete_all_body, sub.messageCount, sub.senderEmail),
            onConfirm = {
                onDeleteAllFromSender(sub.senderEmail)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
            confirmLabel = appString(R.string.trash_btn),
            cancelLabel = appString(DesignR.string.krillion_btn_cancel),
            isDestructive = true,
        )
    }
}
