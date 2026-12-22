package com.krillion.calculator.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterItem
import com.krillion.core.common.KrillionFilterJson
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.core.common.KrillionJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class CustomFormulaItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val expression: String,
    val filterId: String = "general",
    val description: String = "",
)

fun defaultCalculatorFilters(): List<KrillionFilterItem> = listOf(
    KrillionFilterItem(id = "finance", label = "Finance", rule = "discount,compound"),
    KrillionFilterItem(id = "physics", label = "Physics", rule = "ohm,kinetic,velocity"),
    KrillionFilterItem(id = "health", label = "Health", rule = "bmi,pace"),
    KrillionFilterItem(id = "general", label = "General", rule = ""),
)

fun defaultCustomFormulas(): List<CustomFormulaItem> = listOf(
    CustomFormulaItem(
        id = "bmi",
        name = "BMI (Body Mass Index)",
        expression = "70 / (1.75 ^ 2)",
        filterId = "health",
        description = "x = weight / height^2",
    ),
    CustomFormulaItem(
        id = "discount",
        name = "Discount Price",
        expression = "120 * (1 - 0.15)",
        filterId = "finance",
        description = "price * (1 - rate)",
    ),
    CustomFormulaItem(
        id = "compound",
        name = "Compound Interest",
        expression = "1000 * (1 + 0.08) ^ 5",
        filterId = "finance",
        description = "principal * (1 + r)^t",
    ),
    CustomFormulaItem(
        id = "ohm",
        name = "Ohm Power (V*I)",
        expression = "12 * 2.5",
        filterId = "physics",
        description = "P = V * I",
    ),
)

data class CalculatorToolsDatabase(
    val filters: List<KrillionFilterItem> = defaultCalculatorFilters(),
    val formulas: List<CustomFormulaItem> = defaultCustomFormulas(),
)

object CalculatorToolsCodec {
    fun encode(db: CalculatorToolsDatabase): String = buildString {
        append("{\"filters\":")
        KrillionFilterJson.appendFilterList(this, db.filters)
        append(",\"formulas\":[")
        db.formulas.forEachIndexed { idx, f ->
            if (idx > 0) append(',')
            append("{\"id\":"); KrillionJson.appendQuoted(this, f.id)
            append(",\"name\":"); KrillionJson.appendQuoted(this, f.name)
            append(",\"expression\":"); KrillionJson.appendQuoted(this, f.expression)
            append(",\"filterId\":"); KrillionJson.appendQuoted(this, f.filterId)
            append(",\"description\":"); KrillionJson.appendQuoted(this, f.description)
            append('}')
        }
        append("]}")
    }

    fun decode(rawJson: String): CalculatorToolsDatabase {
        val root = KrillionJson.parseObject(rawJson) ?: return CalculatorToolsDatabase()
        val filters = if (root.containsKey("filters")) {
            KrillionFilterJson.parseFilterList(root["filters"])
        } else {
            defaultCalculatorFilters()
        }
        val formulas = if (root.containsKey("formulas")) {
            (root["formulas"] as? List<*>)?.mapNotNull { entry ->
                val obj = entry as? Map<*, *> ?: return@mapNotNull null
                val id = obj["id"] as? String ?: return@mapNotNull null
                val name = (obj["name"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
                val expr = (obj["expression"] as? String)?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
                CustomFormulaItem(
                    id = id,
                    name = name,
                    expression = expr,
                    filterId = (obj["filterId"] as? String)?.trim().orEmpty().ifEmpty { "general" },
                    description = obj["description"] as? String ?: "",
                )
            } ?: emptyList()
        } else {
            defaultCustomFormulas()
        }
        return CalculatorToolsDatabase(filters = filters, formulas = formulas)
    }
}

/**
 * Repositório local de filtros editáveis e fórmulas customizadas para o Krillion Calculator.
 */
class CalculatorToolsRepository(context: Context) {
    private val dbFile = File(context.applicationContext.filesDir, "krillion_calc_tools.json")
    private val mutex = Mutex()

    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<CalculatorToolsDatabase> = _database.asStateFlow()

    private fun loadInitial(): CalculatorToolsDatabase {
        val raw = AtomicFileStore.readTextOrNull(dbFile) ?: return CalculatorToolsDatabase()
        return runCatching { CalculatorToolsCodec.decode(raw) }.getOrDefault(CalculatorToolsDatabase())
    }

    private suspend fun mutate(transform: (CalculatorToolsDatabase) -> CalculatorToolsDatabase) {
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val updated = transform(_database.value)
                AtomicFileStore.writeTextAtomic(dbFile, CalculatorToolsCodec.encode(updated))
                _database.value = updated
            }
        }
    }

    suspend fun createFilter(label: String, rule: String) {
        mutate { db -> db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule)) }
    }

    suspend fun updateFilter(id: String, label: String, rule: String) {
        mutate { db -> db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, label, rule)) }
    }

    suspend fun deleteFilter(id: String) {
        mutate { db -> db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id)) }
    }

    suspend fun moveFilter(id: String, delta: Int) {
        mutate { db -> db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta)) }
    }

    suspend fun resetDefaultFilters() {
        mutate { db -> db.copy(filters = defaultCalculatorFilters()) }
    }

    suspend fun upsertFormula(formula: CustomFormulaItem) {
        if (formula.name.isBlank() || formula.expression.isBlank()) return
        mutate { db ->
            val exists = db.formulas.any { it.id == formula.id }
            val updated = if (exists) {
                db.formulas.map { if (it.id == formula.id) formula else it }
            } else {
                db.formulas + formula
            }
            db.copy(formulas = updated)
        }
    }

    suspend fun deleteFormula(id: String) {
        mutate { db -> db.copy(formulas = db.formulas.filterNot { it.id == id }) }
    }
}
