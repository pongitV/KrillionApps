package com.krillion.calculator

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.calculator.data.HistoryRepository
import com.krillion.calculator.engine.SolverMode
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import kotlinx.coroutines.launch

open class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val historyRepository = remember { HistoryRepository(applicationContext) }
        val history by historyRepository.history
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val coroutineScope = rememberCoroutineScope()

        // Hoist UI state above hostContent so both water layers render identically
        var selectedTab by rememberSaveable { mutableStateOf(CalculatorTab.CALCULATE) }
        var selectedSolverMode by rememberSaveable { mutableStateOf(SolverMode.DERIVATIVE) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var showHistorySheet by rememberSaveable { mutableStateOf(false) }
        var expression by rememberSaveable { mutableStateOf("") }
        var solverExpression by rememberSaveable { mutableStateOf("x^3 - 3x") }

        hostContent {
            CalculatorApp(
                appState = appState,
                history = history,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                selectedSolverMode = selectedSolverMode,
                onSelectSolverMode = { selectedSolverMode = it },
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
            )
        }
    }
}

class LauncherDark : MainActivity()

class LauncherLight : MainActivity()
