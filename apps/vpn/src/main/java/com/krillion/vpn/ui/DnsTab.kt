package com.krillion.vpn.ui

import android.content.Intent
import android.net.ConnectivityManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.components.*
import com.krillion.core.designsystem.locale.appString
import com.krillion.vpn.R
import com.krillion.vpn.VpnViewModel
import com.krillion.vpn.data.*
import com.krillion.vpn.model.*
import kotlinx.coroutines.launch

@Composable
internal fun DnsTab(vm: VpnViewModel, shield: VpnShieldConfig, modifier: Modifier) {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(ConnectivityManager::class.java) }
    var link by remember { mutableStateOf(cm?.getLinkProperties(cm.activeNetwork)) }
    DisposableEffect(cm) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onLinkPropertiesChanged(network: android.net.Network, props: android.net.LinkProperties) { link = props }
            override fun onLost(network: android.net.Network) { link = null }
        }
        runCatching { cm?.registerDefaultNetworkCallback(callback) }
        onDispose { runCatching { cm?.unregisterNetworkCallback(callback) } }
    }
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var scores by remember { mutableStateOf(emptyList<DnsSample>()) }
    var primary by remember(shield.customDnsPrimary) { mutableStateOf(shield.customDnsPrimary) }
    var secondary by remember(shield.customDnsSecondary) { mutableStateOf(shield.customDnsSecondary) }
    val ips = link?.dnsServers.orEmpty().mapNotNull { it.hostAddress }
    val providers = DnsPreset.entries.filter { it != DnsPreset.CUSTOM }
    fun custom(ip: String, fallback: String) = vm.updateShield {
        it.copy(dnsPreset = DnsPreset.CUSTOM, customDnsPrimary = ip, customDnsSecondary = fallback,
            level = ShieldLevel.STANDARD, overrideTunnelDns = true)
    }
    LazyColumn(modifier, contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            KrillionBundledCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(appString(R.string.dns_current), style = MaterialTheme.typography.titleMedium)
                    Text(link?.interfaceName ?: "—")
                    Text(ips.joinToString(" • ").ifBlank { "—" })
                    if (Build.VERSION.SDK_INT >= 28) {
                        val provider = link?.privateDnsServerName
                        Text(appString(R.string.dns_private) + " • " + (provider ?: if (link?.isPrivateDnsActive == true)
                            appString(R.string.dns_active) else "—"))
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent("android.settings.PRIVATE_DNS_SETTINGS")) }
                                .onFailure { runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) } }
                        }) { Text(appString(R.string.dns_settings)) }
                    }
                }
            }
        }
        item {
            KrillionSectionHeader(title = appString(R.string.dns_bench))
            Text(appString(R.string.dns_probe_info), style = MaterialTheme.typography.bodySmall)
            Button(enabled = !running, onClick = {
                scope.launch {
                    running = true
                    scores = emptyList()
                    try {
                        scores = benchmark(ips + providers.map { it.primary } +
                            listOf("1.1.1.1", "8.8.8.8", primary.trim(), secondary.trim()))
                    } finally { running = false }
                }
            }) { Text(appString(R.string.dns_run)) }
            if (running) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        items(scores, key = { it.ip }) { row ->
            val peak = scores.maxOfOrNull { it.median ?: 0 }?.coerceAtLeast(1) ?: 1
            KrillionBundledCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.ip, style = MaterialTheme.typography.titleSmall)
                    val ms = row.median
                    Text((if (ms == null) appString(R.string.dns_timeout) else "$ms ms") + " • ${row.times.size}/3")
                    if (ms != null) {
                        LinearProgressIndicator(progress = { ms.toFloat() / peak }, modifier = Modifier.fillMaxWidth())
                        TextButton(onClick = { custom(row.ip, "") }) {
                            Text(appString(if (shield.overrideTunnelDns && shield.effectiveDnsServers().first() == row.ip)
                                R.string.dns_selected else R.string.dns_apply))
                        }
                    }
                }
            }
        }
        item {
            KrillionSectionHeader(title = appString(R.string.dns_tunnel))
            KrillionSwitchRow(title = appString(R.string.dns_override),
                subtitle = shield.effectiveDnsServers().joinToString(), checked = shield.overrideTunnelDns,
                onCheckedChange = { value -> vm.updateShield { it.copy(overrideTunnelDns = value, level = ShieldLevel.STANDARD) } })
            Text(appString(R.string.next_connect), style = MaterialTheme.typography.bodySmall)
            KrillionDropdownSelector(
                items = providers + if (shield.customDnsPrimary.isNotBlank()) listOf(DnsPreset.CUSTOM) else emptyList(),
                selectedItem = shield.dnsPreset,
                itemLabel = { preset -> appString(when (preset) {
                    DnsPreset.QUAD9 -> R.string.dns_quad9
                    DnsPreset.ADGUARD -> R.string.dns_adguard
                    DnsPreset.MULLVAD_ADBLOCK -> R.string.dns_mullvad
                    DnsPreset.CLOUDFLARE_MALWARE -> R.string.dns_cloudflare
                    DnsPreset.CUSTOM -> R.string.dns_custom
                }) },
                onSelect = { preset -> vm.updateShield { it.copy(dnsPreset = preset, level = ShieldLevel.STANDARD, overrideTunnelDns = true) } },
                fillWidth = true,
            )
        }
        item {
            OutlinedTextField(primary, { primary = it.trim() }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(appString(R.string.field_dns_primary)) })
            OutlinedTextField(secondary, { secondary = it.trim() }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(appString(R.string.field_dns_secondary)) })
            Button(onClick = { custom(primary, secondary) },
                enabled = numericAddress(primary) && (secondary.isBlank() || numericAddress(secondary))) {
                Text(appString(R.string.dns_apply))
            }
        }
    }
}
