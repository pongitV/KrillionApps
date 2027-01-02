package com.krillion.tasks.model

import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionShareHelper
import java.time.LocalDate
import java.util.UUID

/**
 * Motor puro de regras de negócio para filtragem, ordenação, recorrência e exportação Markdown.
 */
object TasksEngine {
    /**
     * Filtra tarefas conforme aba de concluídas, filtro rápido, lista, etiqueta e texto de busca.
     */
    fun filterTasks(
        tasks: List<TaskItem>,
        showCompleted: Boolean,
        quickFilter: TaskQuickFilter = TaskQuickFilter.ALL,
        customFilter: KrillionFilterItem? = null,
        selectedListId: String? = null,
        selectedTag: String? = null,
        query: String = "",
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        sortOrder: TaskSortOrder = TaskSortOrder.PRIORITY_DESC,
    ): List<TaskItem> {
        val trimmedQuery = query.trim().lowercase()

        val filtered = tasks.filter { task ->
            val completionMatches = if (showCompleted) task.completed else !task.completed
            if (!completionMatches) return@filter false

            if (selectedListId != null && task.listId != selectedListId) return@filter false
            if (selectedTag != null && task.tags.none { it.equals(selectedTag, ignoreCase = true) }) {
                return@filter false
            }

            if (!matchesCustomFilter(task, customFilter, todayEpochDay)) return@filter false

            val quickMatches = when (quickFilter) {
                TaskQuickFilter.ALL -> true
                TaskQuickFilter.PENDING -> !task.completed
                TaskQuickFilter.TODAY -> {
                    val due = task.dueDateEpochDay
                    due != null && due <= todayEpochDay
                }
            }
            if (!quickMatches) return@filter false

            if (trimmedQuery.isEmpty()) return@filter true

            task.title.lowercase().contains(trimmedQuery) ||
                task.notes.lowercase().contains(trimmedQuery) ||
                task.tags.any { it.lowercase().contains(trimmedQuery) } ||
                task.subtasks.any { it.text.lowercase().contains(trimmedQuery) }
        }

        return when (sortOrder) {
            TaskSortOrder.PRIORITY_DESC -> filtered.sortedWith(
                compareByDescending<TaskItem> { it.priority.weight }
                    .thenBy { it.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.updatedAt },
            )

            TaskSortOrder.DUE_DATE_ASC -> filtered.sortedWith(
                compareBy<TaskItem> { it.dueDateEpochDay ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority.weight }
                    .thenByDescending { it.updatedAt },
            )

            TaskSortOrder.UPDATED_DESC -> filtered.sortedByDescending { it.updatedAt }
        }
    }

