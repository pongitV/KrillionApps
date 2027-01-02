package com.krillion.clock

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.krillion.clock.model.AlarmItem
import com.krillion.core.designsystem.locale.appString
import java.time.LocalTime
import java.time.Duration

internal fun bedDays(days: Set<Int>, beforeMidnight: Boolean): Set<Int> =
    if (!beforeMidnight) days else days.map { if (it == 1) 7 else it - 1 }.toSet()

@Composable
internal fun SleepRoutine(alarms: List<AlarmItem>, hour: Int, minute: Int, close: () -> Unit,
    save: (AlarmItem, AlarmItem) -> Unit) {
    val wake = LocalTime.of(hour, minute)
    val old = alarms.find { it.id == "routine-wake" }
    val oldBed = alarms.find { it.id == "routine-bed" }
    var days by remember { mutableStateOf(old?.repeatDays ?: (1..5).toSet()) }
    var challenge by remember { mutableStateOf(old?.requireMathChallenge ?: false) }
    var duration by remember { mutableIntStateOf(if (old != null && oldBed != null)
        ((old.hour * 60 + old.minute - oldBed.hour * 60 - oldBed.minute + 1440) % 1440).coerceIn(60,900) else 480) }
    val bed = wake.minusMinutes(duration.toLong())
    AlertDialog(onDismissRequest = close, title = { Text(appString(R.string.routine)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(appString(R.string.routine_info))
                Text(appString(R.string.routine_hours) + " · " + "%d:%02d".format(duration/60,duration%60))
                Slider(duration.toFloat(), { duration = (it/15f).toInt()*15 }, valueRange = 60f..900f, steps = 55)
                Text(appString(R.string.routine_bed) + " · $bed", style = MaterialTheme.typography.titleMedium)
                Text(appString(R.string.routine_wake) + " · $wake", style = MaterialTheme.typography.titleMedium)
                Text(appString(R.string.routine_days))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    appString(R.string.routine_label).split("/").forEachIndexed { i, day ->
                        val n = i + 1
                        FilterChip(n in days, { days = if (n in days) days - n else days + n }, label = { Text(day) })
                    }
                }
                FilterChip(challenge, { challenge = !challenge }, label = { Text(appString(R.string.routine_smart)) })
            }
        }, confirmButton = {
            val bedLabel = appString(R.string.routine_bed)
            val wakeLabel = appString(R.string.routine_wake)
            TextButton({
                save((oldBed ?: AlarmItem("routine-bed",bed.hour,bed.minute,bedLabel)).copy(
                    hour = bed.hour, minute = bed.minute, repeatDays = bedDays(days,bed > wake), enabled = true),
                    (old ?: AlarmItem("routine-wake",hour,minute,wakeLabel)).copy(
                        hour = hour, minute = minute, repeatDays = days, requireMathChallenge = challenge, enabled = true))
            }, enabled = days.isNotEmpty()) { Text(appString(R.string.routine_save)) }
        }, dismissButton = { TextButton(close) { Text(appString(android.R.string.cancel)) } })
}
