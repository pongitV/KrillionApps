package com.krillion.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.calculator.data.CalculatorToolsRepository
import com.krillion.calculator.data.HistoryRepository
import com.krillion.calculator.engine.AngleMode
import com.krillion.calculator.engine.SolverMode
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import kotlinx.coroutines.launch

class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val historyRepository = remember { HistoryRepository(applicationContext) }
        val toolsRepository = remember { CalculatorToolsRepository(applicationContext) }
        val history by historyRepository.history
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val toolsDb by toolsRepository.database.collectAsStateWithLifecycle()
        val coroutineScope = rememberCoroutineScope()

        // Hoist UI state above hostContent so both water layers render identically
        var selectedTab by rememberSaveable { mutableStateOf(CalculatorTab.CALCULATE) }
        var selectedSolverMode by rememberSaveable { mutableStateOf(SolverMode.DERIVATIVE) }
        var angleMode by rememberSaveable { mutableStateOf(AngleMode.DEG) }
        var selectedToolsFilterId by rememberSaveable { mutableStateOf<String?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var showHistorySheet by rememberSaveable { mutableStateOf(false) }
        var expression by rememberSaveable { mutableStateOf("") }
        var solverExpression by rememberSaveable { mutableStateOf("x^3 - 3x") }

        hostContent {
            CalculatorApp(
                appState = appState,
                history = history,
                toolsDatabase = toolsDb,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedSolverMode = selectedSolverMode,
                onSelectSolverMode = { selectedSolverMode = it },
                angleMode = angleMode,
                onToggleAngleMode = {
                    angleMode = if (angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
                },
                selectedToolsFilterId = selectedToolsFilterId,
                onSelectToolsFilterId = { selectedToolsFilterId = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                showHistorySheet = showHistorySheet,
                onShowHistorySheet = { showHistorySheet = it },
                expression = expression,
                onExpressionChange = { expression = it },
                solverExpression = solverExpression,
                onSolverExpressionChange = { solverExpression = it },
                onSaveHistory = { expr, result, symbolic ->
                    coroutineScope.launch {
                        historyRepository.addEntry(expr, result, symbolic)
                    }
                },
                onRemoveHistory = { id ->
                    coroutineScope.launch {
                        historyRepository.removeEntry(id)
                    }
                },
                onClearHistory = {
                    coroutineScope.launch {
                        historyRepository.clearAll()
                    }
                },
                onCreateToolsFilter = { label, rule ->
                    coroutineScope.launch { toolsRepository.createFilter(label, rule) }
                },
                onUpdateToolsFilter = { id, label, rule ->
                    coroutineScope.launch { toolsRepository.updateFilter(id, label, rule) }
                },
                onDeleteToolsFilter = { id ->
                    coroutineScope.launch { toolsRepository.deleteFilter(id) }
                },
                onMoveToolsFilter = { id, delta ->
                    coroutineScope.launch { toolsRepository.moveFilter(id, delta) }
                },
                onResetDefaultToolsFilters = {
                    coroutineScope.launch { toolsRepository.resetDefaultFilters() }
                },
                onUpsertFormula = { formula ->
                    coroutineScope.launch { toolsRepository.upsertFormula(formula) }
                },
                onDeleteFormula = { id ->
                    coroutineScope.launch { toolsRepository.deleteFormula(id) }
                },
            )
        }
    }
}