    /**
     * Coleta todas as etiquetas distintas usadas nas tarefas ordenadas alfabeticamente.
     */
    fun collectDistinctTags(tasks: List<TaskItem>): List<String> =
        tasks.asSequence()
            .flatMap { it.tags.asSequence() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
            .toList()

    /**
     * Avalia regras editáveis de filtro (`due:today`, `due:overdue`, `status:pending`, `priority:URGENT,HIGH`, `#tag` ou palavra-chave).
     */
    fun matchesCustomFilter(
        task: TaskItem,
        filter: KrillionFilterItem?,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): Boolean {
        if (filter == null) return true
        val effective = filter.rule.trim().ifEmpty { filter.label.trim() }
        if (effective.isEmpty()) return true

        val lower = effective.lowercase()
        return when {
            lower.startsWith("priority:") -> {
                val allowed = lower.substringAfter(':').split(',', '|', ' ')
                    .map { it.trim().uppercase() }
                    .filter { it.isNotEmpty() }
                task.priority.name in allowed
            }
            lower == "due:today" -> task.dueDateEpochDay != null && task.dueDateEpochDay <= todayEpochDay
            lower == "due:overdue" -> !task.completed && task.dueDateEpochDay != null && task.dueDateEpochDay < todayEpochDay
            lower == "due:upcoming" -> !task.completed && task.dueDateEpochDay != null && task.dueDateEpochDay > todayEpochDay
            lower == "status:pending" -> !task.completed
            lower == "status:completed" -> task.completed
            else -> {
                val terms = effective.split(',', '|').map { it.trim() }.filter { it.isNotEmpty() }
                terms.any { term ->
                    val tagTarget = term.removePrefix("#").lowercase()
                    task.tags.any { it.equals(tagTarget, ignoreCase = true) } ||
                        task.title.lowercase().contains(term.lowercase()) ||
                        task.notes.lowercase().contains(term.lowercase())
                }
            }
        }
    }

    /**
     * Calcula o próximo dia (epochDay) quando uma tarefa recorrente é concluída.
     */
    fun computeNextDueEpochDay(
        currentDueEpochDay: Long?,
        recurrence: TaskRecurrence,
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
        customDays: Int = 3,
    ): Long? {
        if (recurrence == TaskRecurrence.NONE) return null
        val baseDate = LocalDate.ofEpochDay(currentDueEpochDay ?: todayEpochDay)
        return when (recurrence) {
            TaskRecurrence.NONE -> null
            TaskRecurrence.DAILY -> baseDate.plusDays(1).toEpochDay()
            TaskRecurrence.WEEKLY -> baseDate.plusWeeks(1).toEpochDay()
            TaskRecurrence.MONTHLY -> baseDate.plusMonths(1).toEpochDay()
            TaskRecurrence.CUSTOM_DAYS -> baseDate.plusDays(customDays.coerceAtLeast(1).toLong()).toEpochDay()
        }
    }

    /**
     * Gera a próxima ocorrência de uma tarefa recorrente mantendo subtarefas desmarcadas.
     */
    fun spawnNextOccurrence(
        completedTask: TaskItem,
        nowMillis: Long = System.currentTimeMillis(),
        todayEpochDay: Long = LocalDate.now().toEpochDay(),
    ): TaskItem? {
        val nextDue = computeNextDueEpochDay(
            currentDueEpochDay = completedTask.dueDateEpochDay,
            recurrence = completedTask.recurrence,
            todayEpochDay = todayEpochDay,
            customDays = completedTask.customRecurrenceDays,
        ) ?: return null

        return completedTask.copy(
            id = UUID.randomUUID().toString(),
            dueDateEpochDay = nextDue,
            completed = false,
            completedAt = null,
            focusedMinutes = 0,
            subtasks = completedTask.subtasks.map { it.copy(id = UUID.randomUUID().toString(), completed = false) },
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
    }

    /**
     * Converte texto compartilhado via ACTION_SEND (ex.: vindo do Notes) em uma nova tarefa com subtarefas.
     */
    fun parseSharedTextToTask(
        title: String?,
        body: String,
    ): TaskItem {
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val resolvedTitle = title?.trim()?.takeIf { it.isNotEmpty() }
            ?: lines.firstOrNull()?.removePrefix("- ")?.removePrefix("* ")?.take(80)
            ?: "New Task"

        val checks = lines.filter { it.startsWith("- [ ] ") || it.startsWith("- [x] ", true) }
        if (checks.isNotEmpty()) {
            val items = lines.filter { it.startsWith("- ") || it.startsWith("* ") }
            return TaskItem(
                title = title?.takeIf(String::isNotBlank) ?: checks.first().drop(6).take(80),
                notes = lines.filterNot { it in items }.joinToString("\n"),
                subtasks = items.map {
                    TaskSubItem(text = it.drop(if (it in checks) 6 else 2).trim(), completed = it.startsWith("- [x] ", true))
                },
            )
        }
        val bulletLines = lines.drop(if (title.isNullOrBlank() && lines.size > 1) 1 else 0)
            .map { line ->
                line.removePrefix("- [ ] ")
                    .removePrefix("- [x] ")
                    .removePrefix("- [X] ")
                    .removePrefix("- ")
                    .removePrefix("* ")
                    .trim()
            }
            .filter { it.isNotEmpty() }

        val subtasks = if (bulletLines.size > 1) {
            bulletLines.map { TaskSubItem(text = it, completed = false) }
        } else {
            emptyList()
        }
        val notesBody = if (subtasks.isEmpty() && body.trim() != resolvedTitle) body.trim() else ""

        return TaskItem(
            title = resolvedTitle,
            notes = notesBody,
            subtasks = subtasks,
        )
    }

    /**
     * Exporta uma tarefa completa para Markdown limpo visando compartilhamento com o Krillion Notes.
     */
    fun toMarkdown(task: TaskItem, listName: String? = null): String {
        val checklistBlock = task.subtasks.joinToString("\n") { sub ->
            val mark = if (sub.completed) "x" else " "
            "- [$mark] ${sub.text}"
        }
        val meta = buildList {
            add("Priority: ${task.priority.name}")
            if (!listName.isNullOrBlank()) add("List: $listName")
            if (task.dueDateEpochDay != null) {
                add("Due: ${LocalDate.ofEpochDay(task.dueDateEpochDay)}")
            }
            if (task.tags.isNotEmpty()) {
                add("Tags: ${task.tags.joinToString(", ") { "#$it" }}")
            }
        }.joinToString(" | ")

        return KrillionShareHelper.formatMarkdownDocument(
            title = task.title.ifBlank { "Task" },
            sections = listOf(
                "Details" to meta,
                "Notes" to task.notes,
                "Checklist" to checklistBlock,
            ),
        )
    }
}
