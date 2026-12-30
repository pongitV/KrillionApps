package com.krillion.vpn.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.KrillionQrCode
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.locale.appString
import com.krillion.vpn.R
import com.krillion.vpn.model.AmneziaParams
import com.krillion.vpn.model.VpnProfile
import com.krillion.vpn.model.WireGuardConfigEngine

@Composable
internal fun ProfileEditorDialog(
    initial: VpnProfile?,
    onGenerateKeyPair: () -> Pair<String, String>,
    onGeneratePsk: () -> String,
    onDismiss: () -> Unit,
    onSave: (VpnProfile) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    com.krillion.core.designsystem.components.KrillionSecureScreenEffect(enabled = true)
    var country by remember(initial) { mutableStateOf(initial?.countryLabel.orEmpty()) }
    var privateKey by remember(initial) { mutableStateOf(initial?.privateKey.orEmpty()) }
    var address by remember(initial) { mutableStateOf(initial?.address ?: "10.2.0.2/32") }
    var dns by remember(initial) { mutableStateOf(initial?.dns ?: "9.9.9.9") }
    var mtu by remember(initial) { mutableStateOf(initial?.mtu?.toString().orEmpty()) }
    var peerPub by remember(initial) { mutableStateOf(initial?.peerPublicKey.orEmpty()) }
    var psk by remember(initial) { mutableStateOf(initial?.presharedKey.orEmpty()) }
    var endpoint by remember(initial) { mutableStateOf(initial?.endpoint.orEmpty()) }
    var allowedIps by remember(initial) { mutableStateOf(initial?.allowedIps ?: "0.0.0.0/0, ::/0") }
    var keepalive by remember(initial) { mutableStateOf((initial?.persistentKeepalive ?: 25).toString()) }
    var isMultiHop by remember(initial) { mutableStateOf(initial?.isMultiHop ?: false) }
    var entryHop by remember(initial) { mutableStateOf(initial?.entryHopLabel.orEmpty()) }
    var showAmnezia by remember(initial) { mutableStateOf(initial?.amnezia?.isActive ?: false) }
    var jc by remember(initial) { mutableStateOf(initial?.amnezia?.jc.orEmpty()) }
    var jmin by remember(initial) { mutableStateOf(initial?.amnezia?.jmin.orEmpty()) }
    var jmax by remember(initial) { mutableStateOf(initial?.amnezia?.jmax.orEmpty()) }
    var s1 by remember(initial) { mutableStateOf(initial?.amnezia?.s1.orEmpty()) }
    var s2 by remember(initial) { mutableStateOf(initial?.amnezia?.s2.orEmpty()) }
    var h1 by remember(initial) { mutableStateOf(initial?.amnezia?.h1.orEmpty()) }
    var h2 by remember(initial) { mutableStateOf(initial?.amnezia?.h2.orEmpty()) }
    var h3 by remember(initial) { mutableStateOf(initial?.amnezia?.h3.orEmpty()) }
    var h4 by remember(initial) { mutableStateOf(initial?.amnezia?.h4.orEmpty()) }

    val canSave = name.isNotBlank() && privateKey.isNotBlank() && address.isNotBlank() &&
        peerPub.isNotBlank() && endpoint.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(if (initial == null) R.string.dialog_new_profile else R.string.dialog_edit_profile)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(appString(R.string.field_profile_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it },
                    label = { Text(appString(R.string.field_country_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val (priv, _) = onGenerateKeyPair()
                            privateKey = priv
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(appString(R.string.btn_generate_keys), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { psk = onGeneratePsk() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(appString(R.string.btn_generate_psk), maxLines = 1)
                    }
                }
                OutlinedTextField(
                    value = privateKey,
                    onValueChange = { privateKey = it },
                    label = { Text(appString(R.string.field_private_key)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(appString(R.string.field_address)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = dns,
                    onValueChange = { dns = it },
                    label = { Text(appString(R.string.field_dns)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = mtu,
                    onValueChange = { mtu = it.filter(Char::isDigit).take(4) },
                    label = { Text(appString(R.string.field_mtu)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = peerPub,
                    onValueChange = { peerPub = it },
                    label = { Text(appString(R.string.field_peer_public_key)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = psk,
                    onValueChange = { psk = it },
                    label = { Text(appString(R.string.field_preshared_key)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = { Text(appString(R.string.field_endpoint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = allowedIps,
                    onValueChange = { allowedIps = it },
                    label = { Text(appString(R.string.field_allowed_ips)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = keepalive,
                    onValueChange = { keepalive = it.filter(Char::isDigit).take(4) },
                    label = { Text(appString(R.string.field_keepalive)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(appString(R.string.toggle_multihop), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    KrillionSwitch(checked = isMultiHop, onCheckedChange = { isMultiHop = it })
                }
                if (isMultiHop) {
                    OutlinedTextField(
                        value = entryHop,
                        onValueChange = { entryHop = it },
                        label = { Text(appString(R.string.field_entry_hop)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(appString(R.string.toggle_amnezia), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    KrillionSwitch(checked = showAmnezia, onCheckedChange = { showAmnezia = it })
                }
                if (showAmnezia) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = jc, onValueChange = { jc = it }, label = { Text("Jc") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = jmin, onValueChange = { jmin = it }, label = { Text("Jmin") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = jmax, onValueChange = { jmax = it }, label = { Text("Jmax") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = s1, onValueChange = { s1 = it }, label = { Text("S1") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = s2, onValueChange = { s2 = it }, label = { Text("S2") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = h1, onValueChange = { h1 = it }, label = { Text("H1") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = h2, onValueChange = { h2 = it }, label = { Text("H2") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = h3, onValueChange = { h3 = it }, label = { Text("H3") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = h4, onValueChange = { h4 = it }, label = { Text("H4") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    val saved = VpnProfile(
                        id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                        name = name.trim(),
                        countryLabel = country.trim(),
                        isFavorite = initial?.isFavorite ?: false,
                        isMultiHop = isMultiHop,
                        entryHopLabel = entryHop.trim(),
                        privateKey = privateKey.trim(),
                        address = address.trim(),
                        dns = dns.trim().ifBlank { "9.9.9.9" },
                        mtu = mtu.toIntOrNull()?.coerceIn(1200, 1500),
                        peerPublicKey = peerPub.trim(),
                        presharedKey = psk.trim(),
                        endpoint = endpoint.trim(),
                        allowedIps = allowedIps.trim().ifBlank { "0.0.0.0/0, ::/0" },
                        persistentKeepalive = keepalive.toIntOrNull()?.coerceIn(0, 3600),
                        amnezia = if (showAmnezia) {
                            AmneziaParams(jc, jmin, jmax, s1, s2, h1, h2, h3, h4)
                        } else {
                            AmneziaParams()
                        },
                        createdAtMillis = initial?.createdAtMillis ?: System.currentTimeMillis(),
                    )
                    onSave(saved)
                },
            ) {
                Text(appString(R.string.btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.btn_cancel))
            }
        },
    )
}

@Composable
internal fun ImportConfigPasteDialog(
    onDismiss: () -> Unit,
    onImport: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var rawConfig by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_paste_config)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(appString(R.string.field_profile_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rawConfig,
                    onValueChange = { rawConfig = it },
                    label = { Text(appString(R.string.field_raw_config)) },
                    minLines = 6,
                    maxLines = 12,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = rawConfig.isNotBlank(),
                onClick = { onImport(rawConfig, name.trim()) },
            ) {
                Text(appString(R.string.btn_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.btn_cancel))
            }
        },
    )
}

@Composable
internal fun ProfileQrDialog(
    profile: VpnProfile,
    onDismiss: () -> Unit,
) {
    var includePrivKey by remember { mutableStateOf(false) }
    val qrText = remember(profile, includePrivKey) {
        WireGuardConfigEngine.exportWgQuick(profile, includePrivateKey = includePrivKey)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.dialog_qr_title)) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(profile.name, style = MaterialTheme.typography.titleSmall)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = androidx.compose.ui.graphics.Color.White,
                ) {
                    KrillionQrCode(
                        data = qrText,
                        size = 210.dp,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = appString(R.string.toggle_include_privkey),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    KrillionSwitch(checked = includePrivKey, onCheckedChange = { includePrivKey = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.btn_close))
            }
        },
    )
}

@Composable
internal fun DomainRuleDialog(
    isBlock: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var domain by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(appString(if (isBlock) R.string.dialog_add_domain_block else R.string.dialog_add_domain_allow))
        },
        text = {
            OutlinedTextField(
                value = domain,
                onValueChange = { domain = it },
                label = { Text(appString(R.string.field_domain)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                enabled = domain.contains('.') && domain.trim().length >= 4,
                onClick = { onConfirm(domain.trim()) },
            ) {
                Text(appString(R.string.btn_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.btn_cancel))
            }
        },
    )
}
