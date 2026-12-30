package com.krillion.phone.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.phone.model.BlockRuleKind
import com.krillion.phone.model.CallBlockRule
import com.krillion.phone.model.CallRecordingFormat
import com.krillion.phone.model.CallRecordingMeta
import com.krillion.phone.model.PhoneDatabase
import com.krillion.phone.model.PhoneJsonCodec
import com.krillion.phone.model.SpeedDialSlot
import com.krillion.phone.model.defaultPhoneFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Repositório local em JSON para filtros editáveis, lista de bloqueio, discagem rápida e gravações de ligação.
 */
class PhoneRepository(context: Context) {
    private val appContext = context.applicationContext
    private val file = appContext.filesDir.resolve("krillion_phone_db.json")
    val callRecordingsDir: File = File(appContext.filesDir, "call_recordings").apply { mkdirs() }
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<PhoneDatabase> = _database.asStateFlow()

    fun reloadFromDisk() {
        _database.value = loadInitial()
    }

    fun addFilter(label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule)) }
    }

    fun updateFilter(id: String, label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, label, rule)) }
    }

    fun deleteFilter(id: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id)) }
    }

    fun moveFilter(id: String, delta: Int) {
        update { db -> db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta)) }
    }

    fun resetFilters() {
        update { db -> db.copy(filters = defaultPhoneFilters()) }
    }

    fun addBlockRule(pattern: String, kind: BlockRuleKind, label: String) {
        val clean = pattern.trim()
        if (clean.isEmpty()) return
        val rule = CallBlockRule(
            id = UUID.randomUUID().toString(),
            pattern = clean,
            kind = kind,
            label = label.trim().ifBlank { clean },
        )
        update { db -> db.copy(blockRules = listOf(rule) + db.blockRules) }
    }

    /**
     * Adiciona múltiplas regras de bloqueio de uma vez evitando padrões duplicados.
     */
    fun addBlockRulesBatch(entries: List<Triple<String, BlockRuleKind, String>>): Int {
        var addedCount = 0
        update { db ->
            val existingPatterns = db.blockRules.mapTo(HashSet()) { "${it.kind.name}|${it.pattern.trim().lowercase()}" }
            val newRules = mutableListOf<CallBlockRule>()
            for ((rawPattern, kind, rawLabel) in entries) {
                val clean = rawPattern.trim()
                if (clean.isEmpty()) continue
                val key = "${kind.name}|${clean.lowercase()}"
                if (existingPatterns.add(key)) {
                    newRules += CallBlockRule(
                        id = UUID.randomUUID().toString(),
                        pattern = clean,
                        kind = kind,
                        label = rawLabel.trim().ifBlank { clean },
                    )
                }
            }
            addedCount = newRules.size
            if (newRules.isEmpty()) db else db.copy(blockRules = newRules + db.blockRules)
        }
        return addedCount
    }

    fun dismissSpamSuggestion(normalizedKey: String) {
        val clean = normalizedKey.trim()
        if (clean.isEmpty()) return
        update { db ->
            db.copy(dismissedSpamNumbers = (db.dismissedSpamNumbers + clean).distinct())
        }
    }

    fun clearDismissedSpamSuggestions() {
        update { db -> db.copy(dismissedSpamNumbers = emptyList()) }
    }

    fun toggleBlockRule(id: String) {
        update { db ->
            db.copy(
                blockRules = db.blockRules.map { r ->
                    if (r.id == id) r.copy(enabled = !r.enabled) else r
                },
            )
        }
    }

    fun deleteBlockRule(id: String) {
        update { db -> db.copy(blockRules = db.blockRules.filterNot { it.id == id }) }
    }

    fun setBlockUnknown(enabled: Boolean) {
        update { db -> db.copy(blockUnknownNumbers = enabled) }
    }

    fun setCallRecordFormat(format: CallRecordingFormat) {
        update { db -> db.copy(callRecordFormat = format) }
    }

    fun setCallRecordSampleRate(rateHz: Int) {
        val safe = if (rateHz in PhoneJsonCodec.SUPPORTED_SAMPLE_RATES) rateHz else 44100
        update { db -> db.copy(callRecordSampleRateHz = safe) }
    }

    fun setCallRecordGain(gain: Float) {
        update { db -> db.copy(callRecordGainMultiplier = gain.coerceIn(0.5f, 3.0f)) }
    }

    fun setAutoRecordCalls(enabled: Boolean) {
        update { db -> db.copy(autoRecordCalls = enabled) }
    }

    fun newCallRecordingFile(format: CallRecordingFormat): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(callRecordingsDir, "call_${stamp}_${System.currentTimeMillis() % 1000}.${format.extension}")
    }

    fun fileForCallRecording(fileName: String): File {
        val safe = fileName.substringAfterLast('/').substringAfterLast('\\')
        return File(callRecordingsDir, safe)
    }

    fun addCallRecording(meta: CallRecordingMeta) {
        update { db ->
            val filtered = db.callRecordings.filterNot { it.id == meta.id }
            db.copy(callRecordings = listOf(meta) + filtered)
        }
    }

    fun setSpeedDial(digit: Int, label: String, number: String) {
        val cleanNum = number.trim()
        update { db ->
            val filtered = db.speedDials.filterNot { it.digit == digit }
            val next = if (cleanNum.isEmpty()) filtered else {
                (filtered + SpeedDialSlot(digit, label.trim().ifBlank { cleanNum }, cleanNum)).sortedBy { it.digit }
            }
            db.copy(speedDials = next)
        }
    }

    fun exportJson(): String = PhoneJsonCodec.encode(_database.value)

    fun importJson(raw: String): Boolean {
        val parsed = PhoneJsonCodec.decode(raw) ?: return false
        _database.value = parsed
        AtomicFileStore.writeTextAtomic(file, PhoneJsonCodec.encode(parsed))
        return true
    }

    private fun update(transform: (PhoneDatabase) -> PhoneDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, PhoneJsonCodec.encode(next))
    }

    private fun loadInitial(): PhoneDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        return PhoneJsonCodec.decode(raw) ?: PhoneDatabase()
    }

    companion object {
        @Volatile
        private var instance: PhoneRepository? = null

        fun getInstance(context: Context): PhoneRepository =
            instance ?: synchronized(this) {
                instance ?: PhoneRepository(context.applicationContext).also { instance = it }
            }
    }
}
