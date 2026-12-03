package com.krillion.tasks.model

import java.util.UUID

/**
 * Níveis de prioridade disponíveis para organização e ordenação de tarefas.
 */
enum class TaskPriority(val weight: Int) {
    LOW(1),
    MEDIUM(2),
    HIGH(3),
    URGENT(4),
}

/**
 * Frequência de recorrência automática ao concluir uma tarefa.
 */
enum class TaskRecurrence {
    NONE,
    DAILY,
    WEEKLY,
    MONTHLY,
}

/**
 * Critérios de ordenação da lista principal de tarefas.
 */
enum class TaskSortOrder {
    PRIORITY_DESC,
    DUE_DATE_ASC,
    UPDATED_DESC,
}

/**
 * Filtros rápidos exibidos no topo da tela de tarefas.
 */
enum class TaskQuickFilter {
    ALL,
    TODAY,
    PENDING,
}

/**
 * Subitem marcável dentro de uma tarefa.
 */
data class TaskSubItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val completed: Boolean = false,
)

/**
 * Lista personalizada para agrupar tarefas por contexto ou projeto.
 */
data class TaskList(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val colorArgb: Long = 0xFFFF6D1AL,
    val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Entidade principal de tarefa local sem telemetria.
 */
data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val notes: String = "",
    val listId: String? = null,
    val tags: List<String> = emptyList(),
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val recurrence: TaskRecurrence = TaskRecurrence.NONE,
    val dueDateEpochDay: Long? = null,
    val subtasks: List<TaskSubItem> = emptyList(),
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

/**
 * Banco local completo serializado atomicamente em JSON.
 */
data class TasksDatabase(
    val schemaVersion: Int = 1,
    val lists: List<TaskList> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
)
