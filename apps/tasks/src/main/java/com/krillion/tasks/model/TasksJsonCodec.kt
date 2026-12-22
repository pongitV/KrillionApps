package com.krillion.tasks.model

import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionJson

/**
 * Codec JSON em Kotlin puro usando [KrillionJson] para persistência e testes unitários na JVM.
 */
object TasksJsonCodec {
    fun encode(db: TasksDatabase): String = buildString {
        append("{\"schemaVersion\":").append(db.schemaVersion)
        append(",\"lists\":[")
        db.lists.forEachIndexed { idx, list ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, list.id)
            append(",\"name\":"); KrillionJson.appendQuoted(this, list.name)
            append(",\"colorArgb\":").append(list.colorArgb)
            append(",\"createdAt\":").append(list.createdAt)
            append('}')
        }
        append("],\"tasks\":[")
        db.tasks.forEachIndexed { idx, task ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, task.id)
            append(",\"title\":"); KrillionJson.appendQuoted(this, task.title)
            append(",\"notes\":"); KrillionJson.appendQuoted(this, task.notes)
            append(",\"listId\":"); KrillionJson.appendNullableString(this, task.listId)
            append(",\"tags\":"); KrillionJson.appendStringList(this, task.tags)
            append(",\"priority\":"); KrillionJson.appendQuoted(this, task.priority.name)
            append(",\"recurrence\":"); KrillionJson.appendQuoted(this, task.recurrence.name)
            append(",\"customRecurrenceDays\":").append(task.customRecurrenceDays)
            append(",\"dueDateEpochDay\":").append(task.dueDateEpochDay ?: "null")
            append(",\"subtasks\":[")
            task.subtasks.forEachIndexed { sIdx, sub ->
                if (sIdx > 0) append(',')
                append("{\"id\":"); KrillionJson.appendQuoted(this, sub.id)
                append(",\"text\":"); KrillionJson.appendQuoted(this, sub.text)
                append(",\"completed\":").append(sub.completed)
                append('}')
            }
            append("],\"completed\":").append(task.completed)
            append(",\"completedAt\":").append(task.completedAt ?: "null")
            append(",\"focusedMinutes\":").append(task.focusedMinutes)
            append(",\"createdAt\":").append(task.createdAt)
            append(",\"updatedAt\":").append(task.updatedAt)
            append('}')
        }
        append("],\"filters\":")
        KrillionFilterJson.appendFilterList(this, db.filters)
        append('}')
    }

    fun decode(rawJson: String): TasksDatabase {
        val root = KrillionJson.parseObject(rawJson) ?: return TasksDatabase()
        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt() ?: 1

        val lists = (root["lists"] as? List<*>)?.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"] as? String ?: return@mapNotNull null
            TaskList(
                id = id,
                name = obj["name"] as? String ?: "",
                colorArgb = (obj["colorArgb"] as? Number)?.toLong() ?: 0xFFFF6D1AL,
                createdAt = (obj["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            )
        } ?: emptyList()

        val tasks = (root["tasks"] as? List<*>)?.mapNotNull { entry ->
            val obj = entry as? Map<*, *> ?: return@mapNotNull null
            val id = obj["id"] as? String ?: return@mapNotNull null
            val tags = (obj["tags"] as? List<*>)?.mapNotNull { it as? String }?.filter { it.isNotBlank() }
                ?: emptyList()
            val subtasks = (obj["subtasks"] as? List<*>)?.mapNotNull { subEntry ->
                val s = subEntry as? Map<*, *> ?: return@mapNotNull null
                TaskSubItem(
                    id = s["id"] as? String ?: return@mapNotNull null,
                    text = s["text"] as? String ?: "",
                    completed = s["completed"] as? Boolean ?: false,
                )
            } ?: emptyList()

            TaskItem(
                id = id,
                title = obj["title"] as? String ?: "",
                notes = obj["notes"] as? String ?: "",
                listId = (obj["listId"] as? String)?.takeIf { it.isNotBlank() },
                tags = tags,
                priority = runCatching {
                    TaskPriority.valueOf(obj["priority"] as? String ?: TaskPriority.MEDIUM.name)
                }.getOrDefault(TaskPriority.MEDIUM),
                recurrence = runCatching {
                    TaskRecurrence.valueOf(obj["recurrence"] as? String ?: TaskRecurrence.NONE.name)
                }.getOrDefault(TaskRecurrence.NONE),
                customRecurrenceDays = (obj["customRecurrenceDays"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 3,
                dueDateEpochDay = (obj["dueDateEpochDay"] as? Number)?.toLong(),
                subtasks = subtasks,
                completed = obj["completed"] as? Boolean ?: false,
                completedAt = (obj["completedAt"] as? Number)?.toLong(),
                focusedMinutes = (obj["focusedMinutes"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                createdAt = (obj["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                updatedAt = (obj["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
            )
        } ?: emptyList()

        val filters = if (root.containsKey("filters")) {
            KrillionFilterJson.parseFilterList(root["filters"])
        } else {
            defaultTaskFilters()
        }

        return TasksDatabase(
            schemaVersion = schemaVersion,
            lists = lists,
            tasks = tasks,
            filters = filters,
        )
    }
}
