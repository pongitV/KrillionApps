package com.krillion.calculator.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.KrillionOriginMenu
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.calculator.R
import com.krillion.calculator.engine.CalculusEngine
import com.krillion.calculator.engine.MathParser
import com.krillion.calculator.engine.OdeStepPoint
import com.krillion.calculator.engine.SolverMode
import com.krillion.calculator.engine.evaluate
import com.krillion.calculator.engine.formatNumber
import com.krillion.calculator.engine.toPrettyString
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString

fun SolverMode.labelRes(): Int = when (this) {
    SolverMode.DERIVATIVE -> R.string.solver_derivative
    SolverMode.INTEGRAL -> R.string.solver_integral
    SolverMode.DIFFERENTIAL -> R.string.solver_differential
    SolverMode.SERIES -> R.string.solver_series
    SolverMode.ROOTS_LIMITS -> R.string.solver_roots_limits
}

private enum class SolverField {
    EXPR,
    PARAM_1,
    PARAM_2,
    PARAM_3,
}

private sealed interface SolverOutput {
    data class Error(val message: String) : SolverOutput
    data class DerivativeOut(
        val symbolicText: String,
        val evalAtX: Double?,
        val evaluatedValue: Double?,
    ) : SolverOutput

    data class IntegralOut(
        val antiderivativeText: String?,
        val boundA: Double,
        val boundB: Double,
        val definiteValue: Double,
    ) : SolverOutput

    data class OdeOut(
        val targetX: Double,
        val finalY: Double,
        val points: List<OdeStepPoint>,
    ) : SolverOutput

    data class TaylorOut(
        val polynomialText: String,
        val evalX: Double?,
        val approxValue: Double?,
    ) : SolverOutput

    data class SumOut(
        val sumValue: Double,
    ) : SolverOutput

