package com.krillion.core.designsystem.components

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LockOpen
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.appString

// Tokens visuais padronizados estilo Bundled Notes para espaçamentos e raios de borda na suíte Krillion
object KrillionTokens {
    val ScreenPadding = 16.dp
    val ItemSpacing = 12.dp
    val CardRadius = 20.dp
    val ControlRadius = 14.dp
    val BadgeRadius = 999.dp
    val ListPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    val ListPaddingWithFab = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp)
    val ListPaddingWithDualFab = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 156.dp)
}

// Card de permissão vertical estilo Bundled com faixa lateral de acento e botão em pílula
@Composable
fun KrillionPermissionCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KrillionBundledCard(
        modifier = modifier.padding(horizontal = KrillionTokens.ScreenPadding, vertical = 6.dp),
        accentStripeColor = MaterialTheme.colorScheme.primary,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KrillionIconBadge(
                    icon = Icons.Outlined.LockOpen,
                    tint = MaterialTheme.colorScheme.primary,
                    size = 40.dp,
                    iconSize = 20.dp,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = buttonLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// Selo em pílula padronizado estilo Bundled com ponto colorido e borda sutil opcionais
@Composable
fun KrillionBadge(
    text: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    showDot: Boolean = false,
    icon: ImageVector? = null,
) {
    val resolvedAccent = accentColor ?: if (highlighted) MaterialTheme.colorScheme.primary else null
    val bgColor = when {
        resolvedAccent != null -> resolvedAccent.copy(alpha = 0.15f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = resolvedAccent ?: MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = resolvedAccent?.copy(alpha = 0.30f) ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(KrillionTokens.BadgeRadius),
        color = bgColor,
        contentColor = fgColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(12.dp),
                )
            } else if (showDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(fgColor, CircleShape),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (resolvedAccent != null) FontWeight.SemiBold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "- $label"
                        },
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
                        .semantics {
                            role = Role.Button
                            contentDescription = "$label: $valueText"
                        }
                        .padding(horizontal = 5.dp),
                )
                Surface(
                    onClick = onIncrement,
                    shape = RoundedCornerShape(KrillionTokens.BadgeRadius),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .semantics {
                            role = Role.Button
                            contentDescription = "+ $label"
                        },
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
        modifier = modifier.settingAnchor(label, subtitle)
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
        KrillionSwitch(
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
                    .padding(horizontal = 14.dp, vertical = contentSpace(14.dp)),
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

/**
 * Pilha pura de histórico de abas visitadas para permitir que o gesto Voltar retorne à última tela acessada.
 */
class KrillionTabBackStack<T>(
    initialTab: T,
    private val maxSize: Int = 24,
) {
    private val history = ArrayDeque<T>()
    private var current: T = initialTab

    val canPop: Boolean
        get() = history.isNotEmpty()

    val size: Int
        get() = history.size

    fun recordTab(next: T) {
        if (next == current) return
        if (history.lastOrNull() != current) {
            history.addLast(current)
            if (history.size > maxSize) {
                history.removeFirst()
            }
        }
        current = next
    }

    fun pop(): T? {
        if (history.isEmpty()) return null
        val previous = history.removeLast()
        current = previous
        return previous
    }
}

/**
 * Intercepta o gesto/botão Voltar do Android para retornar à última aba visitada antes de sair do app.
 */
@Composable
fun <T : Any> KrillionTabBackStackHandler(
    currentTab: T,
    onNavigateToTab: (T) -> Unit,
    enabled: Boolean = true,
) {
    val history = rememberSaveable(
        saver = listSaver<androidx.compose.runtime.snapshots.SnapshotStateList<T>, T>(
            save = { stack -> stack.filter { canBeSaved(it) } },
            restore = { saved -> mutableStateListOf<T>().apply { addAll(saved) } },
        ),
    ) { mutableStateListOf<T>() }
    var lastObserved by remember { mutableStateOf(currentTab) }

    SideEffect {
        if (currentTab != lastObserved) {
            if (history.lastOrNull() != lastObserved) {
                history.add(lastObserved)
                if (history.size > 24) {
                    history.removeAt(0)
                }
            }
            lastObserved = currentTab
        }
    }

    androidx.activity.compose.BackHandler(enabled = enabled && history.isNotEmpty()) {
        val previous = history.removeAt(history.lastIndex)
        lastObserved = previous
        onNavigateToTab(previous)
    }
}

/**
 * Intercepta o gesto/botão Voltar do Android para retornar à aba principal antes de fechar o app.
 */
@Composable
fun KrillionBackToHomeHandler(
    isOnHomeTab: Boolean,
    onReturnHome: () -> Unit,
) {
    androidx.activity.compose.BackHandler(enabled = !isOnHomeTab) {
        onReturnHome()
    }
}

/**
 * Adiciona descrição e estado semântico para Canvas interativos ou indicadores visuais (TalkBack).
 */
fun Modifier.krillionCanvasSemantics(
    description: String,
    state: String? = null,
): Modifier = this.semantics {
    contentDescription = description
    if (!state.isNullOrBlank()) {
        stateDescription = state
    }
}
