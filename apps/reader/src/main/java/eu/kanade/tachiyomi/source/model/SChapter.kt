@file:Suppress("PropertyName")

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.JsonObject
import java.io.Serializable
import java.math.RoundingMode
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

interface SChapter : Serializable {
    var url: String
    var name: String
    var thumbnail: Thumbnail?
    var volume: String?
    @Deprecated("Provide SChapter.number instead")
    var chapter_number: Float
    var number: String?
    @Deprecated("Provide SChapter.scanlators instead")
    var scanlator: String?
    var scanlators: List<String>
    var date_upload: Long
    var language: String?
    var contentAccess: ContentAccess
    var note: String?
    var stats: Stats
    var hasMusic: Boolean
    var memo: JsonObject

    @Suppress("DEPRECATION")
    fun copyFrom(other: SChapter) {
        name = other.name
        url = other.url
        date_upload = other.date_upload
        volume = other.volume
        chapter_number = other.chapter_number
        number = other.number
        scanlator = other.scanlator
        scanlators = other.scanlators
        language = other.language
        contentAccess = other.contentAccess
        note = other.note
        stats = other.stats
        hasMusic = other.hasMusic
        memo = other.memo
        thumbnail = other.thumbnail
    }

    class Thumbnail(val url: String, val aspectRatio: Double = 1.0)
    data class Stats(val views: Long? = null, val likes: Long? = null)

    @OptIn(ExperimentalTime::class)
    sealed interface ContentAccess {
        data object Open : ContentAccess
        data object Unlocked : ContentAccess
        data object Locked : ContentAccess
        data class Scheduled(val unlockAt: Instant) : ContentAccess
    }

    companion object {
        fun create(): SChapter = SChapterImpl()
    }
}

class SChapterImpl : SChapter {
    override lateinit var url: String
    override lateinit var name: String
    override var volume: String? = "nan"

    @Deprecated("Provide SChapter.number instead")
    override var chapter_number: Float
        get() {
            val numberString = number?.ifEmpty { null } ?: return -1f
            val letter = numberString.last().takeIf { it.isLetter() }
            val value = numberString.removeSuffix(letter?.toString().orEmpty()).toFloatOrNull() ?: return -1f
            val tenths = letter?.let { it - 'a' + 1 }
            return if (tenths != null && tenths < 10 && '.' !in numberString) value + tenths / 10f else value
        }
        set(value) {
            val isKnown = value.isFinite() && (value > -1f || value == -2f)
            number = if (isKnown) {
                value.toBigDecimal().setScale(3, RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString()
            } else {
                "nan"
            }
        }

    override var number: String? = "nan"

    @Deprecated("Provide SChapter.scanlators instead")
    override var scanlator: String?
        get() = scanlators.joinToString().ifEmpty { null }
        set(value) {
            scanlators = listOfNotNull(value?.trim()?.ifEmpty { null })
        }

    override var scanlators: List<String> = emptyList()
    override var date_upload: Long = 0
    override var language: String? = null
    override var contentAccess: SChapter.ContentAccess = SChapter.ContentAccess.Open
    override var note: String? = null
    override var stats: SChapter.Stats = SChapter.Stats()
    override var hasMusic: Boolean = false
    override var memo: JsonObject = EMPTY_JSON_OBJECT
    override var thumbnail: SChapter.Thumbnail? = null
}
