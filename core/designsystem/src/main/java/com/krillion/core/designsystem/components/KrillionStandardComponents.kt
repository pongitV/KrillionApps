package com.krillion.core.designsystem.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString

// Tokens visuais padronizados para espaçamentos e raios de borda na suíte Krillion
object KrillionTokens {
    val ScreenPadding = 16.dp
    val ItemSpacing = 8.dp
    val CardRadius = 14.dp
    val ControlRadius = 10.dp
    val BadgeRadius = 6.dp
    val ListPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    val ListPaddingWithFab = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp)
    val ListPaddingWithDualFab = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 156.dp)
}

// Card de permissão vertical seguro para telas estreitas com botão em largura total
@Composable
fun KrillionPermissionCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = KrillionTokens.ScreenPadding, vertical = 6.dp),
        shape = RoundedCornerShape(KrillionTokens.CardRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = onRequestPermission,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = buttonLabel)
            }
        }
    }
}

// Selo compacto padronizado para metadados e estados em listas
@Composable
fun KrillionBadge(
    text: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(KrillionTokens.BadgeRadius),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlighted) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

// Controle numérico compacto sem slider para ajustes discretos de precisão
@Composable
fun KrillionValueStepper(
    label: String,
    valueText: String,
    isHighlighted: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(KrillionTokens.ControlRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isHighlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Surface(
                    onClick = onDecrement,
                    shape = RoundedCornerShape(KrillionTokens.BadgeRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("-", fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isHighlighted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .clickable(onClick = onReset)
                        .padding(horizontal = 5.dp),
                )
                Surface(
                    onClick = onIncrement,
                    shape = RoundedCornerShape(KrillionTokens.BadgeRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Linha de alternância acessível com nó único no TalkBack (`Role.Switch`) e alvo mínimo de 48dp.
 */
@Composable
fun KrillionToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}

/**
 * Barra unificada de entrada de texto com botão integrado na ponta direita.
 * Exibe ícone animado (Check por padrão) quando habilitado ou X quando vazio/inativo.
 */
@Composable
fun KrillionActionInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    actionContentDescription: String,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = value.isNotBlank(),
    activeIcon: ImageVector = Icons.Rounded.Check,
    inactiveIcon: ImageVector = Icons.Rounded.Close,
    imeAction: ImeAction = ImeAction.Done,
) {
    val actionBg by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = tween(200),
        label = "action_input_bg",
    )
    val actionFg by animateColorAsState(
        targetValue = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "action_input_fg",
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 52.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(
                    onDone = { if (enabled) onSubmit() },
                    onSearch = { if (enabled) onSubmit() },
                ),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(56.dp)
                    .background(actionBg)
                    .clickable(enabled = enabled) { onSubmit() },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = enabled,
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.65f, animationSpec = tween(180))) togetherWith
                            (fadeOut(tween(140)) + scaleOut(targetScale = 0.65f, animationSpec = tween(140)))
                    },
                    label = "action_input_icon",
                ) { ready ->
                    Icon(
                        imageVector = if (ready) activeIcon else inactiveIcon,
                        contentDescription = actionContentDescription,
                        tint = actionFg,
                    )
                }
            }
        }
    }
}

/**
 * Campo numérico direto para que o usuário digite valores exatos em vez de depender de presets fixos.
 */
@Composable
fun KrillionDirectNumberInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suffix: String = "",
    allowDecimal: Boolean = false,
    onApply: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = if (allowDecimal) {
                raw.filter { it.isDigit() || it == '.' || it == ',' || it == '-' }
            } else {
                raw.filter { it.isDigit() || it == '-' }
            }
            onValueChange(filtered)
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        suffix = if (suffix.isNotEmpty()) { { Text(suffix) } } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = if (onApply != null) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(
            onDone = { onApply?.invoke() },
        ),
        modifier = modifier,
    )
}

/**
 * Opção de ordenação exibida no diálogo universal de grade e ordenação.
 */
data class KrillionSortOption(
    val id: String,
    val label: String,
)

/**
 * Estado atual da configuração de visualização (lista ou grade com colunas customizáveis + ordenação).
 */
data class KrillionGridSortConfig(
    val isGrid: Boolean,
    val columns: Int,
    val sortFieldId: String,
    val sortAscending: Boolean,
)

/**
 * Diálogo padrão de grade e ordenação acessível pelo ícone padronizado à esquerda das Configurações.
 */
@Composable
fun KrillionGridSortDialog(
    config: KrillionGridSortConfig,
    sortOptions: List<KrillionSortOption>,
    minColumns: Int = 1,
    maxColumns: Int = 6,
    onApply: (KrillionGridSortConfig) -> Unit,
    onDismiss: () -> Unit,
) {
    var isGrid by remember(config) { mutableStateOf(config.isGrid) }
    var columnsText by remember(config) { mutableStateOf(config.columns.coerceIn(minColumns, maxColumns).toString()) }
    var selectedSortId by remember(config) { mutableStateOf(config.sortFieldId) }
    var sortAsc by remember(config) { mutableStateOf(config.sortAscending) }

    val parsedColumns = (columnsText.toIntOrNull() ?: config.columns).coerceIn(minColumns, maxColumns)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = appString(R.string.krillion_grid_sort_title),
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = appString(R.string.krillion_view_layout_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val listSelected = !isGrid
                    OutlinedButton(
                        onClick = { isGrid = false },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (listSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ViewList,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = " ${appString(R.string.krillion_view_list)}",
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = { isGrid = true },
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isGrid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GridView,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = " ${appString(R.string.krillion_view_grid)}",
                            maxLines = 1,
                        )
                    }
                }

                if (isGrid) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KrillionDirectNumberInput(
                            value = columnsText,
                            onValueChange = { columnsText = it.filter(Char::isDigit).take(1) },
                            label = appString(R.string.krillion_grid_columns_label),
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = {
                                val next = (parsedColumns - 1).coerceIn(minColumns, maxColumns)
                                columnsText = next.toString()
                            },
                            shape = RoundedCornerShape(KrillionTokens.ControlRadius),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("-", fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            onClick = {
                                val next = (parsedColumns + 1).coerceIn(minColumns, maxColumns)
                                columnsText = next.toString()
                            },
                            shape = RoundedCornerShape(KrillionTokens.ControlRadius),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("+", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (sortOptions.isNotEmpty()) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = appString(R.string.krillion_sort_by_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        TextButton(onClick = { sortAsc = !sortAsc }) {
                            Icon(
                                imageVector = if (sortAsc) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = " " + appString(
                                    if (sortAsc) R.string.krillion_sort_asc else R.string.krillion_sort_desc,
                                ),
                            )
                        }
                    }
                    Column {
                        sortOptions.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSortId = option.id }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selectedSortId == option.id,
                                    onClick = null,
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onApply(
                        KrillionGridSortConfig(
                            isGrid = isGrid,
                            columns = parsedColumns,
                            sortFieldId = selectedSortId,
                            sortAscending = sortAsc,
                        ),
                    )
                    onDismiss()
                },
            ) {
                Text(appString(R.string.krillion_btn_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(R.string.krillion_btn_cancel))
            }
        },
    )
}
