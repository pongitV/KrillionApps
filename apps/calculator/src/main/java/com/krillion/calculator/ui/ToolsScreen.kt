package com.krillion.calculator.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.krillion.calculator.R
import com.krillion.calculator.data.CalculatorToolsDatabase
import com.krillion.calculator.data.CustomFormulaItem
import com.krillion.calculator.engine.BitwiseOp
import com.krillion.calculator.engine.MathParser
import com.krillion.calculator.engine.MatrixData
import com.krillion.calculator.engine.MatrixEngine
import com.krillion.calculator.engine.MatrixOp
import com.krillion.calculator.engine.NumberBase
import com.krillion.calculator.engine.ProgrammerBaseEngine
import com.krillion.calculator.engine.TimeDeltaEngine
import com.krillion.calculator.engine.UnitCategory
import com.krillion.calculator.engine.UnitConverterEngine
import com.krillion.calculator.engine.evaluate
import com.krillion.calculator.engine.formatNumber
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import java.time.LocalDate

private enum class ToolsSubMode(val labelRes: Int) {
    UNITS(R.string.tools_units),
    PROGRAMMER(R.string.tools_programmer),
    DATETIME(R.string.tools_datetime),
    MATRIX(R.string.tools_matrix),
    FORMULAS(R.string.tools_formulas),
    EXTRAS(R.string.extras),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ToolsScreen(
    toolsDatabase: CalculatorToolsDatabase,
    selectedFilterId: String?,
    onSelectFilterId: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetDefaultFilters: () -> Unit,
    onUpsertFormula: (CustomFormulaItem) -> Unit,
    onDeleteFormula: (String) -> Unit,
    onSendToCalculator: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var subMode by remember { mutableStateOf(ToolsSubMode.UNITS) }

    Column(modifier = modifier.fillMaxSize()) {
        KrillionDropdownSelector(
            items = ToolsSubMode.entries,
            selectedItem = subMode,
            itemLabel = { mode -> appString(mode.labelRes) },
            onSelect = { subMode = it },
            leadingIcon = Icons.Outlined.Calculate,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        when (subMode) {
            ToolsSubMode.UNITS -> UnitsConverterPane(
                onSendToCalculator = onSendToCalculator,
                onShowMessage = onShowMessage,
                modifier = Modifier.weight(1f),
            )
            ToolsSubMode.EXTRAS -> ToolsExtras(Modifier.weight(1f), onSendToCalculator)
            ToolsSubMode.PROGRAMMER -> ProgrammerPane(modifier = Modifier.weight(1f))
            ToolsSubMode.DATETIME -> DateTimeMathPane(modifier = Modifier.weight(1f))
            ToolsSubMode.MATRIX -> MatrixPane(
                onSendToCalculator = onSendToCalculator,
                onShowMessage = onShowMessage,
                modifier = Modifier.weight(1f),
            )
            ToolsSubMode.FORMULAS -> FormulasPane(
                toolsDatabase = toolsDatabase,
                selectedFilterId = selectedFilterId,
                onSelectFilterId = onSelectFilterId,
                onCreateFilter = onCreateFilter,
                onUpdateFilter = onUpdateFilter,
                onDeleteFilter = onDeleteFilter,
                onMoveFilter = onMoveFilter,
                onResetDefaultFilters = onResetDefaultFilters,
                onUpsertFormula = onUpsertFormula,
                onDeleteFormula = onDeleteFormula,
                onSendToCalculator = onSendToCalculator,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnitsConverterPane(
    onSendToCalculator: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    var category by remember { mutableStateOf(UnitCategory.LENGTH) }
    val units = remember(category) { UnitConverterEngine.unitsByCategory[category].orEmpty() }
    var fromId by remember(category) { mutableStateOf(units.getOrNull(0)?.id.orEmpty()) }
    var toId by remember(category) { mutableStateOf(units.getOrNull(1)?.id ?: units.firstOrNull()?.id.orEmpty()) }
    var inputText by remember { mutableStateOf("1") }

    val inputVal = inputText.replace(',', '.').toDoubleOrNull()
    val converted = if (inputVal != null) {
        UnitConverterEngine.convert(category, inputVal, fromId, toId)
    } else {
        Double.NaN
    }
    val formatted = if (converted.isFinite()) formatNumber(converted) else "-"

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            KrillionDropdownSelector(
                items = UnitCategory.entries,
                selectedItem = category,
                itemLabel = { cat -> cat.name.lowercase().replaceFirstChar { it.uppercase() } },
                onSelect = { category = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text(appString(R.string.tools_input_value)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            val fromUnit = units.firstOrNull { it.id == fromId } ?: units.firstOrNull()
            val toUnit = units.firstOrNull { it.id == toId } ?: units.firstOrNull()
            if (fromUnit != null && toUnit != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KrillionDropdownSelector(
                            items = units,
                            selectedItem = fromUnit,
                            itemLabel = { u -> "${u.label} (${u.symbol})" },
                            onSelect = { fromId = it.id },
                            prefixLabel = appString(R.string.tools_from_unit),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        KrillionDropdownSelector(
                            items = units,
                            selectedItem = toUnit,
                            itemLabel = { u -> "${u.label} (${u.symbol})" },
                            onSelect = { toId = it.id },
                            prefixLabel = appString(R.string.tools_to_unit),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    IconButton(
                        onClick = {
                            val prev = fromId
                            fromId = toId
                            toId = prev
                        },
                    ) {
                        Icon(Icons.Outlined.SwapHoriz, contentDescription = appString(R.string.tools_swap))
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "$formatted ${units.firstOrNull { it.id == toId }?.symbol.orEmpty()}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Result", formatted))
                                onShowMessage(appResources.getString(R.string.calc_copied))
                            },
                            enabled = converted.isFinite(),
                        ) {
                            Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(appString(R.string.cd_copy))
                        }
                        Button(
                            onClick = { onSendToCalculator(formatted) },
                            enabled = converted.isFinite(),
                        ) {
                            Icon(Icons.Outlined.Calculate, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(appString(R.string.tools_use_in_calc))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgrammerPane(modifier: Modifier = Modifier) {
    var base by remember { mutableStateOf(NumberBase.DEC) }
    var valueA by remember { mutableStateOf("255") }
    var valueB by remember { mutableStateOf("15") }
    var bitwiseOp by remember { mutableStateOf(BitwiseOp.AND) }

    val parsedA = ProgrammerBaseEngine.parseLong(valueA, base)
    val parsedB = ProgrammerBaseEngine.parseLong(valueB, base) ?: 0L
    val bitResult = parsedA?.let { ProgrammerBaseEngine.applyBitwise(it, parsedB, bitwiseOp) }
    val baseFormats = parsedA?.let { ProgrammerBaseEngine.formatAllBases(it) }.orEmpty()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberBase.entries.forEach { b ->
                    FilterChip(
                        selected = b == base,
                        onClick = { base = b },
                        label = { Text(b.label) },
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = valueA,
                onValueChange = { valueA = it.uppercase() },
                label = { Text("A (${base.label})") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NumberBase.entries.forEach { b ->
                        Text(
                            text = "${b.label}: ${baseFormats[b] ?: "-"}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
        item {
            KrillionDropdownSelector(
                items = BitwiseOp.entries,
                selectedItem = bitwiseOp,
                itemLabel = { op -> op.name },
                onSelect = { bitwiseOp = it },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (bitwiseOp != BitwiseOp.NOT) {
            item {
                OutlinedTextField(
                    value = valueB,
                    onValueChange = { valueB = it.uppercase() },
                    label = { Text("B (${base.label})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${bitwiseOp.name} DEC: ${bitResult?.toString(10) ?: "-"}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "HEX: ${bitResult?.toULong()?.toString(16)?.uppercase() ?: "-"}  •  BIN: ${bitResult?.toULong()?.toString(2) ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

@Composable
private fun DateTimeMathPane(modifier: Modifier = Modifier) {
    val todayStr = remember { LocalDate.now().toString() }
    var startDate by remember { mutableStateOf(todayStr) }
    var endDate by remember { mutableStateOf(LocalDate.now().plusDays(30).toString()) }
    var deltaDays by remember { mutableStateOf("45") }
    var durHours by remember { mutableStateOf("2") }
    var durMins by remember { mutableStateOf("30") }
    var durFactor by remember { mutableStateOf("3") }

    val diff = TimeDeltaEngine.daysBetween(startDate, endDate)
    val addedDate = deltaDays.toLongOrNull()?.let { TimeDeltaEngine.addDays(startDate, it) }
    val scaled = TimeDeltaEngine.scaleDuration(
        hours = durHours.toIntOrNull() ?: 0,
        minutes = durMins.toIntOrNull() ?: 0,
        multiplier = durFactor.replace(',', '.').toDoubleOrNull() ?: 1.0,
    )

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(appString(R.string.tools_date_diff_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text(appString(R.string.tools_start_date)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = endDate,
                            onValueChange = { endDate = it },
                            label = { Text(appString(R.string.tools_end_date)) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = diff?.let { appString(R.string.tools_days_between_res, it) } ?: "-",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedTextField(
                        value = deltaDays,
                        onValueChange = { deltaDays = it },
                        label = { Text(appString(R.string.tools_add_days_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = addedDate?.let { appString(R.string.tools_target_date_res, it) } ?: "-",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(appString(R.string.tools_time_scale_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durHours,
                            onValueChange = { durHours = it.filter(Char::isDigit) },
                            label = { Text("H") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = durMins,
                            onValueChange = { durMins = it.filter(Char::isDigit) },
                            label = { Text("M") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = durFactor,
                            onValueChange = { durFactor = it },
                            label = { Text("x") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text(
                        text = scaled?.let { (h, m) -> "${h}h ${m}m" } ?: "-",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FormulasPane(
    toolsDatabase: CalculatorToolsDatabase,
    selectedFilterId: String?,
    onSelectFilterId: (String?) -> Unit,
    onCreateFilter: (String, String) -> Unit,
    onUpdateFilter: (String, String, String) -> Unit,
    onDeleteFilter: (String) -> Unit,
    onMoveFilter: (String, Int) -> Unit,
    onResetDefaultFilters: () -> Unit,
    onUpsertFormula: (CustomFormulaItem) -> Unit,
    onDeleteFormula: (String) -> Unit,
    onSendToCalculator: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingFormula by remember { mutableStateOf<CustomFormulaItem?>(null) }

    val activeFilter = toolsDatabase.filters.firstOrNull { it.id == selectedFilterId }
    val filtered = remember(toolsDatabase.formulas, selectedFilterId, activeFilter) {
        if (selectedFilterId == null || activeFilter == null) {
            toolsDatabase.formulas
        } else {
            val ruleTokens = activeFilter.rule.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            toolsDatabase.formulas.filter { f ->
                f.filterId == activeFilter.id ||
                    ruleTokens.any { tok ->
                        f.name.lowercase().contains(tok) || f.description.lowercase().contains(tok) || f.id.lowercase().contains(tok)
                    }
            }
        }
    }

    Column(modifier = modifier) {
        KrillionEditableFilterBar(
            filters = toolsDatabase.filters,
            selectedFilterId = selectedFilterId,
            onSelectFilter = onSelectFilterId,
            onCreateFilter = onCreateFilter,
            onUpdateFilter = onUpdateFilter,
            onDeleteFilter = onDeleteFilter,
            onMoveFilter = onMoveFilter,
            onResetDefaults = onResetDefaultFilters,
            showRuleField = true,
            ruleHint = "bmi,discount,ohm",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            OutlinedButton(
                onClick = {
                    editingFormula = CustomFormulaItem(
                        name = "",
                        expression = "",
                        filterId = selectedFilterId ?: toolsDatabase.filters.firstOrNull()?.id ?: "general",
                    )
                },
            ) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(appString(R.string.tools_new_formula))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = filtered, key = { it.id }) { formula ->
                val evalResult = remember(formula.expression) {
                    runCatching {
                        val parsed = MathParser.parse(formula.expression)
                        val v = parsed.evaluate()
                        if (v.isFinite()) formatNumber(v) else "-"
                    }.getOrDefault("-")
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSendToCalculator(formula.expression) },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(formula.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${formula.expression} = $evalResult",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (formula.description.isNotBlank()) {
                                Text(
                                    text = formula.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(onClick = { editingFormula = formula }) {
                            Icon(Icons.Outlined.Edit, contentDescription = appString(DesignR.string.krillion_filter_edit))
                        }
                        IconButton(onClick = { onDeleteFormula(formula.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(R.string.cd_delete))
                        }
                    }
                }
            }
        }
    }

    editingFormula?.let { initial ->
        var name by remember(initial) { mutableStateOf(initial.name) }
        var expr by remember(initial) { mutableStateOf(initial.expression) }
        var desc by remember(initial) { mutableStateOf(initial.description) }
        AlertDialog(
            onDismissRequest = { editingFormula = null },
            title = { Text(appString(R.string.tools_new_formula)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(appString(R.string.tools_formula_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = expr,
                        onValueChange = { expr = it },
                        label = { Text(appString(R.string.tools_formula_expr)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(appString(R.string.tools_formula_desc)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpsertFormula(
                            initial.copy(
                                name = name.trim(),
                                expression = expr.trim(),
                                description = desc.trim(),
                            ),
                        )
                        editingFormula = null
                    },
                    enabled = name.isNotBlank() && expr.isNotBlank(),
                ) {
                    Text(appString(DesignR.string.krillion_btn_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingFormula = null }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

// Painel offline de operações com matrizes quadradas 2x2 e 3x3
@Composable
private fun MatrixPane(
    onSendToCalculator: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    var size by remember { mutableStateOf(2) }
    var op by remember { mutableStateOf(MatrixOp.ADD) }
    var valuesA by remember(size) {
        mutableStateOf(
            if (size == 2) listOf("1", "2", "3", "4")
            else listOf("1", "0", "0", "0", "2", "0", "0", "0", "3"),
        )
    }
    var valuesB by remember(size) {
        mutableStateOf(
            if (size == 2) listOf("5", "6", "7", "8")
            else listOf("1", "0", "0", "0", "1", "0", "0", "0", "1"),
        )
    }

    val needsB = op == MatrixOp.ADD || op == MatrixOp.SUB || op == MatrixOp.MUL
    val matrixA = remember(size, valuesA) {
        MatrixData(size, valuesA.map { it.replace(',', '.').toDoubleOrNull() ?: 0.0 })
    }
    val matrixB = remember(size, valuesB) {
        MatrixData(size, valuesB.map { it.replace(',', '.').toDoubleOrNull() ?: 0.0 })
    }

    val scalarResult: Double? = when (op) {
        MatrixOp.DET_A -> MatrixEngine.determinant(matrixA)
        MatrixOp.TRACE_A -> MatrixEngine.trace(matrixA)
        else -> null
    }
    val matrixResult: MatrixData? = when (op) {
        MatrixOp.ADD -> MatrixEngine.add(matrixA, matrixB)
        MatrixOp.SUB -> MatrixEngine.subtract(matrixA, matrixB)
        MatrixOp.MUL -> MatrixEngine.multiply(matrixA, matrixB)
        MatrixOp.TRANSPOSE_A -> MatrixEngine.transpose(matrixA)
        MatrixOp.INVERSE_A -> MatrixEngine.inverse(matrixA)
        else -> null
    }
    val singularError = op == MatrixOp.INVERSE_A && matrixResult == null
    val resultText = when {
        singularError -> appString(R.string.matrix_singular)
        scalarResult != null -> formatNumber(scalarResult)
        matrixResult != null -> MatrixEngine.formatMatrix(matrixResult)
        else -> "-"
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = KrillionTokens.ListPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KrillionDropdownSelector(
                    items = listOf(2, 3),
                    selectedItem = size,
                    itemLabel = { n -> appString(if (n == 2) R.string.matrix_size_2 else R.string.matrix_size_3) },
                    onSelect = { size = it },
                )
                KrillionDropdownSelector(
                    items = MatrixOp.entries,
                    selectedItem = op,
                    itemLabel = { item ->
                        val res = when (item) {
                            MatrixOp.ADD -> R.string.matrix_op_add
                            MatrixOp.SUB -> R.string.matrix_op_sub
                            MatrixOp.MUL -> R.string.matrix_op_mul
                            MatrixOp.DET_A -> R.string.matrix_op_det
                            MatrixOp.TRACE_A -> R.string.matrix_op_trace
                            MatrixOp.TRANSPOSE_A -> R.string.matrix_op_transpose
                            MatrixOp.INVERSE_A -> R.string.matrix_op_inverse
                        }
                        appString(res)
                    },
                    onSelect = { op = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            MatrixInputGrid(
                title = appString(R.string.matrix_a),
                size = size,
                values = valuesA,
                onValueChange = { idx, next ->
                    valuesA = valuesA.toMutableList().also { it[idx] = next }
                },
            )
        }

        if (needsB) {
            item {
                MatrixInputGrid(
                    title = appString(R.string.matrix_b),
                    size = size,
                    values = valuesB,
                    onValueChange = { idx, next ->
                        valuesB = valuesB.toMutableList().also { it[idx] = next }
                    },
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(KrillionTokens.CardRadius),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = resultText,
                        style = if (scalarResult != null) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (singularError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Matrix", resultText))
                                onShowMessage(appResources.getString(R.string.calc_copied))
                            },
                            enabled = !singularError,
                        ) {
                            Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(appString(R.string.cd_copy))
                        }
                        if (scalarResult != null) {
                            Button(onClick = { onSendToCalculator(resultText) }) {
                                Icon(Icons.Outlined.Calculate, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(appString(R.string.tools_use_in_calc))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatrixInputGrid(
    title: String,
    size: Int,
    values: List<String>,
    onValueChange: (Int, String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        for (r in 0 until size) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (c in 0 until size) {
                    val idx = r * size + c
                    OutlinedTextField(
                        value = values.getOrElse(idx) { "0" },
                        onValueChange = { onValueChange(idx, it) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
