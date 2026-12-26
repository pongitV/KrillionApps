package com.krillion.launcher.ui

import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.SizeF
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionHoldToConfirmButton
import com.krillion.core.designsystem.components.krillionScrollVelocityTilt
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionAppIcon
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionToggleRow
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.launcher.data.InstalledLauncherAppsLoader
import com.krillion.launcher.data.KrillionNotificationBadgeService
import com.krillion.launcher.data.LauncherRepository
import com.krillion.launcher.model.DrawerSortMode
import com.krillion.launcher.model.GestureAction
import com.krillion.launcher.model.HomeItemKind
import com.krillion.launcher.model.HomeLayoutMode
import com.krillion.launcher.model.IconShapeMode
import com.krillion.launcher.model.LauncherAppItem
import com.krillion.launcher.model.LauncherCategoryEngine
import com.krillion.launcher.model.LauncherDatabase
import com.krillion.launcher.model.LauncherFolder
import com.krillion.launcher.model.LauncherHomePlacement
import com.krillion.launcher.ui.LauncherColorPickerRow
import com.krillion.launcher.ui.NiagaraAlphabetScroller
import com.krillion.launcher.ui.resolveAutoContentColor
import com.krillion.launcher.ui.resolveHexColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import com.krillion.launcher.*
@Composable
internal fun PlacementEditDialog(
    placement: LauncherHomePlacement,
    defaultSnapToGrid: Boolean,
    defaultIconSizeDp: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onToggleFreePosition: (Boolean) -> Unit,
    onSetZLayer: (Int) -> Unit,
    onSetCustomIconSize: (Int?) -> Unit,
    onResize: (Float, Float) -> Unit,
    onResetDefaultSize: () -> Unit,
    onStartOnScreenResize: (() -> Unit)?,
    onConfigureWidget: (() -> Unit)?,
    onMovePage: (Int) -> Unit,
    onRemove: () -> Unit,
    onOpenAppInfo: (() -> Unit)?,
) {
    val isFree = placement.freePosition ?: !defaultSnapToGrid
    var zText by remember(placement.id, placement.zLayer) { mutableStateOf(placement.zLayer.toString()) }
    var widthPct by remember(placement.id, placement.widthFraction) {
        mutableStateOf((placement.widthFraction * 100).roundToInt().toString())
    }
    var heightPct by remember(placement.id, placement.heightFraction) {
        mutableStateOf((placement.heightFraction * 100).roundToInt().toString())
    }
    val effectiveIconDp = (placement.customIconSizeDp ?: defaultIconSizeDp).coerceIn(24, 128)
    var iconDpText by remember(placement.id, placement.customIconSizeDp, defaultIconSizeDp) {
        mutableStateOf(effectiveIconDp.toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.edit_item_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Posicionamento: Seguir grade ou Livre
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = appString(R.string.label_position_mode),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (!isFree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (!isFree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onToggleFreePosition(false) },
                        ) {
                            Text(
                                text = appString(R.string.mode_follow_grid),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (!isFree) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isFree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isFree) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onToggleFreePosition(true) },
                        ) {
                            Text(
                                text = appString(R.string.mode_free_place),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFree) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    }
                }

                // Nível de altura (Z)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = appString(R.string.label_z_layer),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appString(R.string.hint_z_layer),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (placement.zLayer != 0) {
                            IconButton(
                                onClick = { onSetZLayer(0) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = "Reset Z",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(
                            onClick = { onSetZLayer(placement.zLayer - 1) },
                            enabled = placement.zLayer > -20,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(Icons.Outlined.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        KrillionDirectNumberInput(
                            value = zText,
                            onValueChange = { raw ->
                                val filtered = raw.filterIndexed { idx, ch -> ch.isDigit() || (ch == '-' && idx == 0) }.take(3)
                                zText = filtered
                                filtered.toIntOrNull()?.let { onSetZLayer(it) }
                            },
                            label = "Z (-20..20)",
                            suffix = "",
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { onSetZLayer(placement.zLayer + 1) },
                            enabled = placement.zLayer < 20,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Tamanho preciso + botão Tamanho padrão
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = appString(R.string.label_precise_size),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onResetDefaultSize,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(appString(R.string.btn_default_size), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (placement.kind == HomeItemKind.WIDGET) {
                        val curW = (placement.widthFraction * 100).roundToInt().coerceIn(14, 100)
                        val curH = (placement.heightFraction * 100).roundToInt().coerceIn(8, 95)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val nw = (curW - 1).coerceIn(14, 100)
                                    onResize(nw / 100f, curH / 100f)
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp),
                            ) { Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(16.dp)) }
                            KrillionDirectNumberInput(
                                value = widthPct,
                                onValueChange = { raw ->
                                    widthPct = raw.filter(Char::isDigit).take(3)
                                    val w = (widthPct.toIntOrNull() ?: curW).coerceIn(14, 100) / 100f
                                    val h = curH / 100f
                                    onResize(w, h)
                                },
                                label = appString(R.string.label_width_pct),
                                suffix = "%",
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = {
                                    val nw = (curW + 1).coerceIn(14, 100)
                                    onResize(nw / 100f, curH / 100f)
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp),
                            ) { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val nh = (curH - 1).coerceIn(8, 95)
                                    onResize(curW / 100f, nh / 100f)
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp),
                            ) { Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(16.dp)) }
                            KrillionDirectNumberInput(
                                value = heightPct,
                                onValueChange = { raw ->
                                    heightPct = raw.filter(Char::isDigit).take(2)
                                    val w = curW / 100f
                                    val h = (heightPct.toIntOrNull() ?: curH).coerceIn(8, 95) / 100f
                                    onResize(w, h)
                                },
                                label = appString(R.string.label_height_pct),
                                suffix = "%",
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = {
                                    val nh = (curH + 1).coerceIn(8, 95)
                                    onResize(curW / 100f, nh / 100f)
                                },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp),
                            ) { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) }
                        }
                    } else {
                        Text(
                            text = if (placement.customIconSizeDp == null) {
                                appString(R.string.label_size_default_tag, defaultIconSizeDp)
                            } else {
                                "$effectiveIconDp dp"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedButton(
                                onClick = { onSetCustomIconSize((effectiveIconDp - 2).coerceIn(24, 128)) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp),
                            ) { Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(16.dp)) }
                            KrillionDirectNumberInput(
                                value = iconDpText,
                                onValueChange = { raw ->
                                    iconDpText = raw.filter(Char::isDigit).take(3)
                                    iconDpText.toIntOrNull()?.let { onSetCustomIconSize(it) }
                                },
                                label = appString(R.string.label_icon_size),
                                suffix = "dp",
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { onSetCustomIconSize((effectiveIconDp + 2).coerceIn(24, 128)) },
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.size(38.dp),
                            ) { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) }
                        }
                        Slider(
                            value = effectiveIconDp.toFloat(),
                            onValueChange = { onSetCustomIconSize(it.roundToInt()) },
                            valueRange = 24f..128f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                if (onConfigureWidget != null) {
                    Button(onClick = onConfigureWidget, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.btn_configure_widget))
                    }
                }
                if (onStartOnScreenResize != null) {
                    OutlinedButton(onClick = onStartOnScreenResize, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.AspectRatio, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(appString(R.string.btn_resize_widget))
                    }
                }
                if (pageCount > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onMovePage(placement.page - 1) },
                            enabled = placement.page > 0,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("<- Page ${placement.page}")
                        }
                        OutlinedButton(
                            onClick = { onMovePage(placement.page + 1) },
                            enabled = placement.page < pageCount - 1,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Page ${placement.page + 2} ->")
                        }
                    }
                }
                if (onOpenAppInfo != null) {
                    OutlinedButton(onClick = onOpenAppInfo, modifier = Modifier.fillMaxWidth()) {
                        Text(appString(R.string.action_app_info))
                    }
                }
                OutlinedButton(onClick = onRemove, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(appString(if (placement.kind == HomeItemKind.WIDGET) R.string.btn_remove_widget else R.string.action_unpin_home))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
internal fun DockEditorDialog(
    database: LauncherDatabase,
    apps: List<LauncherAppItem>,
    repository: LauncherRepository,
    iconShape: Shape,
    onDismiss: () -> Unit,
) {
    val appMap = remember(apps) { apps.associateBy { it.packageName } }
    var dockSlotsText by remember(database.dockSlots) { mutableStateOf(database.dockSlots.toString()) }
    var dockRowsText by remember(database.dockRows) { mutableStateOf(database.dockRows.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.btn_customize_dock)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionToggleRow(appString(R.string.toggle_show_dock), database.showDock, repository::setShowDock)
                KrillionToggleRow(appString(R.string.toggle_dock_bg), database.showDockBackground, repository::setShowDockBackground)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KrillionDirectNumberInput(
                        value = dockSlotsText,
                        onValueChange = { raw ->
                            dockSlotsText = raw.filter(Char::isDigit).take(1)
                            dockSlotsText.toIntOrNull()?.let { repository.setDockSlots(it) }
                        },
                        label = appString(R.string.label_dock_slots),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockRowsText,
                        onValueChange = { raw ->
                            dockRowsText = raw.filter(Char::isDigit).take(1)
                            dockRowsText.toIntOrNull()?.let { repository.setDockRows(it) }
                        },
                        label = appString(R.string.label_dock_rows),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                }
                LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items = database.dockPackages, key = { it }) { pkg ->
                        val label = database.customLabels[pkg] ?: appMap[pkg]?.label ?: pkg
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            KrillionAppIcon(packageName = pkg, contentDescription = label, modifier = Modifier.size(32.dp).clip(iconShape))
                            Spacer(Modifier.width(8.dp))
                            Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { repository.reorderDockPackage(pkg, -1) }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { repository.reorderDockPackage(pkg, 1) }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, modifier = Modifier.size(16.dp))
                            }
                            IconButton(onClick = { repository.toggleDockPackage(pkg) }) {
                                Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
internal fun AppActionsDialog(
    app: LauncherAppItem,
    database: LauncherDatabase,
    repository: LauncherRepository,
    onDismiss: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    var customLabel by remember(app.packageName) { mutableStateOf(database.customLabels[app.packageName].orEmpty()) }
    var newFolderName by remember { mutableStateOf("") }
    val inHome = app.packageName in database.homePackages
    val inDock = app.packageName in database.dockPackages
    val currentCat = LauncherCategoryEngine.classifyApp(app, database.categoryOverrides)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(database.customLabels[app.packageName] ?: app.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KrillionActionInputBar(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    placeholder = appString(R.string.field_custom_label),
                    actionContentDescription = appString(DesignR.string.krillion_btn_save),
                    onSubmit = { repository.setCustomLabel(app.packageName, customLabel) },
                )
                KrillionDropdownSelector(
                    items = database.categories,
                    selectedItem = database.categories.firstOrNull { it.id == currentCat } ?: database.categories.first(),
                    itemLabel = { it.label },
                    onSelect = { cat -> repository.setCategoryOverride(app.packageName, cat.id) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { repository.toggleHomePackage(app.packageName); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text(appString(if (inHome) R.string.action_unpin_home else R.string.action_pin_home), maxLines = 1)
                    }
                    OutlinedButton(onClick = { repository.toggleDockPackage(app.packageName); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text(appString(if (inDock) R.string.action_unpin_dock else R.string.action_pin_dock), maxLines = 1)
                    }
                }
                KrillionActionInputBar(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    placeholder = appString(R.string.field_folder_name),
                    actionContentDescription = appString(R.string.section_folders),
                    onSubmit = {
                        repository.addFolder(newFolderName, app.packageName)
                        newFolderName = ""
                        onDismiss()
                    },
                )
                database.folders.take(3).forEach { folder ->
                    TextButton(onClick = { repository.addPackageToFolder(folder.id, app.packageName); onDismiss() }) {
                        Text(appString(R.string.action_add_to_folder, folder.name))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { repository.toggleHidden(app.packageName); onDismiss() }) {
                        Text(appString(R.string.action_hide_app))
                    }
                    TextButton(onClick = onAppInfo) { Text(appString(R.string.action_app_info)) }
                    if (!app.isSystem) {
                        TextButton(onClick = onUninstall) { Text(appString(R.string.action_uninstall)) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(appString(DesignR.string.krillion_btn_close)) }
        },
    )
}

@Composable
internal fun LauncherSettingsContent(
    appState: KrillionAppState,
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    repository: LauncherRepository,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenDockEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ap = database.appearance
    var colsText by remember(database.gridColumns) { mutableStateOf(database.gridColumns.toString()) }
    var homeColsText by remember(database.homeGridColumns) { mutableStateOf(database.homeGridColumns.toString()) }
    var homeRowsText by remember(database.homeGridRows) { mutableStateOf(database.homeGridRows.toString()) }
    var iconPadText by remember(ap.iconPaddingDp) { mutableStateOf(ap.iconPaddingDp.toString()) }
    var homeIconText by remember(ap.homeIconSizeDp) { mutableStateOf(ap.homeIconSizeDp.toString()) }
    var homeLabelText by remember(ap.homeLabelSizeSp) { mutableStateOf(ap.homeLabelSizeSp.toString()) }
    var drawerIconText by remember(ap.drawerIconSizeDp) { mutableStateOf(ap.drawerIconSizeDp.toString()) }
    var drawerLabelText by remember(ap.drawerLabelSizeSp) { mutableStateOf(ap.drawerLabelSizeSp.toString()) }
    var drawerOpacityText by remember(ap.drawerBgOpacityPct) { mutableStateOf(ap.drawerBgOpacityPct.toString()) }
    var dockIconText by remember(ap.dockIconSizeDp) { mutableStateOf(ap.dockIconSizeDp.toString()) }
    var dockRadiusText by remember(ap.dockCornerRadiusDp) { mutableStateOf(ap.dockCornerRadiusDp.toString()) }
    var dockOpacityText by remember(ap.dockBgOpacityPct) { mutableStateOf(ap.dockBgOpacityPct.toString()) }
    var folderOpacityText by remember(ap.folderBgOpacityPct) { mutableStateOf(ap.folderBgOpacityPct.toString()) }
    var dockSlotsText by remember(database.dockSlots) { mutableStateOf(database.dockSlots.toString()) }
    var dockRowsText by remember(database.dockRows) { mutableStateOf(database.dockRows.toString()) }
    var pageCountText by remember(database.pageCount) { mutableStateOf(database.pageCount.toString()) }

    val previewAccent = resolveHexColor(ap.accentColorHex, MaterialTheme.colorScheme.primary)
    val previewHomeLabel = resolveHexColor(ap.homeLabelColorHex, Color.White)
    val previewDrawerBg = resolveHexColor(ap.drawerBgColorHex, MaterialTheme.colorScheme.background)
    val previewDrawerLabel = resolveHexColor(ap.drawerLabelColorHex, resolveAutoContentColor(previewDrawerBg))
    val previewDockBg = resolveHexColor(ap.dockBgColorHex, MaterialTheme.colorScheme.surfaceContainer)
    val previewFolderBg = resolveHexColor(ap.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
    val previewFolderLabel = resolveHexColor(ap.folderLabelColorHex, Color.White)
    val previewAlphabet = resolveHexColor(ap.alphabetColorHex, previewAccent)
    val previewIndicator = resolveHexColor(ap.pageIndicatorColorHex, Color.White)

    KrillionSettingsScreen(
        themePreferences = appState.themePreferences,
        versionName = BuildConfig.VERSION_NAME,
        privacySummary = appString(R.string.pref_privacy_sub),
        onDynamicColorChange = appState.onDynamicColorChange,
        onLanguageChange = appState.onLanguageChange,
        defaultAppConfig = KrillionDefaultAppConfig(
            title = appString(R.string.btn_set_default_launcher),
            subtitle = appString(R.string.prompt_default_launcher),
            roleName = RoleManager.ROLE_HOME,
            fallbackSettingsAction = Settings.ACTION_HOME_SETTINGS,
        ),
        showBatteryOptimizationOption = true,
        modifier = modifier,
        extraSections = {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val badgesEnabled = remember { KrillionNotificationBadgeService.isAccessEnabled(ctx) }
            Surface(
                onClick = { KrillionNotificationBadgeService.openAccessSettings(ctx) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = appString(R.string.pref_notif_badges_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = appString(
                            if (badgesEnabled) R.string.pref_notif_badges_enabled_sub else R.string.pref_notif_badges_disabled_sub,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Look & Feel (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_look_feel))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionDropdownSelector(
                    items = IconShapeMode.entries,
                    selectedItem = database.iconShape,
                    itemLabel = { shape ->
                        when (shape) {
                            IconShapeMode.CIRCLE -> appString(R.string.shape_circle)
                            IconShapeMode.SQUIRCLE -> appString(R.string.shape_squircle)
                            IconShapeMode.ROUNDED_SQUARE -> appString(R.string.shape_rounded)
                            IconShapeMode.TEARDROP -> appString(R.string.shape_teardrop)
                        }
                    },
                    onSelect = repository::setIconShape,
                    modifier = Modifier.fillMaxWidth(),
                )
                KrillionDirectNumberInput(
                    value = iconPadText,
                    onValueChange = { raw ->
                        iconPadText = raw.filter(Char::isDigit).take(2)
                        iconPadText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(iconPaddingDp = v) } }
                    },
                    label = appString(R.string.label_icon_padding),
                    suffix = "dp",
                    modifier = Modifier.fillMaxWidth(),
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_accent_color),
                    hexValue = ap.accentColorHex,
                    previewColor = previewAccent,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(accentColorHex = hex) } },
                )
                KrillionHoldToConfirmButton(
                    label = appString(R.string.btn_reset_appearance),
                    onConfirmed = repository::resetAppearance,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Home Screen (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_home_layout))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionDropdownSelector(
                    items = HomeLayoutMode.entries,
                    selectedItem = database.homeLayout,
                    itemLabel = { mode ->
                        when (mode) {
                            HomeLayoutMode.FREEFORM_MILLIMETRIC -> appString(R.string.layout_freeform)
                            HomeLayoutMode.GRID -> appString(R.string.layout_grid)
                            HomeLayoutMode.SMART_ERGONOMIC -> appString(R.string.layout_smart)
                            HomeLayoutMode.MINIMAL_LIST -> appString(R.string.layout_minimal)
                        }
                    },
                    onSelect = repository::setHomeLayout,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = homeColsText,
                        onValueChange = { raw ->
                            homeColsText = raw.filter(Char::isDigit).take(2)
                            homeColsText.toIntOrNull()?.let { repository.setHomeGridColumns(it) }
                        },
                        label = appString(R.string.label_home_grid_cols),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = homeRowsText,
                        onValueChange = { raw ->
                            homeRowsText = raw.filter(Char::isDigit).take(2)
                            homeRowsText.toIntOrNull()?.let { repository.setHomeGridRows(it) }
                        },
                        label = appString(R.string.label_home_grid_rows),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = pageCountText,
                        onValueChange = { raw ->
                            pageCountText = raw.filter(Char::isDigit).take(1)
                            pageCountText.toIntOrNull()?.let { repository.setPageCount(it) }
                        },
                        label = appString(R.string.label_page_count),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = homeIconText,
                        onValueChange = { raw ->
                            homeIconText = raw.filter(Char::isDigit).take(2)
                            homeIconText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(homeIconSizeDp = v) } }
                        },
                        label = appString(R.string.label_home_icon_size),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = homeLabelText,
                        onValueChange = { raw ->
                            homeLabelText = raw.filter(Char::isDigit).take(2)
                            homeLabelText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(homeLabelSizeSp = v) } }
                        },
                        label = appString(R.string.label_home_label_size),
                        suffix = "sp",
                        modifier = Modifier.weight(1f),
                    )
                }
                KrillionToggleRow(appString(R.string.toggle_snap_grid), database.snapToGrid, repository::setSnapToGrid)
                KrillionToggleRow(appString(R.string.toggle_home_labels), database.showHomeLabels, repository::setShowHomeLabels)
                KrillionToggleRow(appString(R.string.toggle_lock_desktop), database.lockDesktop, repository::setLockDesktop)
                LauncherColorPickerRow(
                    label = appString(R.string.label_home_label_color),
                    hexValue = ap.homeLabelColorHex,
                    previewColor = previewHomeLabel,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(homeLabelColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_page_indicator_color),
                    hexValue = ap.pageIndicatorColorHex,
                    previewColor = previewIndicator,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(pageIndicatorColorHex = hex) } },
                )
            }

            // App Drawer (Nova Launcher + Niagara)
            KrillionSectionHeader(title = appString(R.string.section_drawer_style))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = colsText,
                        onValueChange = { raw ->
                            colsText = raw.filter(Char::isDigit).take(1)
                            colsText.toIntOrNull()?.let { repository.setGridColumns(it) }
                        },
                        label = appString(R.string.label_grid_columns),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = drawerIconText,
                        onValueChange = { raw ->
                            drawerIconText = raw.filter(Char::isDigit).take(2)
                            drawerIconText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(drawerIconSizeDp = v) } }
                        },
                        label = appString(R.string.label_drawer_icon_size),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = drawerLabelText,
                        onValueChange = { raw ->
                            drawerLabelText = raw.filter(Char::isDigit).take(2)
                            drawerLabelText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(drawerLabelSizeSp = v) } }
                        },
                        label = appString(R.string.label_drawer_label_size),
                        suffix = "sp",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = drawerOpacityText,
                        onValueChange = { raw ->
                            drawerOpacityText = raw.filter(Char::isDigit).take(3)
                            drawerOpacityText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(drawerBgOpacityPct = v) } }
                        },
                        label = appString(R.string.label_drawer_bg_opacity),
                        suffix = "%",
                        modifier = Modifier.weight(1f),
                    )
                }
                KrillionToggleRow(appString(R.string.toggle_drawer_labels), database.showDrawerLabels, repository::setShowDrawerLabels)
                LauncherColorPickerRow(
                    label = appString(R.string.label_drawer_bg_color),
                    hexValue = ap.drawerBgColorHex,
                    previewColor = previewDrawerBg,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(drawerBgColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_drawer_label_color),
                    hexValue = ap.drawerLabelColorHex,
                    previewColor = previewDrawerLabel,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(drawerLabelColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_alphabet_color),
                    hexValue = ap.alphabetColorHex,
                    previewColor = previewAlphabet,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(alphabetColorHex = hex) } },
                )
            }

            // Dock (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_dock_style))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionToggleRow(appString(R.string.toggle_show_dock), database.showDock, repository::setShowDock)
                KrillionToggleRow(appString(R.string.toggle_dock_bg), database.showDockBackground, repository::setShowDockBackground)
                KrillionToggleRow(
                    label = appString(R.string.toggle_dock_labels),
                    checked = ap.showDockLabels,
                    onCheckedChange = { show ->
                        repository.updateAppearance { it.copy(showDockLabels = show) }
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = dockSlotsText,
                        onValueChange = { raw ->
                            dockSlotsText = raw.filter(Char::isDigit).take(1)
                            dockSlotsText.toIntOrNull()?.let { repository.setDockSlots(it) }
                        },
                        label = appString(R.string.label_dock_slots),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockRowsText,
                        onValueChange = { raw ->
                            dockRowsText = raw.filter(Char::isDigit).take(1)
                            dockRowsText.toIntOrNull()?.let { repository.setDockRows(it) }
                        },
                        label = appString(R.string.label_dock_rows),
                        suffix = "",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockIconText,
                        onValueChange = { raw ->
                            dockIconText = raw.filter(Char::isDigit).take(2)
                            dockIconText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(dockIconSizeDp = v) } }
                        },
                        label = appString(R.string.label_dock_icon_size),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KrillionDirectNumberInput(
                        value = dockRadiusText,
                        onValueChange = { raw ->
                            dockRadiusText = raw.filter(Char::isDigit).take(2)
                            dockRadiusText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(dockCornerRadiusDp = v) } }
                        },
                        label = appString(R.string.label_dock_radius),
                        suffix = "dp",
                        modifier = Modifier.weight(1f),
                    )
                    KrillionDirectNumberInput(
                        value = dockOpacityText,
                        onValueChange = { raw ->
                            dockOpacityText = raw.filter(Char::isDigit).take(3)
                            dockOpacityText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(dockBgOpacityPct = v) } }
                        },
                        label = appString(R.string.label_dock_bg_opacity),
                        suffix = "%",
                        modifier = Modifier.weight(1f),
                    )
                }
                LauncherColorPickerRow(
                    label = appString(R.string.label_dock_bg_color),
                    hexValue = ap.dockBgColorHex,
                    previewColor = previewDockBg,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(dockBgColorHex = hex) } },
                )
                OutlinedButton(onClick = onOpenDockEditor, modifier = Modifier.fillMaxWidth()) {
                    Text(appString(R.string.btn_customize_dock))
                }
            }

            // Folders (Nova Launcher)
            KrillionSectionHeader(title = appString(R.string.section_folder_style))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KrillionDirectNumberInput(
                    value = folderOpacityText,
                    onValueChange = { raw ->
                        folderOpacityText = raw.filter(Char::isDigit).take(3)
                        folderOpacityText.toIntOrNull()?.let { v -> repository.updateAppearance { it.copy(folderBgOpacityPct = v) } }
                    },
                    label = appString(R.string.label_folder_bg_opacity),
                    suffix = "%",
                    modifier = Modifier.fillMaxWidth(),
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_folder_bg_color),
                    hexValue = ap.folderBgColorHex,
                    previewColor = previewFolderBg,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(folderBgColorHex = hex) } },
                )
                LauncherColorPickerRow(
                    label = appString(R.string.label_folder_label_color),
                    hexValue = ap.folderLabelColorHex,
                    previewColor = previewFolderLabel,
                    onSelectHex = { hex -> repository.updateAppearance { it.copy(folderLabelColorHex = hex) } },
                )
            }

            KrillionSectionHeader(title = appString(R.string.section_gestures))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GesturePickerRow(appString(R.string.label_swipe_up), database.gestures.swipeUp, repository::setSwipeUp)
                GesturePickerRow(appString(R.string.label_swipe_down), database.gestures.swipeDown, repository::setSwipeDown)
                GesturePickerRow(appString(R.string.label_double_tap), database.gestures.doubleTap, repository::setDoubleTap)
            }
            if (database.hiddenPackages.isNotEmpty()) {
                KrillionSectionHeader(title = appString(R.string.section_hidden_apps, database.hiddenPackages.size))
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    database.hiddenPackages.forEach { pkg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(appMap[pkg]?.label ?: pkg, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { repository.toggleHidden(pkg) }) {
                                Icon(Icons.Outlined.Visibility, contentDescription = appString(R.string.action_unhide_app))
                            }
                        }
                    }
                }
            }
            KrillionBackupSection(
                onExportClick = onExportJson,
                onImportClick = onImportJson,
            )
        },
    )
}

@Composable
internal fun GesturePickerRow(label: String, selected: GestureAction, onSelect: (GestureAction) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        KrillionDropdownSelector(
            items = GestureAction.entries,
            selectedItem = selected,
            itemLabel = { act ->
                when (act) {
                    GestureAction.NONE -> appString(R.string.gesture_none)
                    GestureAction.OPEN_DRAWER -> appString(R.string.gesture_drawer)
                    GestureAction.OPEN_SEARCH -> appString(R.string.gesture_search)
                    GestureAction.OPEN_SETTINGS -> appString(R.string.gesture_settings)
                    GestureAction.EXPAND_NOTIFICATIONS -> appString(R.string.gesture_notifications)
                }
            },
            onSelect = onSelect,
        )
    }
}

