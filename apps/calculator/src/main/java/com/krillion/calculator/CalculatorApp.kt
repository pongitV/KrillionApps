package com.krillion.calculator

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.calculator.data.CalculatorToolsDatabase
import com.krillion.calculator.data.CustomFormulaItem
import com.krillion.calculator.data.HistoryEntry
import com.krillion.calculator.engine.AngleMode
import com.krillion.calculator.engine.MathParser
import com.krillion.calculator.engine.SolverMode
import com.krillion.calculator.engine.evaluate
import com.krillion.calculator.engine.formatNumber
import com.krillion.calculator.engine.hasAnyVariable
import com.krillion.calculator.ui.CalculatorKeypad
import com.krillion.calculator.ui.GraphsScreen
import com.krillion.calculator.ui.ScientificDropdownBar
import com.krillion.calculator.ui.SolverScreen
import com.krillion.calculator.ui.ToolsScreen
import com.krillion.calculator.ui.labelRes
import com.krillion.core.common.KrillionShareHelper
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionTabTransition
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.launch

enum class CalculatorTab(
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    CALCULATE(
        labelRes = R.string.tab_calculate,
        selectedIcon = Icons.Rounded.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
    ),
    GRAPHS(
        labelRes = R.string.tab_graphs,
        selectedIcon = Icons.AutoMirrored.Rounded.ShowChart,
        unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart,
    ),
    SOLVER(
        labelRes = R.string.tab_solver,
        selectedIcon = Icons.Rounded.Functions,
        unselectedIcon = Icons.Outlined.Functions,
    ),
    TOOLS(
        labelRes = R.string.tab_tools,
        selectedIcon = Icons.Rounded.SwapHoriz,
        unselectedIcon = Icons.Outlined.SwapHoriz,
    ),
}

private enum class HistorySheetMode {
    VIEW_CALCULATE,
    PICK_FOR_GRAPH,
    PICK_FOR_SOLVER,
}

