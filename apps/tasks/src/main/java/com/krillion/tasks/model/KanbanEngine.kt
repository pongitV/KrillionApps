package com.krillion.tasks.model

/**
 * Colunas do quadro Kanban local derivadas automaticamente de status, prioridade e prazo.
 */
enum class KanbanColumn {
    BACKLOG,
    FOCUS,
    DONE,
}

data class KanbanBoard(
    val columns: Map<KanbanColumn, List<TaskItem>>,
) {
    fun itemsIn(column: KanbanColumn): List<TaskItem> = columns[column].orEmpty()
}

/**
 * Motor puro para visão Kanban e movimentação rápida de tarefas entre colunas.
 */
object KanbanEngine {
    fun classify(task: TaskItem, todayEpochDay: Long): KanbanColumn = when {
        task.completed -> KanbanColumn.DONE
        task.priority == TaskPriority.URGENT ||
            task.priority == TaskPriority.HIGH ||
            (task.dueDateEpochDay != null && task.dueDateEpochDay <= todayEpochDay) -> KanbanColumn.FOCUS
        else -> KanbanColumn.BACKLOG
    }

    fun buildBoard(tasks: List<TaskItem>, todayEpochDay: Long): KanbanBoard {
        val grouped = KanbanColumn.entries.associateWith { mutableListOf<TaskItem>() }
        tasks.forEach { task ->
            grouped.getValue(classify(task, todayEpochDay)).add(task)
        }
        return KanbanBoard(
            columns = grouped.mapValues { (col, list) ->
                when (col) {
                    KanbanColumn.DONE -> list.sortedByDescending { it.completedAt ?: it.updatedAt }
                    else -> list.sortedWith(
                        compareByDescending<TaskItem> { it.priority.weight }
                            .thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE },
                    )
                }
            },
        )
    }

    fun moveToColumn(
        task: TaskItem,
        target: KanbanColumn,
        nowMillis: Long = System.currentTimeMillis(),
    ): TaskItem = when (target) {
        KanbanColumn.DONE -> task.copy(
            completed = true,
            completedAt = nowMillis,
            updatedAt = nowMillis,
        )
        KanbanColumn.FOCUS -> task.copy(
            completed = false,
            completedAt = null,
            priority = if (task.priority == TaskPriority.LOW || task.priority == TaskPriority.MEDIUM) {
                TaskPriority.HIGH
            } else {
                task.priority
            },
            updatedAt = nowMillis,
        )
        KanbanColumn.BACKLOG -> task.copy(
            completed = false,
            completedAt = null,
            priority = TaskPriority.MEDIUM,
            updatedAt = nowMillis,
        )
    }
}
