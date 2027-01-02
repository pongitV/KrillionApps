package com.krillion.habits

import android.content.Context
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
    var listMode by rememberSaveable { mutableIntStateOf(0) }
    val archived = listMode == 2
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

    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); today = LocalDate.now() } }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val day = chosen?.let(LocalDate::parse) ?: today
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val labels = appString(R.string.feelings).split("/")
    fun feeling(row: Entry) = row[2].toIntOrNull()?.let { labels.getOrNull(it) } ?: row[2]
    val tabs = listOf(JournalTab(R.string.today, Icons.Outlined.CheckCircleOutline),
        JournalTab(R.string.mood, Icons.Outlined.FavoriteBorder), JournalTab(R.string.history, Icons.Outlined.History),
        JournalTab(R.string.stats, Icons.Outlined.BarChart))
    JournalScreen(state, tabs, appString(R.string.privacy), BuildConfig.VERSION_NAME, appString(R.string.error)) { tab, rows ->
        val habits = rows.filter { it.type == "habit" }
        val counts = recordCounts(rows)
        val visible = habits.filter {
            when (listMode) {
                0 -> it.scheduled(day)
                1 -> it[3] != "1"
                else -> it[3] == "1"
            }
        }
        if (tab < 2) item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton({ chosen = day.minusDays(1).toString() }) { Icon(Icons.Outlined.ChevronLeft, appString(R.string.back)) }
                TextButton({ chosen = null }) { Text(if (day == today) appString(R.string.today) + " · $day" else day.toString()) }
                IconButton({ chosen = day.plusDays(1).toString() }, enabled = day < today) { Icon(Icons.Outlined.ChevronRight, appString(R.string.next)) }
            }
        }
        when (tab) {
            0 -> {
                item {
                    val done = visible.count { (counts[it.ref]?.get(day) ?: 0) >= it.goalAt(day) }
                    JournalCard {
                        if (listMode == 0) {
                            Text(appString(R.string.completed, done, visible.size), style = MaterialTheme.typography.titleLarge)
                            LinearProgressIndicator({ done.toFloat() / visible.size.coerceAtLeast(1) }, Modifier.fillMaxWidth())
                        }
                        JournalChoices(listOf(appString(R.string.planned), appString(R.string.all), appString(R.string.archived)), listMode) { listMode = it }
                        Row {
                            Button({ editing = Entry("habit", UUID.randomUUID().toString(), listOf("", "1", "1234567", "0"), day) }) {
                                Text(appString(R.string.add))
                            }
                        }
                    }
                }
                items(visible, key = { it.id }) { h ->
                    val value = counts[h.ref]?.get(day) ?: 0
                    JournalCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(h[0], Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            IconButton({ editing = h }) { Icon(Icons.Outlined.Edit, appString(R.string.edit)) }
                        }
                        if (!archived && h.scheduled(day)) {
                            val dayGoal = h.goalAt(day)
                            val (current, best) = streaks(h, day, counts[h.ref].orEmpty())
                            Text(appString(R.string.streak, current, best), style = MaterialTheme.typography.bodySmall)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                fun change(n: Int) = save(Entry("count", h.ref, listOf(n.toString(), h[0]), day))
                                IconButton({ change(-1) }, enabled = value > 0) { Icon(Icons.Outlined.Remove, appString(R.string.minus)) }
                                LinearProgressIndicator({ (value.toFloat()/dayGoal).coerceAtMost(1f) }, Modifier.weight(1f))
                                Text("  $value / $dayGoal")
                                FilledIconButton({ change(1) }) { Icon(Icons.Outlined.Add, appString(R.string.plus)) }
                            }
                        } else if (archived) TextButton({ save(h.revise(h.fields.take(3) + "0", today)) }) { Text(appString(R.string.restore)) }
                        else Text(appString(R.string.rest))
                    }
                }
            }
            1 -> {
                item { key(day) { MoodForm(day, labels) { save(it) } } }
                items(rows.filter { it.type == "mood" && it.date == day }, key = { it.id }) { row ->
                    MoodCard(row, feeling(row)) { deleting = row }
                }
            }
            2 -> {
                item {
                    OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text(appString(R.string.search)) })
                    JournalChoices(appString(R.string.filter).split("/"), filter) { filter = it }
                }
                val log = rows.filter { row ->
                    (row.type == "count" && filter != 2 || row.type == "mood" && filter != 1) &&
                        (row.fields.joinToString(" ") + row.stamp() + if (row.type == "mood") feeling(row) else "").contains(query, true)
                }.sortedByDescending { it.date }
                if (log.isEmpty()) item { Text(appString(R.string.empty)) }
                items(log, key = { it.id }) { row ->
                    if (row.type == "mood") MoodCard(row, feeling(row)) { deleting = row }
                    else ListItem(headlineContent = { Text(row[1]) }, supportingContent = { Text(row.stamp()) },
                        trailingContent = { Text(if (row[0] == "1") "+1" else "−1") })
                }
            }
            else -> {
                val moods = rows.filter { it.type == "mood" }
                item {
                    JournalCard {
                        Text(appString(R.string.records), style = MaterialTheme.typography.titleMedium)
                        Text(appString(R.string.checkins, moods.size))
                        moods.groupingBy { feeling(it) }.eachCount().toList().sortedByDescending { it.second }.forEach { (name, n) ->
                            Text("$name · $n")
                            LinearProgressIndicator({ n.toFloat() / moods.size }, Modifier.fillMaxWidth())
                        }
                    }
                }
                items(habits, key = { it.id }) { h ->
                    val values = counts[h.ref].orEmpty()
                    val days = (29 downTo 0).map { today.minusDays(it.toLong()) }
                    val (current, best) = streaks(h, today, values)
                    JournalCard {
                        Text(h[0], style = MaterialTheme.typography.titleMedium)
                        Text(appString(R.string.streak, current, best))
                        val active = days.filter(h::scheduled)
                        Text(appString(R.string.month) + " · ${active.count { (values[it] ?: 0) >= h.goalAt(it) }}/${active.size}")
                        Row(Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom) {
                            days.forEach { d ->
                                val amount = ((values[d] ?: 0).toFloat()/h.goalAt(d)).coerceIn(.06f, 1f)
                                Box(Modifier.weight(1f).fillMaxHeight(amount).background(if (h.scheduled(d)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                            }
                        }
                    }
                }
            }
        }
    }
    editing?.let { h ->
        var name by remember { mutableStateOf(h[0]) }
        var goal by remember { mutableStateOf(h[1]) }
        var repeat by remember { mutableStateOf(h[2]) }
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(appString(if (h[0].isEmpty()) R.string.add else R.string.edit)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it.take(90) }, label = { Text(appString(R.string.name)) })
                    OutlinedTextField(goal, { goal = it.filter(Char::isDigit).take(4) }, label = { Text(appString(R.string.goal)) })
                    Text(appString(R.string.days_label))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        appString(R.string.days).split("/").forEachIndexed { i, label ->
                            val n = (i+1).toString()
                            FilterChip(n in repeat, { repeat = if (n in repeat) repeat.replace(n, "") else repeat+n }, label = { Text(label) })
                        }
                    }
                    if (h.date < today && h[0].isNotBlank()) Text(appString(R.string.revision))
                    if (h[0].isNotBlank() && h[3] != "1") TextButton({ save(h.revise(h.fields.take(3) + "1", today)); editing = null }) { Text(appString(R.string.archive)) }
                }
            }, confirmButton = {
                Button({ save(h.revise(listOf(name.trim(), goal, repeat, h[3]), today))
                    listMode = if (h[3] == "1") 2 else if (day.dayOfWeek.value.toString() in repeat) 0 else 1
                    editing = null },
                    enabled = name.isNotBlank() && (goal.toIntOrNull() ?: 0) > 0 && repeat.isNotEmpty()) { Text(appString(R.string.save)) }
            }, dismissButton = { TextButton({ editing = null }) { Text(appString(R.string.cancel)) } })
    }
}

