package com.krillion.habits

import com.krillion.core.common.Entry
import java.time.LocalDate

// Settings before a revision are immutable. Several edits today share a single boundary.
internal fun Entry.revise(values: List<String>, today: LocalDate): Entry {
    val previous = fields.drop(4)
    val snapshot = if (date < today && previous.lastOrNull()?.substringBefore('|') != today.toString())
        listOf("$today|$goal|${this[2]}|${this[3]}") else emptyList()
    return copy(fields = values + previous + snapshot)
}

private fun Entry.snapshot(day: LocalDate): List<String>? {
    if (fields.size <= 4) return null
    val boundary = day.toString()
    return fields.asSequence().drop(4).firstOrNull { it.substringBefore('|') > boundary }?.split('|')
}

internal fun Entry.goalAt(day: LocalDate) = snapshot(day)?.getOrNull(1)?.toIntOrNull() ?: goal
internal fun Entry.scheduled(day: LocalDate): Boolean {
    if (day < date) return false
    val then = snapshot(day)
    return (then?.getOrNull(3) ?: this[3]) != "1" && day.dayOfWeek.value.toString() in (then?.getOrNull(2) ?: this[2])
}
internal val Entry.goal get() = this[1].toIntOrNull() ?: 1

internal fun streaks(habit: Entry, today: LocalDate, counts: Map<LocalDate, Int>): Pair<Int, Int> {
    var current = 0
    var best = 0
    var date = habit.date
    while (date <= today) {
        if (habit.scheduled(date)) {
            if ((counts[date] ?: 0) >= habit.goalAt(date)) current++ else if (date != today) current = 0
            best = maxOf(best, current)
        }
        date = date.plusDays(1)
    }
    return current to best
}

internal fun recordCounts(rows: List<Entry>) = rows.filter { it.type == "count" }
    .groupBy { it.ref }.mapValues { (_, list) ->
        list.groupBy { it.date }.mapValues { (_, day) -> day.sumOf { it[0].toInt() }.coerceAtLeast(0) }
    }