    data class RootsLimitsOut(
        val minX: Double,
        val maxX: Double,
        val roots: List<Double>,
        val approachA: Double,
        val leftLimit: Double,
        val rightLimit: Double,
        val estimatedLimit: Double,
    ) : SolverOutput
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolverScreen(
    mode: SolverMode,
    onSelectMode: (SolverMode) -> Unit,
    expression: String,
    onExpressionChange: (String) -> Unit,
    onSaveToHistory: (expr: String, result: String, isSymbolic: Boolean) -> Unit,
    onPlotExpression: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalAppResources.current
    var showModeMenu by rememberSaveable { mutableStateOf(false) }
    var activeField by rememberSaveable(mode) { mutableStateOf(SolverField.EXPR) }

    var evalXText by rememberSaveable { mutableStateOf("2") }
    var boundAText by rememberSaveable { mutableStateOf("0") }
    var boundBText by rememberSaveable { mutableStateOf("2") }
    var odeX0Text by rememberSaveable { mutableStateOf("0") }
    var odeY0Text by rememberSaveable { mutableStateOf("1") }
    var odeTargetXText by rememberSaveable { mutableStateOf("1") }
    var isTaylorSeries by rememberSaveable { mutableStateOf(true) }
    var seriesCenterText by rememberSaveable { mutableStateOf("0") }
    var seriesOrderText by rememberSaveable { mutableStateOf("4") }
    var seriesEvalXText by rememberSaveable { mutableStateOf("") }
    var sumStartText by rememberSaveable { mutableStateOf("1") }
    var sumEndText by rememberSaveable { mutableStateOf("10") }
    var rootsMinText by rememberSaveable { mutableStateOf("-10") }
    var rootsMaxText by rememberSaveable { mutableStateOf("10") }
    var limitAText by rememberSaveable { mutableStateOf("0") }

    var output by remember(mode) { mutableStateOf<SolverOutput?>(null) }

    fun getFieldValue(field: SolverField): String = when (field) {
        SolverField.EXPR -> expression
        SolverField.PARAM_1 -> when (mode) {
            SolverMode.DERIVATIVE -> evalXText
            SolverMode.INTEGRAL -> boundAText
            SolverMode.DIFFERENTIAL -> odeX0Text
            SolverMode.SERIES -> if (isTaylorSeries) seriesCenterText else sumStartText
            SolverMode.ROOTS_LIMITS -> rootsMinText
        }

        SolverField.PARAM_2 -> when (mode) {
            SolverMode.INTEGRAL -> boundBText
            SolverMode.DIFFERENTIAL -> odeY0Text
            SolverMode.SERIES -> if (isTaylorSeries) seriesOrderText else sumEndText
            SolverMode.ROOTS_LIMITS -> rootsMaxText
            SolverMode.DERIVATIVE -> ""
        }

        SolverField.PARAM_3 -> when (mode) {
            SolverMode.DIFFERENTIAL -> odeTargetXText
            SolverMode.SERIES -> if (isTaylorSeries) seriesEvalXText else ""
            SolverMode.ROOTS_LIMITS -> limitAText
            else -> ""
        }
    }

    fun setFieldValue(field: SolverField, value: String) {
        when (field) {
            SolverField.EXPR -> onExpressionChange(value)
            SolverField.PARAM_1 -> when (mode) {
                SolverMode.DERIVATIVE -> evalXText = value
                SolverMode.INTEGRAL -> boundAText = value
                SolverMode.DIFFERENTIAL -> odeX0Text = value
                SolverMode.SERIES -> if (isTaylorSeries) seriesCenterText = value else sumStartText = value
                SolverMode.ROOTS_LIMITS -> rootsMinText = value
            }

            SolverField.PARAM_2 -> when (mode) {
                SolverMode.INTEGRAL -> boundBText = value
                SolverMode.DIFFERENTIAL -> odeY0Text = value
                SolverMode.SERIES -> if (isTaylorSeries) seriesOrderText = value else sumEndText = value
                SolverMode.ROOTS_LIMITS -> rootsMaxText = value
                SolverMode.DERIVATIVE -> Unit
            }

            SolverField.PARAM_3 -> when (mode) {
                SolverMode.DIFFERENTIAL -> odeTargetXText = value
                SolverMode.SERIES -> if (isTaylorSeries) seriesEvalXText = value
                SolverMode.ROOTS_LIMITS -> limitAText = value
                else -> Unit
            }
        }
    }

    fun appendToActiveField(token: String) {
        setFieldValue(activeField, getFieldValue(activeField) + token)
    }

    fun backspaceActiveField() {
        val current = getFieldValue(activeField)
        if (current.isNotEmpty()) {
            setFieldValue(activeField, current.dropLast(1))
        }
    }

    fun clearActiveField() {
        setFieldValue(activeField, "")
    }

    fun solve() {
        val parsed = runCatching { MathParser.parse(expression) }.getOrElse { err ->
            output = SolverOutput.Error(
                resources.getString(R.string.solver_error_parse, err.message ?: ""),
            )
            return
        }

        output = when (mode) {
            SolverMode.DERIVATIVE -> {
                val deriv = CalculusEngine.differentiate(parsed)
                val x0 = evalXText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                if (evalXText.isNotBlank() && x0 == null) {
                    SolverOutput.Error(resources.getString(R.string.solver_error_inputs))
                } else {
                    SolverOutput.DerivativeOut(
                        symbolicText = deriv.toPrettyString(),
                        evalAtX = x0,
                        evaluatedValue = x0?.let { deriv.evaluate(x = it) },
                    )
                }
            }

            SolverMode.INTEGRAL -> {
                val a = boundAText.trim().toDoubleOrNull()
                val b = boundBText.trim().toDoubleOrNull()
                if (a == null || b == null) {
                    SolverOutput.Error(resources.getString(R.string.solver_error_inputs))
                } else {
                    val anti = CalculusEngine.indefiniteIntegral(parsed)?.toPrettyString()
                    val def = CalculusEngine.definiteIntegral(parsed, a, b)
                    SolverOutput.IntegralOut(anti, a, b, def)
                }
            }

            SolverMode.DIFFERENTIAL -> {
                val x0 = odeX0Text.trim().toDoubleOrNull()
                val y0 = odeY0Text.trim().toDoubleOrNull()
                val tx = odeTargetXText.trim().toDoubleOrNull()
                if (x0 == null || y0 == null || tx == null) {
                    SolverOutput.Error(resources.getString(R.string.solver_error_inputs))
                } else {
                    val sol = CalculusEngine.solveOdeRk4(parsed, x0, y0, tx)
                    SolverOutput.OdeOut(tx, sol.finalY, sol.points)
                }
            }

            SolverMode.SERIES -> {
                if (isTaylorSeries) {
                    val center = seriesCenterText.trim().toDoubleOrNull()
                    val order = seriesOrderText.trim().toIntOrNull()
                    val evalX = seriesEvalXText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    if (center == null || order == null || (seriesEvalXText.isNotBlank() && evalX == null)) {
                        SolverOutput.Error(resources.getString(R.string.solver_error_inputs))
                    } else {
                        val res = CalculusEngine.taylorSeries(parsed, center, order, evalX)
                        SolverOutput.TaylorOut(res.polynomialText, evalX, res.evaluatedAtX)
                    }
                } else {
                    val kStart = sumStartText.trim().toIntOrNull()
                    val kEnd = sumEndText.trim().toIntOrNull()
                    if (kStart == null || kEnd == null || kEnd - kStart > 10_000) {
                        SolverOutput.Error(resources.getString(R.string.solver_error_inputs))
                    } else {
                        SolverOutput.SumOut(CalculusEngine.finiteSum(parsed, kStart, kEnd))
                    }
                }
            }

            SolverMode.ROOTS_LIMITS -> {
                val minX = rootsMinText.trim().toDoubleOrNull()
                val maxX = rootsMaxText.trim().toDoubleOrNull()
                val a = limitAText.trim().toDoubleOrNull()
                if (minX == null || maxX == null || a == null || minX >= maxX) {
                    SolverOutput.Error(resources.getString(R.string.solver_error_inputs))
                } else {
                    val roots = CalculusEngine.findRoots(parsed, minX, maxX)
                    val lim = CalculusEngine.estimateLimit(parsed, a)
                    SolverOutput.RootsLimitsOut(
                        minX = minX,
                        maxX = maxX,
                        roots = roots,
                        approachA = a,
                        leftLimit = lim.leftValue,
                        rightLimit = lim.rightValue,
                        estimatedLimit = lim.estimatedValue,
                    )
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
        // Unified Math Visor (formula slots + live inline result)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                // Mode selector + Series subtype toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        AssistChip(
                            onClick = { showModeMenu = true },
                            label = { Text(appString(mode.labelRes()), maxLines = 1) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ArrowDropDown,
                                    contentDescription = null,
                                )
                            },
                        )
                        KrillionOriginMenu(
                            expanded = showModeMenu,
                            onDismissRequest = { showModeMenu = false },
                            transformOrigin = TransformOrigin(0.1f, 0f),
                        ) {
                            SolverMode.entries.forEach { itemMode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = appString(itemMode.labelRes()),
                                            fontWeight = if (itemMode == mode) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        onSelectMode(itemMode)
                                        showModeMenu = false
                                    },
                                )
                            }
                        }
                    }

