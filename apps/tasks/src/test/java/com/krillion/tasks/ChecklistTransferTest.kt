package com.krillion.tasks

import com.krillion.tasks.model.TasksEngine
import org.junit.Assert.*
import org.junit.Test

class ChecklistTransferTest {
    @Test fun preservesCompletedSingleItemAndBody() {
        val task = TasksEngine.parseSharedTextToTask("Home", "Kitchen\n- [x] Clean")
        assertEquals("Kitchen", task.notes)
        assertEquals("Clean", task.subtasks.single().text)
        assertTrue(task.subtasks.single().completed)
    }
}
