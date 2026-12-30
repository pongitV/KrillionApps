package com.krillion.tasks

import com.krillion.core.common.KrillionFilterItem
import com.krillion.tasks.data.KrillionTasksCalendarFilter
import com.krillion.tasks.model.TaskItem
import com.krillion.tasks.model.TaskList
import com.krillion.tasks.model.TaskPriority
import com.krillion.tasks.model.TaskQuickFilter
import com.krillion.tasks.model.TaskRecurrence
import com.krillion.tasks.model.TaskSortOrder
import com.krillion.tasks.model.TaskSubItem
import com.krillion.tasks.model.TasksDatabase
import com.krillion.tasks.model.TasksEngine
import com.krillion.tasks.model.TasksJsonCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class TasksEngineTest {
    @Test
    fun filtersByCompletionQuickFilterListTagAndQuery() {
        val today = LocalDate.of(2026, 12, 3).toEpochDay()
        val tasks = listOf(
            TaskItem(
                id = "1",
                title = "Pay rent",
                listId = "home",
                tags = listOf("finance"),
                priority = TaskPriority.URGENT,
                dueDateEpochDay = today,
            ),
            TaskItem(
                id = "2",
                title = "Buy groceries",
                listId = "home",
                tags = listOf("errands"),
                priority = TaskPriority.LOW,
                dueDateEpochDay = today + 3,
            ),
            TaskItem(
                id = "3",
                title = "Archived task",
                completed = true,
            ),
        )

        val todayOnly = TasksEngine.filterTasks(
            tasks = tasks,
            showCompleted = false,
            quickFilter = TaskQuickFilter.TODAY,
            todayEpochDay = today,
        )
        assertEquals(listOf("1"), todayOnly.map { it.id })

        val homeSorted = TasksEngine.filterTasks(
            tasks = tasks,
            showCompleted = false,
            selectedListId = "home",
            sortOrder = TaskSortOrder.PRIORITY_DESC,
        )
        assertEquals(listOf("1", "2"), homeSorted.map { it.id })

        val tagSearch = TasksEngine.filterTasks(
            tasks = tasks,
            showCompleted = false,
            selectedTag = "finance",
            query = "rent",
        )
        assertEquals(listOf("1"), tagSearch.map { it.id })
    }

    @Test
    fun spawnsNextOccurrenceWithResetSubtasks() {
        val baseDay = LocalDate.of(2026, 12, 3).toEpochDay()
        val original = TaskItem(
            title = "Water plants",
            recurrence = TaskRecurrence.WEEKLY,
            dueDateEpochDay = baseDay,
            completed = true,
            subtasks = listOf(TaskSubItem(text = "Living room", completed = true)),
        )

        val next = TasksEngine.spawnNextOccurrence(original, nowMillis = 999L, todayEpochDay = baseDay)
        assertNotNull(next)
        assertEquals(baseDay + 7L, next!!.dueDateEpochDay)
        assertFalse(next.completed)
        assertFalse(next.subtasks.first().completed)

        val customTask = original.copy(
            recurrence = TaskRecurrence.CUSTOM_DAYS,
            customRecurrenceDays = 5,
            focusedMinutes = 25,
        )
        val nextCustom = TasksEngine.spawnNextOccurrence(customTask, nowMillis = 1000L, todayEpochDay = baseDay)
        assertEquals(baseDay + 5L, nextCustom!!.dueDateEpochDay)
        assertEquals(0, nextCustom.focusedMinutes)

        val prioFilter = KrillionFilterItem(id = "hi", label = "High+", rule = "priority:URGENT,HIGH")
        assertTrue(TasksEngine.matchesCustomFilter(TaskItem(title = "T", priority = TaskPriority.HIGH), prioFilter, baseDay))
        assertFalse(TasksEngine.matchesCustomFilter(TaskItem(title = "T", priority = TaskPriority.LOW), prioFilter, baseDay))
    }

    @Test
    fun parsesSharedChecklistTextIntoTaskWithSubtasks() {
        val parsed = TasksEngine.parseSharedTextToTask(
            title = "Market List",
            body = "- [ ] Bread\n- [x] Milk\n- Coffee",
        )
        assertEquals("Market List", parsed.title)
        assertEquals(3, parsed.subtasks.size)
        assertEquals("Bread", parsed.subtasks[0].text)
        assertEquals("Coffee", parsed.subtasks[2].text)
    }

    @Test
    fun exportsMarkdownAndRoundTripsJsonDatabase() {
        val db = TasksDatabase(
            lists = listOf(TaskList(id = "l1", name = "Work")),
            tasks = listOf(
                TaskItem(
                    id = "t1",
                    title = "Ship FOSS release",
                    notes = "Tag v0.1.0",
                    listId = "l1",
                    tags = listOf("release", "foss"),
                    priority = TaskPriority.HIGH,
                    recurrence = TaskRecurrence.MONTHLY,
                    subtasks = listOf(TaskSubItem(id = "s1", text = "Run tests", completed = true)),
                ),
            ),
        )
        val encoded = TasksJsonCodec.encode(db)
        val decoded = TasksJsonCodec.decode(encoded)
        assertEquals(1, decoded.lists.size)
        assertEquals(1, decoded.tasks.size)
        assertEquals(TaskRecurrence.MONTHLY, decoded.tasks.first().recurrence)

        val md = TasksEngine.toMarkdown(decoded.tasks.first(), listName = "Work")
        assertTrue(md.contains("# Ship FOSS release"))
        assertTrue(md.contains("- [x] Run tests"))
        assertTrue(md.contains("#release"))
    }

    @Test
    fun calendarBridgeIncludesOnlyActiveScheduledOrRepeatingTasks() {
        val today = LocalDate.of(2026, 12, 30).toEpochDay()
        val tasks = listOf(
            TaskItem(id = "due", title = "Dentist", dueDateEpochDay = today, completed = false),
            TaskItem(id = "rep", title = "Stretch", recurrence = TaskRecurrence.DAILY, completed = false),
            TaskItem(id = "rep-custom", title = "Water", recurrence = TaskRecurrence.CUSTOM_DAYS, customRecurrenceDays = 3, dueDateEpochDay = today),
            TaskItem(id = "done", title = "Done task", dueDateEpochDay = today, completed = true),
            TaskItem(id = "plain", title = "Unscheduled note", dueDateEpochDay = null, recurrence = TaskRecurrence.NONE, completed = false),
        )
        val exported = KrillionTasksCalendarFilter.extractScheduledActiveTasks(tasks)
        assertEquals(setOf("due", "rep", "rep-custom"), exported.map { it.id }.toSet())
        assertEquals(3, exported.first { it.id == "rep-custom" }.customRecurrenceDays)
    }

    @Test
    fun widgetBarHelpersFormatPriorityAndDueBadges() {
        val today = LocalDate.of(2026, 12, 30).toEpochDay()
        assertEquals(0xFFEF4444.toInt(), com.krillion.tasks.widget.TasksWidgetProvider.priorityBarColor(TaskPriority.URGENT))
        assertEquals(0xFFFF6D1A.toInt(), com.krillion.tasks.widget.TasksWidgetProvider.priorityBarColor(TaskPriority.HIGH))
        assertEquals(0xFF38BDF8.toInt(), com.krillion.tasks.widget.TasksWidgetProvider.priorityBarColor(TaskPriority.MEDIUM))
        assertEquals(0xFF94A3B8.toInt(), com.krillion.tasks.widget.TasksWidgetProvider.priorityBarColor(TaskPriority.LOW))

        assertEquals("" to false, com.krillion.tasks.widget.TasksWidgetProvider.formatDuePill(null, today, "Today", "Overdue"))
        assertEquals("Overdue" to true, com.krillion.tasks.widget.TasksWidgetProvider.formatDuePill(today - 1, today, "Today", "Overdue"))
        assertEquals("Today" to false, com.krillion.tasks.widget.TasksWidgetProvider.formatDuePill(today, today, "Today", "Overdue"))
        assertEquals("02/01" to false, com.krillion.tasks.widget.TasksWidgetProvider.formatDuePill(today + 3, today, "Today", "Overdue"))
    }
}