                    if (mode == SolverMode.SERIES) {
                        SingleChoiceSegmentedButtonRow {
                            SegmentedButton(
                                selected = isTaylorSeries,
                                onClick = {
                                    isTaylorSeries = true
                                    activeField = SolverField.EXPR
                                },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                icon = {},
                                label = { Text("Taylor", fontSize = 12.sp) },
                            )
                            SegmentedButton(
                                selected = !isTaylorSeries,
                                onClick = {
                                    isTaylorSeries = false
                                    activeField = SolverField.EXPR
                                },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                icon = {},
                                label = { Text("∑", fontSize = 13.sp) },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Interactive mathematical notation formula with clickable slots
                when (mode) {
                    SolverMode.DERIVATIVE -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MathSymbolText("d/dx (")
                            MathSlotBox(
                                value = expression,
                                placeholder = "f(x)",
                                active = activeField == SolverField.EXPR,
                                onClick = { activeField = SolverField.EXPR },
                                modifier = Modifier.weight(1f),
                            )
                            MathSymbolText(")")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MathParamLabel("x₀ =")
                            MathSlotBox(
                                value = evalXText,
                                placeholder = "opt",
                                active = activeField == SolverField.PARAM_1,
                                onClick = { activeField = SolverField.PARAM_1 },
                                modifier = Modifier.widthIn(min = 64.dp, max = 110.dp),
                            )
                        }
                    }

                    SolverMode.INTEGRAL -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                MathSlotBox(
                                    value = boundBText,
                                    placeholder = "b",
                                    active = activeField == SolverField.PARAM_2,
                                    onClick = { activeField = SolverField.PARAM_2 },
                                    compact = true,
                                    modifier = Modifier.widthIn(min = 46.dp, max = 76.dp),
                                )
                                Text(
                                    text = "∫",
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Light,
                                    color = Color(0xFFFF7A22),
                                )
                                MathSlotBox(
                                    value = boundAText,
                                    placeholder = "a",
                                    active = activeField == SolverField.PARAM_1,
                                    onClick = { activeField = SolverField.PARAM_1 },
                                    compact = true,
                                    modifier = Modifier.widthIn(min = 46.dp, max = 76.dp),
                                )
                            }
                            MathSlotBox(
                                value = expression,
                                placeholder = "f(x)",
                                active = activeField == SolverField.EXPR,
                                onClick = { activeField = SolverField.EXPR },
                                modifier = Modifier.weight(1f),
                            )
                            MathSymbolText("dx")
                        }
                    }

                    SolverMode.DIFFERENTIAL -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MathSymbolText("dy/dx =")
                            MathSlotBox(
                                value = expression,
                                placeholder = "f(x, y)",
                                active = activeField == SolverField.EXPR,
                                onClick = { activeField = SolverField.EXPR },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ParamSlot("x₀=", odeX0Text, activeField == SolverField.PARAM_1) {
                                activeField = SolverField.PARAM_1
                            }
                            ParamSlot("y₀=", odeY0Text, activeField == SolverField.PARAM_2) {
                                activeField = SolverField.PARAM_2
                            }
                            ParamSlot("x=", odeTargetXText, activeField == SolverField.PARAM_3) {
                                activeField = SolverField.PARAM_3
                            }
                        }
                    }

                    SolverMode.SERIES -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MathSymbolText(if (isTaylorSeries) "T (" else "∑ (")
                            MathSlotBox(
                                value = expression,
                                placeholder = if (isTaylorSeries) "f(x)" else "f(k)",
                                active = activeField == SolverField.EXPR,
                                onClick = { activeField = SolverField.EXPR },
                                modifier = Modifier.weight(1f),
                            )
                            MathSymbolText(")")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (isTaylorSeries) {
                                ParamSlot("a=", seriesCenterText, activeField == SolverField.PARAM_1) {
                                    activeField = SolverField.PARAM_1
                                }
                                ParamSlot("n=", seriesOrderText, activeField == SolverField.PARAM_2) {
                                    activeField = SolverField.PARAM_2
                                }
                                ParamSlot("x=", seriesEvalXText, activeField == SolverField.PARAM_3, "opt") {
                                    activeField = SolverField.PARAM_3
                                }
                            } else {
                                ParamSlot("k=", sumStartText, activeField == SolverField.PARAM_1) {
                                    activeField = SolverField.PARAM_1
                                }
                                ParamSlot("..", sumEndText, activeField == SolverField.PARAM_2) {
                                    activeField = SolverField.PARAM_2
                                }
                            }
                        }
                    }

                    SolverMode.ROOTS_LIMITS -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MathSymbolText("f(x) =")
                            MathSlotBox(
                                value = expression,
                                placeholder = "f(x)",
                                active = activeField == SolverField.EXPR,
                                onClick = { activeField = SolverField.EXPR },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ParamSlot("[", rootsMinText, activeField == SolverField.PARAM_1) {
                                activeField = SolverField.PARAM_1
                            }
                            ParamSlot(",", rootsMaxText, activeField == SolverField.PARAM_2) {
                                activeField = SolverField.PARAM_2
                            }
                            ParamSlot("x→", limitAText, activeField == SolverField.PARAM_3) {
                                activeField = SolverField.PARAM_3
                            }
                        }
                    }
                }

                // Result area inside the visor
                output?.let { safeOutput ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        SolverResultContent(
                            output = safeOutput,
                            expression = expression,
                            onSaveToHistory = onSaveToHistory,
                            onPlotExpression = onPlotExpression,
                        )
                    }
                }
            }
        }

        // Embedded scientific dropdown strip + calculator keypad (no Android keyboard!)
        ScientificDropdownBar(
            onInsert = ::appendToActiveField,
            includeY = mode == SolverMode.DIFFERENTIAL,
        )

        CalculatorKeypad(
            buttonHeight = 46.dp,
            thirdTopLabel = if (mode == SolverMode.DIFFERENTIAL && activeField == SolverField.EXPR) "y" else "x",
            onThirdTopClick = {
                appendToActiveField(
                    if (mode == SolverMode.DIFFERENTIAL && activeField == SolverField.EXPR) "y" else "x",
                )
            },
            onClear = ::clearActiveField,
            onBackspace = ::backspaceActiveField,
            onAppend = ::appendToActiveField,
            onEquals = ::solve,
        )
    }
}