@Composable
fun CalculatorApp(
    appState: KrillionAppState,
    history: List<HistoryEntry>,
    toolsDatabase: CalculatorToolsDatabase,
    selectedTab: CalculatorTab,
    onSelectTab: (CalculatorTab) -> Unit,
    selectedSolverMode: SolverMode,
    onSelectSolverMode: (SolverMode) -> Unit,
    angleMode: AngleMode,
    onToggleAngleMode: () -> Unit,
    selectedToolsFilterId: String?,
    onSelectToolsFilterId: (String?) -> Unit,
    showSettingsScreen: Boolean,
    onShowSettingsScreen: (Boolean) -> Unit,
    showHistorySheet: Boolean,
    onShowHistorySheet: (Boolean) -> Unit,
    expression: String,
    onExpressionChange: (String) -> Unit,
    solverExpression: String,
    onSolverExpressionChange: (String) -> Unit,
    onSaveHistory: (expression: String, result: String, isSymbolic: Boolean) -> Unit,
    onRemoveHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onCreateToolsFilter: (String, String) -> Unit,
    onUpdateToolsFilter: (String, String, String) -> Unit,
    onDeleteToolsFilter: (String) -> Unit,
    onMoveToolsFilter: (String, Int) -> Unit,
    onResetDefaultToolsFilters: () -> Unit,
    onUpsertFormula: (CustomFormulaItem) -> Unit,
    onDeleteFormula: (String) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var historySheetMode by rememberSaveable { mutableStateOf(HistorySheetMode.VIEW_CALCULATE) }

    fun showMessage(msg: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = showSettingsScreen) { onShowSettingsScreen(false) }
    com.krillion.core.designsystem.components.KrillionTabBackStackHandler(
        currentTab = selectedTab,
        onNavigateToTab = onSelectTab,
        enabled = !showSettingsScreen,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrillionTopAppBar(
                title = when (selectedTab) {
                    CalculatorTab.CALCULATE -> appString(R.string.app_name)
                    CalculatorTab.GRAPHS -> appString(R.string.tab_graphs)
                    CalculatorTab.SOLVER -> appString(selectedSolverMode.labelRes())
                    CalculatorTab.TOOLS -> appString(R.string.tab_tools)
                },
                showSettingsScreen = showSettingsScreen,
                themeTransitionState = appState.themeTransitionState,
                onOpenSettings = { onShowSettingsScreen(true) },
                onBackFromSettings = { onShowSettingsScreen(false) },
                actions = {
                    IconButton(
                        onClick = {
                            historySheetMode = when (selectedTab) {
                                CalculatorTab.CALCULATE, CalculatorTab.TOOLS -> HistorySheetMode.VIEW_CALCULATE
                                CalculatorTab.GRAPHS -> HistorySheetMode.PICK_FOR_GRAPH
                                CalculatorTab.SOLVER -> HistorySheetMode.PICK_FOR_SOLVER
                            }
                            onShowHistorySheet(true)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = appString(R.string.cd_history),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (!showSettingsScreen) {
                val navItems = CalculatorTab.entries.map { tab ->
                    val label = appString(tab.labelRes)
                    KrillionNavItem(label = label, icon = tab.unselectedIcon, selectedIcon = tab.selectedIcon, contentDescription = label)
                }
                KrillionGlideNavigationBar(
                    items = navItems,
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { idx -> onSelectTab(CalculatorTab.entries[idx]) },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        val lastNumericResult = remember(history) {
            history.firstOrNull { !it.isSymbolic && it.result.toDoubleOrNull() != null }?.result
        }

        KrillionTabTransition(
            targetState = if (showSettingsScreen) null else selectedTab,
            modifier = Modifier.fillMaxSize(),
        ) { activeTab ->
        if (activeTab == null) {
            KrillionSettingsScreen(
                themePreferences = appState.themePreferences,
                versionName = BuildConfig.VERSION_NAME,
                privacySummary = appString(R.string.pref_privacy_sub),
                onDynamicColorChange = appState.onDynamicColorChange,
                onLanguageChange = appState.onLanguageChange,
                modifier = Modifier.padding(innerPadding),
            )
        } else {
            when (activeTab) {
            CalculatorTab.CALCULATE -> CalculateScreen(
                expression = expression,
                angleMode = angleMode,
                lastAnswer = lastNumericResult,
                onToggleAngleMode = onToggleAngleMode,
                onCopyToast = { showMessage(appResources.getString(R.string.calc_copied)) },
                onExpressionChange = onExpressionChange,
                onEvaluateAndSave = { exprText ->
                    val parsed = runCatching { MathParser.parse(exprText) }.getOrNull()
                    if (parsed == null) {
                        showMessage(appResources.getString(R.string.calc_invalid_expr))
                        return@CalculateScreen
                    }
                    if (parsed.hasAnyVariable()) {
                        onSaveHistory(exprText, "f(x) = $exprText", true)
                        showMessage(appResources.getString(R.string.calc_symbolic_saved))
                    } else {
                        val value = parsed.evaluate(angleMode = angleMode)
                        if (!value.isFinite()) {
                            showMessage(appResources.getString(R.string.calc_invalid_expr))
                        } else {
                            val formatted = formatNumber(value)
                            onSaveHistory(exprText, formatted, false)
                            onExpressionChange(formatted)
                        }
                    }
                },
                modifier = Modifier.padding(innerPadding),
            )

            CalculatorTab.GRAPHS -> GraphsScreen(
                history = history,
                expression = expression,
                onImportFromHistory = {
                    historySheetMode = HistorySheetMode.PICK_FOR_GRAPH
                    onShowHistorySheet(true)
                },
                onGoToCalculate = { onSelectTab(CalculatorTab.CALCULATE) },
                modifier = Modifier.padding(innerPadding),
            )

            CalculatorTab.SOLVER -> SolverScreen(
                mode = selectedSolverMode,
                onSelectMode = onSelectSolverMode,
                expression = solverExpression,
                onExpressionChange = onSolverExpressionChange,
                onSaveToHistory = { expr, res, symbolic ->
                    onSaveHistory(expr, res, symbolic)
                    showMessage(appResources.getString(R.string.solver_saved_toast))
                },
                onPlotExpression = { expr ->
                    onExpressionChange(expr)
                    onSelectTab(CalculatorTab.GRAPHS)
                },
                modifier = Modifier.padding(innerPadding),
            )

            CalculatorTab.TOOLS -> ToolsScreen(
                toolsDatabase = toolsDatabase,
                selectedFilterId = selectedToolsFilterId,
                onSelectFilterId = onSelectToolsFilterId,
                onCreateFilter = onCreateToolsFilter,
                onUpdateFilter = onUpdateToolsFilter,
                onDeleteFilter = onDeleteToolsFilter,
                onMoveFilter = onMoveToolsFilter,
                onResetDefaultFilters = onResetDefaultToolsFilters,
                onUpsertFormula = onUpsertFormula,
                onDeleteFormula = onDeleteFormula,
                onSendToCalculator = { expr ->
                    onExpressionChange(expr)
                    onSelectTab(CalculatorTab.CALCULATE)
                },
                onShowMessage = ::showMessage,
                modifier = Modifier.padding(innerPadding),
            )
            }
        }
        }
    }

    if (showHistorySheet) {
        HistoryBottomSheet(
            history = history,
            isPicking = historySheetMode != HistorySheetMode.VIEW_CALCULATE,
            onDismiss = { onShowHistorySheet(false) },
            onSelectEntry = { entry ->
                when (historySheetMode) {
                    HistorySheetMode.VIEW_CALCULATE -> {
                        onExpressionChange(entry.expression)
                        onSelectTab(CalculatorTab.CALCULATE)
                    }

                    HistorySheetMode.PICK_FOR_GRAPH -> {
                        onExpressionChange(entry.expression)
                        onSelectTab(CalculatorTab.GRAPHS)
                    }

                    HistorySheetMode.PICK_FOR_SOLVER -> {
                        onSolverExpressionChange(entry.expression)
                        onSelectTab(CalculatorTab.SOLVER)
                    }
                }
                onShowHistorySheet(false)
            },
            onDeleteEntry = onRemoveHistory,
            onClearAll = onClearHistory,
        )
    }
}

@Composable
private fun CalculateScreen(
    expression: String,
    angleMode: AngleMode,
    lastAnswer: String?,
    onToggleAngleMode: () -> Unit,
    onCopyToast: () -> Unit,
    onExpressionChange: (String) -> Unit,
    onEvaluateAndSave: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val livePreview = remember(expression, angleMode) {
        if (expression.isBlank()) {
            ""
        } else {
            val parsed = runCatching { MathParser.parse(expression) }.getOrNull()
            when {
                parsed == null -> ""
                parsed.hasAnyVariable() -> "f(x)"
                else -> {
                    val v = parsed.evaluate(angleMode = angleMode)
                    if (v.isFinite()) formatNumber(v) else ""
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Cartão do visor com botão rápido para enviar cálculo ao Notes/outros apps
        val context = LocalContext.current
        val appResources = LocalAppResources.current
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = true,
                        onClick = onToggleAngleMode,
                        label = {
                            Text(
                                text = if (angleMode == AngleMode.DEG) {
                                    appString(R.string.angle_deg)
                                } else {
                                    appString(R.string.angle_rad)
                                },
                            )
                        },
                    )
                    if (lastAnswer != null) {
                        FilterChip(
                            selected = false,
                            onClick = { onExpressionChange(expression + lastAnswer) },
                            label = { Text(appString(R.string.btn_ans)) },
                        )
                    }
                    if (expression.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val textToCopy = livePreview.ifBlank { expression }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText(appResources.getString(R.string.app_name), textToCopy))
                                onCopyToast()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = appString(R.string.cd_copy),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = {
                                val shareBody = if (livePreview.isNotBlank()) {
                                    "$expression = $livePreview"
                                } else {
                                    expression
                                }
                                KrillionShareHelper.sharePlainText(
                                    context = context,
                                    title = appResources.getString(R.string.app_name),
                                    body = shareBody,
                                    chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                )
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = appString(DesignR.string.krillion_cd_share),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End,
                ) {
                Text(
                    text = expression.ifEmpty { appString(R.string.calc_expression_placeholder) },
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                    fontWeight = FontWeight.Medium,
                    color = if (expression.isEmpty()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = livePreview,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            }
        }

        // Fixed zero-scroll scientific dropdown bar
        ScientificDropdownBar(
            onInsert = { token -> onExpressionChange(expression + token) },
        )

        // Shared 4x5 keypad
        CalculatorKeypad(
            buttonHeight = 46.dp,
            thirdTopLabel = "%",
            onThirdTopClick = { onExpressionChange("$expression%") },
            onClear = { onExpressionChange("") },
            onBackspace = {
                if (expression.isNotEmpty()) {
                    onExpressionChange(expression.dropLast(1))
                }
            },
            onAppend = { token -> onExpressionChange(expression + token) },
            onEquals = {
                if (expression.isNotBlank()) {
                    onEvaluateAndSave(expression)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryBottomSheet(
    history: List<HistoryEntry>,
    isPicking: Boolean,
    onDismiss: () -> Unit,
    onSelectEntry: (HistoryEntry) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onClearAll: () -> Unit,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appString(if (isPicking) R.string.history_pick_title else R.string.history_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text(appString(R.string.history_clear_all))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (history.isEmpty()) {
                Box(modifier = Modifier.height(220.dp)) {
                    KrillionEmptyState(
                        icon = Icons.Outlined.History,
                        title = appString(R.string.history_empty_title),
                        subtitle = appString(R.string.history_empty_subtitle),
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    items(items = history, key = { it.id }) { entry ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectEntry(entry) },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.expression,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "= ${entry.result}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        KrillionShareHelper.sharePlainText(
                                            context = context,
                                            title = entry.expression,
                                            body = "${entry.expression} = ${entry.result}",
                                            chooserTitle = appResources.getString(DesignR.string.krillion_cd_share),
                                        )
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Share,
                                        contentDescription = appString(DesignR.string.krillion_cd_share),
                                    )
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = appString(R.string.cd_delete),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
