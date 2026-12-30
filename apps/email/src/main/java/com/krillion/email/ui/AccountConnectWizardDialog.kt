package com.krillion.email.ui

import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionSemanticColors
import com.krillion.email.R
import com.krillion.email.data.DirectMailClient
import com.krillion.email.model.EmailMessage
import com.krillion.email.model.EmailProviderDirectory
import com.krillion.email.model.MailAccount
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun AccountConnectWizardDialog(
    onDismiss: () -> Unit,
    onAccountConnected: (account: MailAccount, initialMessages: List<EmailMessage>) -> Unit,
) {
    val context = LocalContext.current
    val appRes = LocalAppResources.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val sem = LocalKrillionSemanticColors.current

    val quickProfiles = remember { EmailProviderDirectory.quickSelectProfiles() }
    var selectedProfileId by remember { mutableStateOf("gmail") }
    var emailAddress by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val initialProfile = remember { EmailProviderDirectory.findById("gmail") }
    var imapHost by remember { mutableStateOf(initialProfile.imapHost) }
    var imapPort by remember { mutableStateOf(initialProfile.imapPort.toString()) }
    var smtpHost by remember { mutableStateOf(initialProfile.smtpHost) }
    var smtpPort by remember { mutableStateOf(initialProfile.smtpPort.toString()) }
    var smtpUseSsl by remember { mutableStateOf(initialProfile.smtpUseSsl) }
    var username by remember { mutableStateOf("") }
    var oauthToken by remember { mutableStateOf("") }
    var signature by remember { mutableStateOf("") }

    var showAdvanced by remember { mutableStateOf(false) }
    var autoDetectedLabel by remember { mutableStateOf<String?>(null) }
    var isGuessedDomain by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activeProfile = remember(selectedProfileId) { EmailProviderDirectory.findById(selectedProfileId) }

    fun applyEmailAutoDiscovery(rawEmail: String) {
        emailAddress = rawEmail
        errorMsg = null
        if (rawEmail.contains('@')) {
            val resolved = EmailProviderDirectory.resolveForEmail(rawEmail)
            selectedProfileId = resolved.profile.id
            if (resolved.imapHost.isNotBlank()) imapHost = resolved.imapHost
            imapPort = resolved.imapPort.toString()
            if (resolved.smtpHost.isNotBlank()) smtpHost = resolved.smtpHost
            smtpPort = resolved.smtpPort.toString()
            smtpUseSsl = resolved.smtpUseSsl
            isGuessedDomain = resolved.isGuessed
            autoDetectedLabel = if (resolved.isAutoDetected) {
                "${resolved.profile.name} (${resolved.imapHost}:${resolved.imapPort})"
            } else if (resolved.isGuessed) {
                "${resolved.imapHost}:${resolved.imapPort}"
            } else {
                null
            }
            if (resolved.isGuessed) {
                showAdvanced = true
            }
        } else {
            autoDetectedLabel = null
            isGuessedDomain = false
        }
    }

    val accountPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedName = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME).orEmpty().trim()
            if (pickedName.contains('@')) {
                applyEmailAutoDiscovery(pickedName)
                if (displayName.isBlank()) {
                    displayName = pickedName.substringBefore('@')
                }
            }
        }
    }

    fun buildCandidate(): MailAccount {
        val cleanEmail = emailAddress.trim()
        val cleanPass = if (activeProfile.requiresAppPassword) password.replace(" ", "").trim() else password.trim()
        return MailAccount(
            id = UUID.randomUUID().toString(),
            displayName = displayName.trim().ifBlank { cleanEmail.substringBefore('@') },
            emailAddress = cleanEmail,
            imapHost = imapHost.trim(),
            imapPort = imapPort.toIntOrNull() ?: 993,
            smtpHost = smtpHost.trim(),
            smtpPort = smtpPort.toIntOrNull() ?: 465,
            smtpUseSsl = smtpUseSsl,
            username = username.trim().ifBlank { cleanEmail },
            password = cleanPass,
            oauthAccessToken = oauthToken.trim(),
            signature = signature.trim(),
            notificationsEnabled = true,
            lastSyncedMillis = 0L,
        )
    }

    AlertDialog(
        onDismissRequest = { if (!verifying) onDismiss() },
        title = {
            com.krillion.core.designsystem.components.KrillionSecureScreenEffect(enabled = true)
            Text(
                text = appString(R.string.wizard_title),
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = appString(R.string.wizard_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                    onClick = {
                        runCatching {
                            @Suppress("DEPRECATION")
                            val intent = AccountManager.newChooseAccountIntent(
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                            )
                            accountPickerLauncher.launch(intent)
                        }.onFailure {
                            Toast.makeText(context, appRes.getString(R.string.wizard_picker_unavailable), Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !verifying,
                ) {
                    Icon(Icons.Outlined.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appString(R.string.wizard_pick_device_account))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickProfiles.forEach { profile ->
                        FilterChip(
                            selected = selectedProfileId == profile.id,
                            onClick = {
                                selectedProfileId = profile.id
                                if (profile.imapHost.isNotBlank()) imapHost = profile.imapHost
                                imapPort = profile.imapPort.toString()
                                if (profile.smtpHost.isNotBlank()) smtpHost = profile.smtpHost
                                smtpPort = profile.smtpPort.toString()
                                smtpUseSsl = profile.smtpUseSsl
                                isGuessedDomain = false
                                autoDetectedLabel = if (profile.imapHost.isNotBlank()) {
                                    "${profile.name} (${profile.imapHost}:${profile.imapPort})"
                                } else {
                                    null
                                }
                                if (profile.id == "custom") showAdvanced = true
                            },
                            label = { Text(profile.name) },
                        )
                    }
                }

                OutlinedTextField(
                    value = emailAddress,
                    onValueChange = { applyEmailAutoDiscovery(it) },
                    label = { Text(appString(R.string.email_address_label)) },
                    placeholder = { Text("voce@gmail.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                autoDetectedLabel?.let { label ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (isGuessedDomain) sem.warning else sem.success).copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            (if (isGuessedDomain) sem.warning else sem.success).copy(alpha = 0.4f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = if (isGuessedDomain) sem.warning else sem.success,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isGuessedDomain) {
                                    appString(R.string.wizard_guessed_fmt, label)
                                } else {
                                    appString(R.string.wizard_detected_fmt, label)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (activeProfile.requiresAppPassword) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = appString(R.string.tip_app_password),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            if (activeProfile.appPasswordHelpUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse(activeProfile.appPasswordHelpUrl),
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(appString(R.string.wizard_open_app_password_fmt, activeProfile.name))
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; errorMsg = null },
                    label = {
                        Text(
                            appString(
                                if (activeProfile.requiresAppPassword) R.string.password_label else R.string.wizard_password_generic,
                            ),
                        )
                    },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Row {
                            IconButton(
                                onClick = {
                                    val clip = clipboard.getText()?.text.orEmpty()
                                    if (clip.isNotBlank()) {
                                        password = if (activeProfile.requiresAppPassword) clip.replace(" ", "").trim() else clip.trim()
                                        errorMsg = null
                                    }
                                },
                            ) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = appString(R.string.wizard_paste_btn))
                            }
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = appString(R.string.wizard_toggle_password),
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                TextButton(
                    onClick = { showAdvanced = !showAdvanced },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        if (showAdvanced) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(appString(R.string.wizard_advanced_settings))
                }

                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(appString(R.string.display_name_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(appString(R.string.username_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = imapHost,
                                onValueChange = { imapHost = it },
                                label = { Text(appString(R.string.imap_host_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(2f),
                            )
                            OutlinedTextField(
                                value = imapPort,
                                onValueChange = { imapPort = it.filter(Char::isDigit) },
                                label = { Text(appString(R.string.imap_port_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = smtpHost,
                                onValueChange = { smtpHost = it },
                                label = { Text(appString(R.string.smtp_host_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(2f),
                            )
                            OutlinedTextField(
                                value = smtpPort,
                                onValueChange = { smtpPort = it.filter(Char::isDigit) },
                                label = { Text(appString(R.string.smtp_port_label)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(appString(R.string.smtp_ssl_label), style = MaterialTheme.typography.bodySmall)
                            KrillionSwitch(checked = smtpUseSsl, onCheckedChange = { smtpUseSsl = it })
                        }
                        OutlinedTextField(
                            value = oauthToken,
                            onValueChange = { oauthToken = it },
                            label = { Text(appString(R.string.oauth_token_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = signature,
                            onValueChange = { signature = it },
                            label = { Text(appString(R.string.wizard_signature_label)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                errorMsg?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    enabled = !verifying && emailAddress.contains('@') && imapHost.isNotBlank() && smtpHost.isNotBlank(),
                    onClick = {
                        onAccountConnected(buildCandidate(), emptyList())
                    },
                ) {
                    Text(appString(R.string.wizard_save_offline))
                }
                Button(
                    enabled = !verifying &&
                        emailAddress.contains('@') &&
                        imapHost.isNotBlank() &&
                        smtpHost.isNotBlank() &&
                        (password.isNotBlank() || oauthToken.isNotBlank()),
                    onClick = {
                        val candidate = buildCandidate()
                        verifying = true
                        errorMsg = null
                        scope.launch {
                            val testRes = DirectMailClient.testConnection(candidate)
                            if (!testRes.ok) {
                                verifying = false
                                errorMsg = appRes.getString(R.string.wizard_verify_failed_fmt, testRes.statusMessage)
                                return@launch
                            }
                            val syncRes = DirectMailClient.syncInbox(candidate, maxMessages = 20)
                            verifying = false
                            val finalAccount = if (syncRes.ok) {
                                candidate.copy(lastSyncedMillis = System.currentTimeMillis())
                            } else {
                                candidate
                            }
                            onAccountConnected(finalAccount, syncRes.messages)
                        }
                    },
                ) {
                    if (verifying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(appString(if (verifying) R.string.wizard_verifying else R.string.btn_verify_and_link))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !verifying, onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_cancel))
            }
        },
    )
}
