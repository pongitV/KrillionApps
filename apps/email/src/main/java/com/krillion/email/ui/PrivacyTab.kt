package com.krillion.email.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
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
import com.krillion.email.model.EmailPrivacyEngine
import com.krillion.email.model.EmailSpamEngine
import com.krillion.email.model.MailFolder

@Composable
fun PrivacyTab(
    database: EmailDatabase,
    onToggleBlockRemote: (Boolean) -> Unit,
    onToggleStripTrackers: (Boolean) -> Unit,
    onToggleStripStrict: (Boolean) -> Unit,
    onTogglePreferPlainText: (Boolean) -> Unit,
    onTogglePhishingWarnings: (Boolean) -> Unit,
    onToggleConfirmLinks: (Boolean) -> Unit,
    onToggleBlockReadReceipts: (Boolean) -> Unit,
    onToggleMinimalHeaders: (Boolean) -> Unit,
    onClearCache: () -> Unit,
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val clipboard = LocalClipboardManager.current
    val sem = LocalKrillionSemanticColors.current

    var rawUrlInput by remember { mutableStateOf("https://example.org/item?id=9&utm_source=email&fbclid=xyz&si=abc") }
    val cleanedUrl = remember(rawUrlInput, database.stripTrackingParamsStrict) {
        EmailPrivacyEngine.cleanTrackingUrl(rawUrlInput, strict = database.stripTrackingParamsStrict)
    }
    val strippedInputCount = remember(rawUrlInput, database.stripTrackingParamsStrict) {
        EmailPrivacyEngine.countStrippedParams(rawUrlInput, strict = database.stripTrackingParamsStrict)
    }

    val totalTrackers = remember(database.messages) {
        database.messages.sumOf { EmailPrivacyEngine.detectTrackingPixels(it.rawBody).size }
    }
    val totalCleanableParams = remember(database.messages, database.stripTrackingParamsStrict) {
        database.messages.sumOf { msg ->
            EmailPrivacyEngine.extractCleanLinks(msg.rawBody, stripTrackers = false)
                .sumOf { url -> EmailPrivacyEngine.countStrippedParams(url, strict = database.stripTrackingParamsStrict) }
        }
    }
    val totalFlagged = remember(database.messages, database.spamSensitivity, database.blockedSenders, database.blockedDomains, database.spamKeywords, database.trustedSenders) {
        database.messages.count { msg ->
            msg.folder == MailFolder.SPAM || EmailSpamEngine.evaluate(msg, database).isPhishingRisk
        }
    }

    var confirmClearCache by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = krillionListPaddingWithDock(PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp)),
        verticalArrangement = Arrangement.spacedBy(KrillionTokens.ItemSpacing),
    ) {
        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        KrillionIconBadge(
                            icon = Icons.Outlined.Shield,
                            tint = sem.success,
                            size = 42.dp,
                            iconSize = 20.dp,
                        )
                        Column {
                            Text(
                                text = appString(R.string.privacy_dashboard_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = appString(R.string.privacy_dashboard_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        PrivacyStatColumn(
                            value = totalTrackers.toString(),
                            label = appString(R.string.privacy_stat_pixels),
                            color = sem.warning,
                        )
                        PrivacyStatColumn(
                            value = totalCleanableParams.toString(),
                            label = appString(R.string.privacy_stat_params),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        PrivacyStatColumn(
                            value = totalFlagged.toString(),
                            label = appString(R.string.privacy_stat_flagged),
                            color = sem.danger,
                        )
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.privacy_group_tracking)) }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                Column {
                    KrillionSwitchRow(
                        title = appString(R.string.block_remote_images),
                        subtitle = appString(R.string.block_remote_images_sub),
                        checked = database.blockRemoteImages,
                        onCheckedChange = onToggleBlockRemote,
                    )
                    HorizontalDivider()
                    KrillionSwitchRow(
                        title = appString(R.string.strip_url_trackers),
                        subtitle = appString(R.string.strip_url_trackers_sub),
                        checked = database.autoStripUrlTrackers,
                        onCheckedChange = onToggleStripTrackers,
                    )
                    HorizontalDivider()
                    KrillionSwitchRow(
                        title = appString(R.string.privacy_strict_strip_title),
                        subtitle = appString(R.string.privacy_strict_strip_sub),
                        checked = database.stripTrackingParamsStrict,
                        onCheckedChange = onToggleStripStrict,
                    )
                    HorizontalDivider()
                    KrillionSwitchRow(
                        title = appString(R.string.privacy_plain_text_title),
                        subtitle = appString(R.string.privacy_plain_text_sub),
                        checked = database.preferPlainText,
                        onCheckedChange = onTogglePreferPlainText,
                    )
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.privacy_group_phishing)) }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                Column {
                    KrillionSwitchRow(
                        title = appString(R.string.privacy_phishing_title),
                        subtitle = appString(R.string.privacy_phishing_sub),
                        checked = database.phishingWarnings,
                        onCheckedChange = onTogglePhishingWarnings,
                    )
                    HorizontalDivider()
                    KrillionSwitchRow(
                        title = appString(R.string.privacy_confirm_links_title),
                        subtitle = appString(R.string.privacy_confirm_links_sub),
                        checked = database.confirmExternalLinks,
                        onCheckedChange = onToggleConfirmLinks,
                    )
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.privacy_group_outgoing)) }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
                Column {
                    KrillionSwitchRow(
                        title = appString(R.string.privacy_read_receipts_title),
                        subtitle = appString(R.string.privacy_read_receipts_sub),
                        checked = database.blockReadReceipts,
                        onCheckedChange = onToggleBlockReadReceipts,
                    )
                    HorizontalDivider()
                    KrillionSwitchRow(
                        title = appString(R.string.privacy_minimal_headers_title),
                        subtitle = appString(R.string.privacy_minimal_headers_sub),
                        checked = database.minimalOutgoingHeaders,
                        onCheckedChange = onToggleMinimalHeaders,
                    )
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.url_cleaner_title)) }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rawUrlInput,
                        onValueChange = { rawUrlInput = it },
                        label = { Text(appString(R.string.url_cleaner_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = appString(R.string.cleaned_url_output, cleanedUrl),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = appString(R.string.privacy_stripped_count_fmt, strippedInputCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(cleanedUrl))
                                Toast.makeText(context, appRes.getString(R.string.privacy_url_copied), Toast.LENGTH_SHORT).show()
                            },
                            enabled = cleanedUrl.isNotBlank(),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(appString(R.string.privacy_copy_btn))
                        }
                    }
                }
            }
        }

        item { KrillionSectionHeader(title = appString(R.string.privacy_group_data)) }

        item {
            KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = appString(R.string.privacy_clear_cache_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = { confirmClearCache = true },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = database.messages.isNotEmpty(),
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(appString(R.string.privacy_clear_cache_btn))
                    }
                }
            }
        }
    }

    if (confirmClearCache) {
        AlertDialog(
            onDismissRequest = { confirmClearCache = false },
            title = { Text(appString(R.string.privacy_clear_cache_title)) },
            text = { Text(appString(R.string.privacy_clear_cache_confirm_body, database.messages.size)) },
            confirmButton = {
                Button(
                    onClick = {
                        onClearCache()
                        confirmClearCache = false
                        Toast.makeText(context, appRes.getString(R.string.privacy_cache_cleared), Toast.LENGTH_SHORT).show()
                    },
                ) {
                    Text(appString(R.string.delete_forever_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearCache = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun PrivacyStatColumn(
    value: String,
    label: String,
    color: androidx.compose.ui.graphics.Color,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
