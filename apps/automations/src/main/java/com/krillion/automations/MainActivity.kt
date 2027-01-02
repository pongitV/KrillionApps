package com.krillion.automations

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import com.krillion.core.common.shizuku.KrillionShizukuBridge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.krillion.core.common.Entry
import com.krillion.core.common.LocalJournal
import com.krillion.core.designsystem.app.*
import com.krillion.core.designsystem.components.*
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.locale.LocalAppResources
import kotlinx.coroutines.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.UUID

class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(appState: KrillionAppState, hostContent: @Composable (@Composable () -> Unit) -> Unit) {
        hostContent { Home(appState) }
    }
}

private fun Entry.stamp() = date.toString() + " · " + Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

@Composable
private fun Home(state: KrillionAppState) {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    val res = LocalAppResources.current
    var query by rememberSaveable { mutableStateOf("") }
    var archived by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var deleting by remember { mutableStateOf<Entry?>(null) }
    fun save(entry: Entry, remove: Boolean = false) {
        scope.launch { LocalJournal.put(c, entry, remove) }
    }
    deleting?.let {
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text(appString(R.string.confirm)) },
            confirmButton = { TextButton({ save(it, true); deleting = null }) { Text(appString(R.string.remove)) } },
            dismissButton = { TextButton({ deleting = null }) { Text(appString(R.string.cancel)) } })
    }

    val active by running.collectAsState()
    var usage by remember { mutableStateOf(false) }
    var alert by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        usage = c.canWatchApps()
        KrillionShizukuBridge.init(c.applicationContext)
        KrillionShizukuBridge.refresh(c.applicationContext)
    }
    fun start() {
        if (NotificationManagerCompat.from(c).areNotificationsEnabled()) {
            ContextCompat.startForegroundService(c, Intent(c, Monitor::class.java))
            alert = false
        } else alert = true
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) start() else alert = true }
    @Composable
    fun ToggleMonitor() {
        JournalCard {
            Text(appString(if (active) R.string.active else R.string.inactive), style = MaterialTheme.typography.titleMedium)
            Button({
                if (active) c.stopService(Intent(c, Monitor::class.java))
                else if (Build.VERSION.SDK_INT >= 33 && !NotificationManagerCompat.from(c).areNotificationsEnabled())
                    request.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else start()
            }) { Text(appString(if (active) R.string.stop else R.string.start)) }
            if (alert) TextButton({ c.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)) }) {
                Text(appString(R.string.notifications))
            }
        }
    }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val triggers = appString(R.string.triggers).split("/")
    val actions = appString(R.string.actions).split("/")
    val conditions = appString(R.string.conditions).split("/")
    val statuses = appString(R.string.status).split("/")
    fun summary(row: Entry) = buildString {
        append(if (row[10] == "true") triggers.first() else triggers[row.trigger] + " " + row[2])
        append(" · " + conditions[row[3].toInt()] + "\n" + actions[row.action] + " " + if (row.action in 10..11) row[5].substringAfter('|') else row[5])
    }
    val tabs = listOf(JournalTab(R.string.routines, Icons.Outlined.Bolt), JournalTab(R.string.monitor, Icons.Outlined.Sensors),
        JournalTab(R.string.history, Icons.Outlined.History))
    JournalScreen(state, tabs, appString(R.string.privacy), BuildConfig.VERSION_NAME, appString(R.string.error),
        settings = { KrillionShizukuSettingsCard(benefitDescription = appString(R.string.shizuku)) }) { tab, rows ->
        val rules = rows.filter { it.type == "rule" }
        when (tab) {
            0 -> {
                item { ToggleMonitor() }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({ editing = Entry("rule", UUID.randomUUID().toString(), listOf("", "1", "08:00", "0", "0", "", "1234567", "1")) }) {
                            Text(appString(R.string.add))
                        }
                        FilterChip(archived, { archived = !archived }, label = { Text(appString(R.string.archived)) })
                    }
                }
                items(rules.filter { (it[7] == "2") == archived }, key = { it.id }) { rule ->
                    JournalCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(rule[0], Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            if (!archived) Switch(rule.enabled, { save(rule.copy(fields = rule.fields.take(7) + if (it) "1" else "0")) })
                        }
                        Text(summary(rule))
                        if (rule.trigger == APP && !usage) UsageButton()
                        if ((rule.action >= 3 || rule.trigger == NETWORK) && !KrillionShizukuBridge.isReady()) Text(appString(R.string.shizuku))
                        Row {
                            if (!archived) {
                                TextButton({ scope.launch { c.execute(rule, true) } }) { Text(appString(R.string.run)) }
                                IconButton({ editing = rule }) { Icon(Icons.Outlined.Edit, appString(R.string.edit)) }
                                IconButton({ save(rule.copy(fields = rule.fields.take(7) + "2")) }) { Icon(Icons.Outlined.Archive, appString(R.string.archive)) }
                            } else TextButton({ save(rule.copy(fields = rule.fields.take(7) + "0")) }) { Text(appString(R.string.restore)) }
                        }
                        rows.firstOrNull { it.type == "run" && it.ref == rule.ref }?.let {
                            Text(it.stamp() + " · " + statuses[it[8].toInt()], style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            1 -> {
                item { ToggleMonitor() }
                item { Text(appString(R.string.help)) }
                if (!usage) item { UsageButton() }
                item { KrillionShizukuSettingsCard(benefitDescription = appString(R.string.shizuku)) }
            }
            else -> {
                item {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(appString(R.string.search)) })
                    JournalChoices(appString(R.string.filter).split("/"), filter) { filter = it }
                }
                val log = rows.filter { it.type == "run" && (filter == 0 || it[8].toInt() == filter - 1) &&
                    (it[0] + it.stamp() + summary(it)).contains(query, true) }
                if (log.isEmpty()) item { Text(appString(R.string.empty)) }
                items(log, key = { it.id }) { row ->
                    JournalCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(row[0], Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            IconButton({ deleting = row }) { Icon(Icons.Outlined.DeleteOutline, appString(R.string.remove)) }
                        }
                        Text(row.stamp() + " · " + statuses[row[8].toInt()], color = MaterialTheme.colorScheme.primary)
                        Text(summary(row))
                        if (row[8] == "1") Text(appString(R.string.reason))
                        if (row[8] == "2") Text(appString(R.string.blocked) + " · " + row[9])
                    }
                }
            }
        }
    }
    editing?.let { row ->
        var fields by remember { mutableStateOf(row.fields) }
        fun set(index: Int, value: String) { fields = fields.toMutableList().apply { set(index, value) } }
        val trigger = fields[1].toInt()
        val action = fields[4].toInt()
        @Composable fun field(i: Int, label: Int) {
            OutlinedTextField(fields[i], { set(i, it.take(160)) }, Modifier.fillMaxWidth(),
                label = { Text(appString(label)) }, singleLine = true)
            if (label == R.string.package_label) {
                var show by remember { mutableStateOf(false) }
                TextButton({ show = !show }) { Text(appString(R.string.choose)) }
                if (show) {
                    val apps by produceState<List<Pair<String,String>>>(emptyList()) {
                        value = withContext(Dispatchers.IO) {
                            c.packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                                .map { it.loadLabel(c.packageManager).toString() to it.activityInfo.packageName }
                                .distinctBy { it.second }.sortedBy { it.first }
                        }
                    }
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.height(190.dp)) {
                        items(apps) { (name, pkg) -> TextButton({ set(i, pkg); show = false }) { Text(name) } }
                    }
                }
            }
        }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(appString(if (row[0].isBlank()) R.string.add else R.string.edit)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    field(0, R.string.name)
                    Text(appString(R.string.when_label), style = MaterialTheme.typography.titleMedium)
                    JournalChoices(triggers, trigger) {
                        set(1, it.toString()); set(2, when (it) { CLOCK -> "08:00"; BATTERY -> "20"; else -> "" })
                    }
                    when (trigger) {
                        CLOCK -> field(2, R.string.time)
                        BATTERY -> field(2, R.string.percent)
                        NETWORK -> field(2, R.string.network_name)
                        APP -> { field(2, R.string.package_label); if (!usage) UsageButton() }
                    }
                    Text(appString(R.string.days_label))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        appString(R.string.days).split("/").forEachIndexed { i, d ->
                            val value = (i+1).toString()
                            FilterChip(value in fields[6], { set(6, if (value in fields[6]) fields[6].replace(value, "") else fields[6]+value) }, label = { Text(d) })
                        }
                    }
                    Text(appString(R.string.if_label), style = MaterialTheme.typography.titleMedium)
                    JournalChoices(conditions, fields[3].toInt()) { set(3, it.toString()) }
                    Text(appString(R.string.then_label), style = MaterialTheme.typography.titleMedium)
                    JournalChoices(actions, action) { set(4, it.toString()); set(5, if (it == 2 || it == 5) "50" else "") }
                    when (action) {
                        0 -> field(5, R.string.message)
                        1 -> field(5, R.string.package_label)
                        2, 5 -> field(5, R.string.percent)
                        10, 11 -> {
                            val groups by produceState<List<FreezerGroup>?>(null) {
                                value = runCatching { c.userGroups() }.getOrDefault(emptyList())
                            }
                            Text(appString(R.string.groups_help))
                            if (groups?.isEmpty() == true) Text(appString(R.string.groups_empty))
                            groups.orEmpty().forEach { group ->
                                val picked = fields[5].substringBefore('|') == group.id
                                FilterChip(picked, { set(5, group.id + "|" + group.name) },
                                    label = { Text(group.name + " · " + group.members.size) })
                                if (picked) Text(group.members.joinToString(", "), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        PRIVATE_DNS -> {
                            field(5, R.string.dns_name)
                            Text(appString(R.string.dns_help))
                        }
                    }
                    if (action >= 3 || trigger == NETWORK) Text(appString(R.string.shizuku))
                }
            }, confirmButton = {
                Button({ save(row.copy(fields = fields)); archived = false; editing = null },
                    enabled = fields[0].isNotBlank() && fields[6].isNotEmpty() && validValue(trigger, fields[2], true) && validValue(action, fields[5], false)) {
                    Text(appString(R.string.save))
                }
            }, dismissButton = { TextButton({ editing = null }) { Text(appString(R.string.cancel)) } })
    }
}

@Composable
private fun UsageButton() {
    val context = LocalContext.current
    TextButton({ runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } }) { Text(appString(R.string.usage)) }
}
