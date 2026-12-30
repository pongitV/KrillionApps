package com.krillion.email.ui

import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.krillion.core.designsystem.components.KrillionIconBadge
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.email.R
import com.krillion.email.model.EmailDatabase
import com.krillion.email.model.MailFolder

@Composable
fun AntiSpamTab(
    database: EmailDatabase,
    onToggleAutoFilter: (Boolean) -> Unit,
    onChangeSensitivity: (Int) -> Unit,
    onScanInbox: () -> Int,
    onEmptySpam: () -> Unit,
    onAddBlockedSender: (String) -> Unit,
    onRemoveBlockedSender: (String) -> Unit,
    onAddBlockedDomain: (String) -> Unit,
    onRemoveBlockedDomain: (String) -> Unit,
    onAddTrustedSender: (String) -> Unit,
    onRemoveTrustedSender: (String) -> Unit,
    onAddSpamKeyword: (String) -> Unit,
    onRemoveSpamKeyword: (String) -> Unit,
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val sem = LocalKrillionSemanticColors.current

    val spamCount = remember(database.messages) { database.messages.count { it.folder == MailFolder.SPAM } }
    var confirmEmptySpam by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
    ) {
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KrillionIconBadge(
                            icon = Icons.Outlined.Report,
                            tint = if (spamCount > 0) sem.warning else sem.success,
                            size = 42.dp,
                            iconSize = 20.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appString(R.string.spam_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = appString(R.string.spam_stats_fmt, spamCount, database.blockedSenders.size, database.blockedDomains.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val moved = onScanInbox()
                                Toast.makeText(
                                    context,
                                    appRes.getString(R.string.spam_scan_result_fmt, moved),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.ManageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(appString(R.string.spam_scan_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (spamCount > 0) {
                            OutlinedButton(onClick = { confirmEmptySpam = true }) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(appString(R.string.spam_empty_btn))
                            }
                        }
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.spam_filter_section)) }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(vertical = 8.dp, horizontal = 14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KrillionSwitchRow(
                        title = appString(R.string.spam_auto_filter_title),
                        subtitle = appString(R.string.spam_auto_filter_sub),
                        checked = database.autoFilterSpam,
                        onCheckedChange = onToggleAutoFilter,
                    )
                    HorizontalDivider()
                    Column(
                        modifier = Modifier.padding(bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = appString(R.string.spam_sensitivity_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                0 to R.string.spam_sens_low,
                                1 to R.string.spam_sens_balanced,
                                2 to R.string.spam_sens_strict,
                            ).forEach { (level, labelRes) ->
                                FilterChip(
                                    selected = database.spamSensitivity == level,
                                    onClick = { onChangeSensitivity(level) },
                                    label = { Text(appString(labelRes)) },
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            EditableRuleCard(
                title = appString(R.string.spam_blocked_senders_title),
                hint = appString(R.string.spam_blocked_senders_hint),
                items = database.blockedSenders,
                onAdd = onAddBlockedSender,
                onRemove = onRemoveBlockedSender,
                badgeAccent = sem.danger,
            )
        }

        item {
            EditableRuleCard(
                title = appString(R.string.spam_blocked_domains_title),
                hint = appString(R.string.spam_blocked_domains_hint),
                items = database.blockedDomains,
                onAdd = onAddBlockedDomain,
                onRemove = onRemoveBlockedDomain,
                badgeAccent = sem.warning,
            )
        }

        item {
            EditableRuleCard(
                title = appString(R.string.spam_trusted_senders_title),
                hint = appString(R.string.spam_trusted_senders_hint),
                items = database.trustedSenders,
                onAdd = onAddTrustedSender,
                onRemove = onRemoveTrustedSender,
                badgeAccent = sem.success,
            )
        }

        item {
            EditableRuleCard(
                title = appString(R.string.spam_keywords_title),
                hint = appString(R.string.spam_keywords_hint),
                items = database.spamKeywords,
                onAdd = onAddSpamKeyword,
                onRemove = onRemoveSpamKeyword,
                badgeAccent = MaterialTheme.colorScheme.primary,
            )
        }
    }

    if (confirmEmptySpam) {
        AlertDialog(
            onDismissRequest = { confirmEmptySpam = false },
            title = { Text(appString(R.string.spam_empty_confirm_title)) },
            text = { Text(appString(R.string.spam_empty_confirm_body, spamCount)) },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptySpam()
                        confirmEmptySpam = false
                    },
                ) {
                    Text(appString(R.string.delete_forever_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmEmptySpam = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun EditableRuleCard(
    title: String,
    hint: String,
    items: List<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    badgeAccent: androidx.compose.ui.graphics.Color,
) {
    var input by remember { mutableStateOf("") }

    KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                KrillionBadge(text = "${items.size}", accentColor = badgeAccent)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onAdd(input.trim())
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank(),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = title)
                }
            }
            if (items.isNotEmpty()) {
                items.forEach { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = entry,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onRemove(entry) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = entry, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
