package com.krillion.core.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import kotlinx.coroutines.delay

/**
 * Standardized circular floating search button matching [KrillionExpandableSearchFab].
 */
@Composable
fun KrillionFloatingSearchFab(
    hasActiveQuery: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val onAccent = if (accentColor.luminance() < 0.5f) Color.White else Color.Black
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = accentColor,
        contentColor = onAccent,
        border = if (hasActiveQuery) {
            BorderStroke(1.dp, Color.White.copy(alpha = 0.55f))
        } else {
            null
        },
        shadowElevation = 8.dp,
        modifier = modifier
            .size(56.dp)
            .krillionMagneticPress(maxPullDp = 4.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = appString(R.string.krillion_search_title),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * #8 Search Expand: lupa em squircle obsidiana que se expande suavemente no próprio lugar
 * em uma pílula ativa de pesquisa com foco automático e recolhimento fluido.
 */
@Composable
fun KrillionExpandableSearchFab(
    expanded: Boolean,
    query: String,
    placeholder: String,
    onExpandedChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val reducedMotion = rememberReducedMotion()
    val dockBottomPadding = LocalKrillionDockBottomPadding.current
    val density = LocalDensity.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var imeWasVisible by remember(expanded) { mutableStateOf(false) }

    LaunchedEffect(expanded, imeVisible) {
        if (expanded && imeVisible) {
            imeWasVisible = true
        } else if (expanded && imeWasVisible && !imeVisible) {
            onExpandedChange(false)
        }
    }

    BackHandler(enabled = expanded) {
        keyboardController?.hide()
        onExpandedChange(false)
    }
    val cornerTop by animateDpAsState(
        targetValue = if (expanded) 20.dp else 28.dp,
        animationSpec = tween(200),
        label = "expand_search_corner_top",
    )
    val cornerBottom by animateDpAsState(
        targetValue = if (expanded) 0.dp else 28.dp,
        animationSpec = tween(200),
        label = "expand_search_corner_bottom",
    )
    val hasActive = query.isNotBlank()
    val onAccent = if (accentColor.luminance() < 0.5f) Color.White else Color.Black
    val containerColor = when {
        expanded -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> accentColor
    }
    val contentColor = if (expanded) {
        MaterialTheme.colorScheme.onSurface
    } else {
        onAccent
    }

    Surface(
        shape = RoundedCornerShape(
            topStart = cornerTop,
            topEnd = cornerTop,
            bottomStart = cornerBottom,
            bottomEnd = cornerBottom,
        ),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = if (expanded) 10.dp else 8.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) {
                accentColor.copy(alpha = 0.65f)
            } else if (hasActive) {
                Color.White.copy(alpha = 0.55f)
            } else {
                Color.Transparent
            },
        ),
        modifier = modifier
            .then(
                when {
                    expanded && imeVisible -> Modifier.windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    expanded && dockBottomPadding > 0.dp -> Modifier.padding(bottom = dockBottomPadding)
                    expanded -> Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    dockBottomPadding > 0.dp -> Modifier.padding(bottom = dockBottomPadding)
                    else -> Modifier
                },
            )
            .animateContentSize(
                animationSpec = if (reducedMotion) {
                    snap()
                } else {
                    spring(dampingRatio = 0.82f, stiffness = 460f)
                },
            )
            .then(
                if (expanded) {
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                } else {
                    Modifier
                        .size(56.dp)
                        .krillionMagneticPress(maxPullDp = 4.dp)
                },
            ),
    ) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                }
            },
            label = "expand_search_content",
        ) { isOpen ->
            if (isOpen) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    delay(40)
                    runCatching { focusRequester.requestFocus() }
                    keyboardController?.show()
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = 6.dp)
                            .size(22.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    onExpandedChange(false)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = appString(R.string.krillion_search_clear),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            keyboardController?.hide()
                            onExpandedChange(false)
                        },
                        modifier = Modifier.padding(end = 2.dp),
                    ) {
                        Text(appString(R.string.krillion_search_done))
                    }
                }
            } else {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    IconButton(
                        onClick = { onExpandedChange(true) },
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = appString(R.string.krillion_search_title),
                            tint = onAccent,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Chip compacto exibido apenas quando há uma busca ativa, sem ocupar espaço vertical em repouso.
 */
@Composable
fun KrillionActiveSearchChip(
    query: String,
    onOpenSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (query.isBlank()) return
    val appResources = LocalAppResources.current
    Row(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Start,
    ) {
        InputChip(
            selected = true,
            onClick = onOpenSearch,
            label = {
                Text(
                    text = appResources.getString(R.string.krillion_search_active_fmt, query),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
            },
            trailingIcon = {
                IconButton(onClick = onClear, modifier = Modifier.size(20.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = appString(R.string.krillion_search_clear),
                        modifier = Modifier.size(16.dp),
                    )
                }
            },
        )
    }
}

/**
 * Janela modal de pesquisa com foco automático, botão limpar e ação de busca no teclado.
 */
@Composable
fun KrillionSearchDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.krillion_search_title)) },
        text = {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(placeholder) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = appString(R.string.krillion_search_clear))
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onDismiss() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
            )
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(appString(R.string.krillion_search_done))
            }
        },
        dismissButton = {
            if (query.isNotEmpty()) {
                TextButton(onClick = { onQueryChange("") }) {
                    Text(appString(R.string.krillion_search_clear))
                }
            }
        },
    )
}
