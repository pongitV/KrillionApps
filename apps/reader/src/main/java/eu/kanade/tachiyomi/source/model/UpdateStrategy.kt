@file:Suppress("PropertyName")

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject

internal val EMPTY_JSON_OBJECT = JsonObject(emptyMap())

enum class UpdateStrategy {
    ALWAYS_UPDATE,
    ONLY_FETCH_ONCE,
}

data class MangasPage(val mangas: List<SManga>, val hasNextPage: Boolean)
