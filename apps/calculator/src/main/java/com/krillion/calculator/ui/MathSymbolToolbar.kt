package com.krillion.calculator.ui

import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.KrillionOriginMenu
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.calculator.R
import com.krillion.core.designsystem.locale.appString

private val TRIG_ITEMS = listOf(
    "sin(" to "sin(x)",
    "cos(" to "cos(x)",
    "tan(" to "tan(x)",
    "asin(" to "asin(x)",
    "acos(" to "acos(x)",
    "atan(" to "atan(x)",
)

/**
 * Compact 1-row scientific dropdown strip with zero horizontal scrolling.
 */
@Composable
fun ScientificDropdownBar(
    onInsert: (String) -> Unit,
    includeY: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showTrigMenu by remember { mutableStateOf(false) }
    var showFuncMenu by remember { mutableStateOf(false) }

    val funcItems = buildList {
        add("x" to "x")
        if (includeY) add("y" to "y (ODE)")
        add("√(" to "√(  (sqrt)")
        add("ln(" to "ln(x)")
        add("log(" to "log(x)")
        add("exp(" to "exp(x)")
        add("abs(" to "abs(x)")
        add("π" to "π  (3.14159…)")
        add("e" to "e  (2.71828…)")
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ToolbarSymbolButton(
            label = "(",
            onClick = { onInsert("(") },
            modifier = Modifier.weight(1f),
        )
        ToolbarSymbolButton(
            label = ")",
            onClick = { onInsert(")") },
            modifier = Modifier.weight(1f),
        )
        ToolbarSymbolButton(
            label = "^",
            onClick = { onInsert("^") },
            modifier = Modifier.weight(1f),
        )

        Box(modifier = Modifier.weight(1.25f)) {
            ToolbarSymbolButton(
                label = "Trig ▾",
                onClick = { showTrigMenu = true },
                modifier = Modifier.fillMaxWidth(),
            )
            KrillionOriginMenu(
                expanded = showTrigMenu,
                onDismissRequest = { showTrigMenu = false },
                transformOrigin = TransformOrigin(0.5f, 0f),
            ) {
                TRIG_ITEMS.forEach { (token, display) ->
                    DropdownMenuItem(
                        text = { Text(display) },
                        onClick = {
                            onInsert(token)
                            showTrigMenu = false
                        },
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1.25f)) {
            ToolbarSymbolButton(
                label = "f(x) ▾",
                onClick = { showFuncMenu = true },
                modifier = Modifier.fillMaxWidth(),
            )
            KrillionOriginMenu(
                expanded = showFuncMenu,
                onDismissRequest = { showFuncMenu = false },
                transformOrigin = TransformOrigin(0.5f, 0f),
            ) {
                funcItems.forEach { (token, display) ->
                    DropdownMenuItem(
                        text = { Text(display) },
                        onClick = {
                            onInsert(token)
                            showFuncMenu = false
                        },
                    )
                }
            }
        }
    }
}

enum class CalcButtonKind {
    DIGIT,
    OPERATOR,
    ACTION,
    BACKSPACE,
    EQUALS,
}

data class CalcButtonSpec(
    val label: String,
    val kind: CalcButtonKind = CalcButtonKind.DIGIT,
    val weight: Float = 1f,
    val onClick: () -> Unit,
)

/**
 * Shared 4x5 Material 3 calculator keypad used by both CalculateScreen and SolverScreen.
 */
@Composable
fun CalculatorKeypad(
    buttonHeight: Dp,
    thirdTopLabel: String,
    onThirdTopClick: () -> Unit,
    onClear: () -> Unit,
    onBackspace: () -> Unit,
    onAppend: (String) -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KeypadRow(
            buttonHeight = buttonHeight,
            buttons = listOf(
                CalcButtonSpec("C", CalcButtonKind.ACTION, onClick = onClear),
                CalcButtonSpec("DEL", CalcButtonKind.BACKSPACE, onClick = onBackspace),
                CalcButtonSpec(thirdTopLabel, CalcButtonKind.OPERATOR, onClick = onThirdTopClick),
                CalcButtonSpec("÷", CalcButtonKind.OPERATOR) { onAppend("÷") },
            ),
        )
        KeypadRow(
            buttonHeight = buttonHeight,
            buttons = listOf(
                CalcButtonSpec("7") { onAppend("7") },
                CalcButtonSpec("8") { onAppend("8") },
                CalcButtonSpec("9") { onAppend("9") },
                CalcButtonSpec("×", CalcButtonKind.OPERATOR) { onAppend("×") },
            ),
        )
        KeypadRow(
            buttonHeight = buttonHeight,
            buttons = listOf(
                CalcButtonSpec("4") { onAppend("4") },
                CalcButtonSpec("5") { onAppend("5") },
                CalcButtonSpec("6") { onAppend("6") },
                CalcButtonSpec("−", CalcButtonKind.OPERATOR) { onAppend("-") },
            ),
        )
        KeypadRow(
            buttonHeight = buttonHeight,
            buttons = listOf(
                CalcButtonSpec("1") { onAppend("1") },
                CalcButtonSpec("2") { onAppend("2") },
                CalcButtonSpec("3") { onAppend("3") },
                CalcButtonSpec("+", CalcButtonKind.OPERATOR) { onAppend("+") },
            ),
        )
        KeypadRow(
            buttonHeight = buttonHeight,
            buttons = listOf(
                CalcButtonSpec("0", weight = 2f) { onAppend("0") },
                CalcButtonSpec(".") { onAppend(".") },
                CalcButtonSpec("=", CalcButtonKind.EQUALS, onClick = onEquals),
            ),
        )
    }
}

@Composable
private fun KeypadRow(
    buttonHeight: Dp,
    buttons: List<CalcButtonSpec>,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        buttons.forEach { btn ->
            val containerColor = when (btn.kind) {
                CalcButtonKind.DIGIT -> MaterialTheme.colorScheme.surfaceContainer
                CalcButtonKind.OPERATOR -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                CalcButtonKind.ACTION, CalcButtonKind.BACKSPACE -> MaterialTheme.colorScheme.surfaceContainerHigh
                CalcButtonKind.EQUALS -> MaterialTheme.colorScheme.primary
            }
            val contentColor = when (btn.kind) {
                CalcButtonKind.DIGIT -> MaterialTheme.colorScheme.onSurface
                CalcButtonKind.OPERATOR -> MaterialTheme.colorScheme.primary
                CalcButtonKind.ACTION, CalcButtonKind.BACKSPACE -> MaterialTheme.colorScheme.onSurfaceVariant
                CalcButtonKind.EQUALS -> MaterialTheme.colorScheme.onPrimary
            }
            val border = when (btn.kind) {
                CalcButtonKind.EQUALS -> null
                CalcButtonKind.OPERATOR -> androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                else -> androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            }

            Button(
                onClick = btn.onClick,
                modifier = Modifier
                    .weight(btn.weight)
                    .height(buttonHeight),
                shape = RoundedCornerShape(16.dp),
                border = border,
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                ),
                contentPadding = PaddingValues(0.dp),
            ) {
                if (btn.kind == CalcButtonKind.BACKSPACE) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = appString(R.string.cd_backspace),
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = btn.label,
                        fontSize = if (buttonHeight < 52.dp) 19.sp else 22.sp,
                        fontWeight = if (btn.kind == CalcButtonKind.OPERATOR || btn.kind == CalcButtonKind.EQUALS) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarSymbolButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