@Composable
private fun MathSymbolText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFFFF7A22),
    )
}

@Composable
private fun MathParamLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ParamSlot(
    prefix: String,
    value: String,
    active: Boolean,
    placeholder: String = "0",
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MathParamLabel(prefix)
        MathSlotBox(
            value = value,
            placeholder = placeholder,
            active = active,
            onClick = onClick,
            compact = true,
            modifier = Modifier.widthIn(min = 50.dp, max = 88.dp),
        )
    }
}

@Composable
private fun MathSlotBox(
    value: String,
    placeholder: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val borderColor = if (active) Color(0xFFFF7A22) else MaterialTheme.colorScheme.outlineVariant
    val bgColor = if (active) {
        Color(0xFFFF7A22).copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(onClick = onClick),
    ) {
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(if (active) 2.dp else 1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = value.ifEmpty { placeholder },
                style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.SemiBold,
                color = if (value.isEmpty()) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 4.dp else 7.dp,
                    ),
            )
        }
    }
}

@Composable
private fun SolverResultContent(
    output: SolverOutput,
    expression: String,
    onSaveToHistory: (expr: String, result: String, isSymbolic: Boolean) -> Unit,
    onPlotExpression: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when (output) {
            is SolverOutput.Error -> {
                Text(
                    text = output.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            is SolverOutput.DerivativeOut -> {
                ResultLine(appString(R.string.solver_deriv_symbolic), output.symbolicText)
                if (output.evalAtX != null && output.evaluatedValue != null) {
                    ResultLine(
                        appString(R.string.solver_deriv_at_x, formatNumber(output.evalAtX)),
                        formatNumber(output.evaluatedValue),
                    )
                }
                SymbolicActionRow(
                    resultExpr = output.symbolicText,
                    label = "d/dx($expression)",
                    onSave = onSaveToHistory,
                    onPlot = onPlotExpression,
                )
            }

            is SolverOutput.IntegralOut -> {
                ResultLine(
                    appString(
                        R.string.solver_integral_definite,
                        formatNumber(output.boundA),
                        formatNumber(output.boundB),
                    ),
                    formatNumber(output.definiteValue),
                )
                ResultLine(
                    appString(R.string.solver_integral_symbolic),
                    output.antiderivativeText?.let { "$it + C" }
                        ?: appString(R.string.solver_integral_numeric_only),
                )
                if (output.antiderivativeText != null) {
                    SymbolicActionRow(
                        resultExpr = output.antiderivativeText,
                        label = "∫($expression) dx",
                        onSave = onSaveToHistory,
                        onPlot = onPlotExpression,
                    )
                }
            }

            is SolverOutput.OdeOut -> {
                ResultLine(
                    appString(R.string.solver_ode_result, formatNumber(output.targetX)),
                    formatNumber(output.finalY),
                )
                Text(
                    text = output.points.joinToString("  •  ") {
                        "(${formatNumber(it.x)}, ${formatNumber(it.y)})"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            is SolverOutput.TaylorOut -> {
                ResultLine(appString(R.string.solver_series_poly), output.polynomialText)
                if (output.evalX != null && output.approxValue != null) {
                    ResultLine(
                        appString(R.string.solver_series_approx, formatNumber(output.evalX)),
                        formatNumber(output.approxValue),
                    )
                }
                SymbolicActionRow(
                    resultExpr = output.polynomialText,
                    label = "Taylor($expression)",
                    onSave = onSaveToHistory,
                    onPlot = onPlotExpression,
                )
            }

            is SolverOutput.SumOut -> {
                ResultLine(appString(R.string.solver_sum_result), formatNumber(output.sumValue))
            }

            is SolverOutput.RootsLimitsOut -> {
                ResultLine(
                    appString(
                        R.string.solver_roots_found,
                        formatNumber(output.minX),
                        formatNumber(output.maxX),
                    ),
                    if (output.roots.isEmpty()) {
                        appString(R.string.solver_no_roots)
                    } else {
                        output.roots.joinToString(", ") { formatNumber(it) }
                    },
                )
                ResultLine(
                    appString(R.string.solver_limit_result, formatNumber(output.approachA)),
                    if (output.estimatedLimit.isFinite()) {
                        "${formatNumber(output.estimatedLimit)}  (${
                            appString(
                                R.string.solver_limit_sides,
                                formatNumber(output.leftLimit),
                                formatNumber(output.rightLimit),
                            )
                        })"
                    } else {
                        appString(R.string.solver_limit_dne)
                    },
                )
            }
        }
    }
}

@Composable
private fun ResultLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun SymbolicActionRow(
    resultExpr: String,
    label: String,
    onSave: (expr: String, result: String, isSymbolic: Boolean) -> Unit,
    onPlot: (String) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp),
    ) {
        OutlinedButton(
            onClick = { onPlot(resultExpr) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ShowChart,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(appString(R.string.solver_plot_graph), fontSize = 12.sp)
        }
        OutlinedButton(
            onClick = { onSave(resultExpr, label, true) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.BookmarkAdd,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(appString(R.string.solver_save_to_history), fontSize = 12.sp)
        }
    }
}
