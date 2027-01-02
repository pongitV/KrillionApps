package com.krillion.tasks

import com.krillion.core.integration.TitleProvider
import java.io.File

class SearchProvider : TitleProvider() {
    override fun titles(files: File) = com.krillion.tasks.model.TasksJsonCodec.decode(File(files, "krillion_tasks_db.json").readText())
        .tasks.asSequence().filter { !it.completed }.map { it.id to it.title }
}
