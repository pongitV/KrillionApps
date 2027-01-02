package com.krillion.habits

import com.krillion.core.common.Entry
import java.time.LocalDate

internal fun Entry.scheduled(day: LocalDate) = day >= date && day.dayOfWeek.value.toString() in this[2]
internal val Entry.goal get() = this[1].toIntOrNull() ?: 1

internal fun streaks(habit: Entry, today: LocalDate, counts: Map<LocalDate, Int>): Pair<Int, Int> {
    var current = 0
    var best = 0
    var date = habit.date
    while (date <= today) {
        if (habit.scheduled(date)) {
            if ((counts[date] ?: 0) >= habit.goal) current++ else if (date != today) current = 0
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