@Composable
private fun MoodForm(day: LocalDate, labels: List<String>, onSave: (Entry) -> Unit) {
    var p by rememberSaveable { mutableIntStateOf(1) }
    var e by rememberSaveable { mutableIntStateOf(1) }
    var feeling by rememberSaveable { mutableIntStateOf(-1) }
    var custom by rememberSaveable { mutableStateOf("") }
    var context by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    JournalCard {
        Text(appString(R.string.how), style = MaterialTheme.typography.headlineSmall)
        JournalChoices(appString(R.string.pleasant).split("/"), p) { p = it; feeling = -1 }
        JournalChoices(appString(R.string.energy).split("/"), e) { e = it; feeling = -1 }
        val start = (p*3+e)*3
        val palette = listOf(Color(0xff6094d2), Color(0xffc97478), Color(0xffdc7155),
            Color(0xff87999d), Color(0xff958cc6), Color(0xffb9956d),
            Color(0xff4ba68b), Color(0xff89b85d), Color(0xffefb740))
        Box(Modifier.fillMaxWidth().height(7.dp).background(palette[p*3+e], MaterialTheme.shapes.small))
        JournalChoices(labels.drop(start).take(3), feeling) { feeling = it; custom = "" }
        OutlinedTextField(custom, { custom = it; feeling = -1 }, Modifier.fillMaxWidth(), label = { Text(appString(R.string.custom)) })
        OutlinedTextField(context, { context = it }, Modifier.fillMaxWidth(), label = { Text(appString(R.string.context)) })
        OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text(appString(R.string.notes)) })
        Button({
            onSave(Entry("mood", "", listOf(p.toString(), e.toString(), if (feeling >= 0) (start+feeling).toString() else custom.trim(), context, notes), day))
            feeling = -1; custom = ""; context = ""; notes = ""
        }, enabled = feeling >= 0 || custom.isNotBlank()) { Text(appString(R.string.entry)) }
    }
}

@Composable
private fun MoodCard(row: Entry, feeling: String, delete: () -> Unit) {
    JournalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(feeling, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton(delete) { Icon(Icons.Outlined.DeleteOutline, appString(R.string.remove)) }
        }
        Text(row.stamp(), style = MaterialTheme.typography.labelMedium)
        Text(appString(R.string.pleasant).split("/")[row[0].toInt()] + " · " + appString(R.string.energy).split("/")[row[1].toInt()])
        if (row[3].isNotBlank()) Text(row[3])
        if (row[4].isNotBlank()) Text(row[4])
    }
}
