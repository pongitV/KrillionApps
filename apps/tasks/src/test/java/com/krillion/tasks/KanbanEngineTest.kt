package com.krillion.tasks

import com.krillion.tasks.model.KanbanColumn
import com.krillion.tasks.model.KanbanEngine
import com.krillion.tasks.model.TaskItem
import com.krillion.tasks.model.TaskPriority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KanbanEngineTest {
    private val today = 20_000L

    @Test
    fun classifiesTasksIntoBacklogFocusAndDone() {
        val backlog = TaskItem(id = "b", title = "Read book", priority = TaskPriority.LOW)
        val urgent = TaskItem(id = "f1", title = "Fix bug", priority = TaskPriority.URGENT)
        val dueToday = TaskItem(id = "f2", title = "Pay bill", priority = TaskPriority.MEDIUM, dueDateEpochDay = today)
        val done = TaskItem(id = "d", title = "Send email", completed = true)

        val board = KanbanEngine.buildBoard(listOf(backlog, urgent, dueToday, done), today)
        assertEquals(listOf("b"), board.itemsIn(KanbanColumn.BACKLOG).map { it.id })
        assertEquals(listOf("f1", "f2"), board.itemsIn(KanbanColumn.FOCUS).map { it.id })
        assertEquals(listOf("d"), board.itemsIn(KanbanColumn.DONE).map { it.id })
    }

    @Test
    fun movesTaskBetweenColumnsUpdatingCompletionAndPriority() {
        val task = TaskItem(id = "t", title = "Draft spec", priority = TaskPriority.LOW)
        val focused = KanbanEngine.moveToColumn(task, KanbanColumn.FOCUS, nowMillis = 100L)
        assertFalse(focused.completed)
        assertEquals(TaskPriority.HIGH, focused.priority)

        val done = KanbanEngine.moveToColumn(focused, KanbanColumn.DONE, nowMillis = 200L)
        assertTrue(done.completed)
        assertEquals(200L, done.completedAt)

        val back = KanbanEngine.moveToColumn(done, KanbanColumn.BACKLOG, nowMillis = 300L)
        assertFalse(back.completed)
        assertEquals(TaskPriority.MEDIUM, back.priority)
    }
}
