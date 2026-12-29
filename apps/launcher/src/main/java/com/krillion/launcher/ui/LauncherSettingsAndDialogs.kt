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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.krillion.core.common.AppLanguage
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
import com.krillion.launcher.data.LauncherCustomAppIcon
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
    snapWidgetsToCenter: Boolean = true,
    isWidgetFeedPage: Boolean = false,
    onDismiss: () -> Unit,
    onToggleFreePosition: (Boolean) -> Unit,
    onToggleSnapWidgetsToCenter: (Boolean) -> Unit = {},
    onCenterHorizontally: (() -> Unit)? = null,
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
    val headerIcon = when (placement.kind) {
        HomeItemKind.WIDGET -> Icons.Outlined.Widgets
        HomeItemKind.FOLDER -> Icons.Outlined.Folder
        else -> Icons.Outlined.Apps
    }
    val maxHeightPct = if (isWidgetFeedPage) 150 else 95

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                ) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appString(R.string.edit_item_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = appString(R.string.label_page_of_fmt, placement.page + 1, pageCount.coerceAtLeast(1)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Ações rápidas no topo para widgets
                if (onStartOnScreenResize != null || onConfigureWidget != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (onStartOnScreenResize != null) {
                            Button(
                                onClick = onStartOnScreenResize,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.AspectRatio, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = appString(R.string.btn_resize_widget),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (onConfigureWidget != null) {
                            OutlinedButton(
                                onClick = onConfigureWidget,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = appString(R.string.btn_configure_widget),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Cartão 1: Alinhamento e Camada Z
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = appString(R.string.label_section_alignment),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            if (onCenterHorizontally != null) {
                                TextButton(
                                    onClick = onCenterHorizontally,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp),
                                ) {
                                    Icon(Icons.Outlined.FormatAlignCenter, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(appString(R.string.btn_center_widget), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        if (!isWidgetFeedPage) {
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleFreePosition(false) },
                                ) {
                                    Text(
                                        text = appString(R.string.mode_follow_grid),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (!isFree) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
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
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleFreePosition(true) },
                                ) {
                                    Text(
                                        text = appString(R.string.mode_free_place),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isFree) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    )
                                }
                            }
                        }

                        if (placement.kind == HomeItemKind.WIDGET) {
                            KrillionToggleRow(
                                label = appString(R.string.snap_center_label),
                                subtitle = appString(R.string.snap_center_sub),
                                checked = snapWidgetsToCenter,
                                onCheckedChange = onToggleSnapWidgetsToCenter,
                            )
                        }

                        // Nível de camada Z compacto
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = appString(R.string.label_z_layer),
                                    style = MaterialTheme.typography.labelMedium,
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
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset Z", modifier = Modifier.size(16.dp))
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
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(Icons.Outlined.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Cartão 2: Tamanho preciso
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = appString(R.string.label_precise_size),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onResetDefaultSize,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp),
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(appString(R.string.btn_default_size), style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        if (placement.kind == HomeItemKind.WIDGET) {
                            val curW = (placement.widthFraction * 100).roundToInt().coerceIn(14, 100)
                            val curH = (placement.heightFraction * 100).roundToInt().coerceIn(8, maxHeightPct)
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
                                    modifier = Modifier.size(36.dp),
                                ) { Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(16.dp)) }
                                KrillionDirectNumberInput(
                                    value = widthPct,
                                    onValueChange = { raw ->
                                        widthPct = raw.filter(Char::isDigit).take(3)
                                        val w = (widthPct.toIntOrNull() ?: curW).coerceIn(14, 100) / 100f
                                        onResize(w, curH / 100f)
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
                                    modifier = Modifier.size(36.dp),
                                ) { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val nh = (curH - 1).coerceIn(8, maxHeightPct)
                                        onResize(curW / 100f, nh / 100f)
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(36.dp),
                                ) { Icon(Icons.Outlined.Remove, null, modifier = Modifier.size(16.dp)) }
                                KrillionDirectNumberInput(
                                    value = heightPct,
                                    onValueChange = { raw ->
                                        heightPct = raw.filter(Char::isDigit).take(3)
                                        val h = (heightPct.toIntOrNull() ?: curH).coerceIn(8, maxHeightPct) / 100f
                                        onResize(curW / 100f, h)
                                    },
                                    label = appString(R.string.label_height_pct),
                                    suffix = "%",
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(
                                    onClick = {
                                        val nh = (curH + 1).coerceIn(8, maxHeightPct)
                                        onResize(curW / 100f, nh / 100f)
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(36.dp),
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
                                    modifier = Modifier.size(36.dp),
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
                                    modifier = Modifier.size(36.dp),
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
                }

                // Cartão 3: Tela e ações de gerenciamento
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = appString(R.string.label_section_page),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (pageCount > 1) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = { onMovePage(placement.page - 1) },
                                    enabled = placement.page > 0,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = appString(R.string.label_page_of_fmt, placement.page + 1, pageCount),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(
                                    onClick = { onMovePage(placement.page + 1) },
                                    enabled = placement.page < pageCount - 1,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (onOpenAppInfo != null) {
                            OutlinedButton(
                                onClick = onOpenAppInfo,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Outlined.Info, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(appString(R.string.action_app_info))
                            }
                        }
                        OutlinedButton(
                            onClick = onRemove,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(appString(if (placement.kind == HomeItemKind.WIDGET) R.string.btn_remove_widget else R.string.action_unpin_home))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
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
    val hiddenSet = remember(database.hiddenPackages) { database.hiddenPackages.toSet() }
    val maxSlots = (database.dockSlots.coerceAtLeast(1) * database.dockRows.coerceIn(1, 2))
    var dockSlotsText by remember(database.dockSlots) { mutableStateOf(database.dockSlots.toString()) }
    var dockRowsText by remember(database.dockRows) { mutableStateOf(database.dockRows.toString()) }
    var search by remember { mutableStateOf("") }

    val availableApps = remember(apps, hiddenSet, database.customLabels, search) {
        val q = search.trim().lowercase()
        apps
            .filterNot { it.packageName in hiddenSet }
            .filter { app ->
                val label = (database.customLabels[app.packageName] ?: app.label).lowercase()
                q.isEmpty() || label.contains(q) || app.packageName.lowercase().contains(q)
            }
            .sortedBy { (database.customLabels[it.packageName] ?: it.label).lowercase() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.btn_customize_dock)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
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

                Text(
                    text = appString(R.string.dock_pinned_header, database.dockPackages.size, maxSlots),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                database.dockPackages.forEach { pkg ->
                    val label = database.customLabels[pkg] ?: appMap[pkg]?.label ?: pkg
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        KrillionAppIcon(packageName = pkg, contentDescription = label, modifier = Modifier.size(30.dp).clip(iconShape))
                        Spacer(Modifier.width(8.dp))
                        Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { repository.reorderDockPackage(pkg, -1) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_move_left), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { repository.reorderDockPackage(pkg, 1) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = appString(DesignR.string.krillion_cd_move_right), modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { repository.addOrReplaceDockPackage(pkg) }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = appString(DesignR.string.krillion_cd_delete), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Text(
                    text = appString(R.string.dock_pick_header),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    text = appString(R.string.dock_replace_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(appString(R.string.dock_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(
                    modifier = Modifier.height(190.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(items = availableApps, key = { it.packageName }) { app ->
                        val label = database.customLabels[app.packageName] ?: app.label
                        val pinned = app.packageName in database.dockPackages
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { repository.addOrReplaceDockPackage(app.packageName) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                KrillionAppIcon(packageName = app.packageName, contentDescription = label, modifier = Modifier.size(28.dp).clip(iconShape))
                                Spacer(Modifier.width(10.dp))
                                Text(label, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                if (pinned) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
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
    @Suppress("UNUSED_PARAMETER") onOpenDockEditor: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val context = LocalContext.current
    var customLabel by remember(app.packageName) { mutableStateOf(database.customLabels[app.packageName].orEmpty()) }
    var showIconPicker by remember(app.packageName) { mutableStateOf(false) }
    val displayLabel = database.customLabels[app.packageName] ?: app.label
    val currentCat = LauncherCategoryEngine.classifyApp(app, database.categoryOverrides)
    val isHidden = app.packageName in database.hiddenPackages
    val iconShape = remember(database.iconShape) { resolveIconShape(database.iconShape) }
    val shortcuts = remember(app.packageName) {
        InstalledLauncherAppsLoader.loadAppShortcuts(context, app.packageName)
    }

    if (showIconPicker) {
        CustomIconPickerScreen(
            app = app,
            currentLabel = displayLabel,
            currentCustomIconSpec = database.customIcons[app.packageName],
            iconShape = iconShape,
            onSelectIconSpec = { spec ->
                repository.setCustomIcon(app.packageName, spec)
            },
            onDismiss = { showIconPicker = false },
        )
        return
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header with app icon and display label
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LauncherCustomAppIcon(
                        packageName = app.packageName,
                        customIconSpec = database.customIcons[app.packageName],
                        contentDescription = displayLabel,
                        modifier = Modifier.size(48.dp).clip(iconShape),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = appString(DesignR.string.krillion_btn_close),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Quick actions (app shortcuts)
                if (shortcuts.isNotEmpty()) {
                    Text(
                        text = appString(R.string.section_quick_actions),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            shortcuts.forEachIndexed { idx, shortcut ->
                                val scLabel = (shortcut.shortLabel ?: shortcut.longLabel ?: "").toString()
                                if (scLabel.isNotBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                InstalledLauncherAppsLoader.launchShortcut(context, shortcut)
                                                onDismiss()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = scLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (idx < shortcuts.lastIndex) {
                                        androidx.compose.material3.HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Customize section: Custom label + Custom icon (Play Store packs) + Category
                Text(
                    text = appString(R.string.section_customize_app),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                KrillionActionInputBar(
                    value = customLabel,
                    onValueChange = { customLabel = it },
                    placeholder = appString(R.string.field_custom_label),
                    actionContentDescription = appString(DesignR.string.krillion_btn_save),
                    onSubmit = { repository.setCustomLabel(app.packageName, customLabel) },
                )
                OutlinedButton(
                    onClick = { showIconPicker = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(appString(R.string.action_custom_icon))
                }
                if (database.categories.isNotEmpty()) {
                    KrillionDropdownSelector(
                        items = database.categories,
                        selectedItem = database.categories.firstOrNull { it.id == currentCat } ?: database.categories.first(),
                        itemLabel = { it.label },
                        onSelect = { cat -> repository.setCategoryOverride(app.packageName, cat.id) },
                        leadingIcon = Icons.Outlined.Apps,
                        fillWidth = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // Standard actions: Hide/Show, App info, Uninstall
                androidx.compose.material3.HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            repository.toggleHidden(app.packageName)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        ) {
                            Icon(
                                imageVector = if (isHidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = appString(if (isHidden) R.string.action_unhide_app else R.string.action_hide_app),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        onClick = onAppInfo,
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = appString(R.string.action_app_info),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (!app.isSystem) {
                        Surface(
                            onClick = onUninstall,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = appString(R.string.action_uninstall),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LauncherSettingsContent(
    appState: KrillionAppState,
    database: LauncherDatabase,
    appMap: Map<String, LauncherAppItem>,
    isDefaultHome: Boolean,
    onRequestDefaultHome: () -> Unit,
    repository: LauncherRepository,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onOpenDockEditor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var badgesEnabled by remember { mutableStateOf(KrillionNotificationBadgeService.isAccessEnabled(ctx)) }
    DisposableEffect(lifecycleOwner, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                badgesEnabled = KrillionNotificationBadgeService.isAccessEnabled(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var expandedSection by remember { mutableStateOf("look") }
    val ap = database.appearance
    val iconShape = remember(database.iconShape) { resolveIconShape(database.iconShape) }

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
    val previewDrawerColor = previewDrawerBg.copy(alpha = ap.drawerBgOpacityPct.coerceIn(0, 100) / 100f)
    val previewDrawerLabel = resolveHexColor(ap.drawerLabelColorHex, resolveAutoContentColor(previewDrawerBg))
    val previewDockBg = resolveHexColor(ap.dockBgColorHex, MaterialTheme.colorScheme.surfaceContainer)
    val previewDockColor = previewDockBg.copy(alpha = ap.dockBgOpacityPct.coerceIn(0, 100) / 100f)
    val previewFolderBg = resolveHexColor(ap.folderBgColorHex, MaterialTheme.colorScheme.surfaceContainerHigh)
    val previewFolderColor = previewFolderBg.copy(alpha = ap.folderBgOpacityPct.coerceIn(0, 100) / 100f)
    val previewFolderLabel = resolveHexColor(ap.folderLabelColorHex, Color.White)
    val previewAlphabet = resolveHexColor(ap.alphabetColorHex, previewAccent)
    val previewIndicator = resolveHexColor(ap.pageIndicatorColorHex, Color.White)

    Column(modifier = modifier.fillMaxSize()) {
        // Duas abas separadas: Configurações vs Backups & Info
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(
                    0 to appString(R.string.settings_tab_main),
                    1 to appString(R.string.settings_tab_backups_info),
                ).forEach { (idx, label) ->
                    val active = selectedTab == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) previewAccent else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedTab = idx },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) resolveAutoContentColor(previewAccent) else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (selectedTab == 0) {
                // 1. Visual e Estilo
                LauncherSettingsCategoryCard(
                    icon = Icons.Outlined.Palette,
                    title = appString(R.string.section_look_feel),
                    summary = appString(R.string.summary_look_feel),
                    expanded = expandedSection == "look",
                    accentColor = previewAccent,
                    onToggle = { expandedSection = if (expandedSection == "look") "" else "look" },
                    preview = { LookAndFeelPreviewCard(database, iconShape, previewAccent) },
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
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        KrillionToggleRow(
                            label = appString(DesignR.string.krillion_pref_dynamic_color_title),
                            checked = appState.themePreferences.dynamicColor,
                            onCheckedChange = appState.onDynamicColorChange,
                        )
                    }
                    KrillionDropdownSelector(
                        items = AppLanguage.entries,
                        selectedItem = appState.themePreferences.language,
                        itemLabel = { lang -> lang.displayName },
                        onSelect = appState.onLanguageChange,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    KrillionHoldToConfirmButton(
                        label = appString(R.string.btn_reset_appearance),
                        onConfirmed = repository::resetAppearance,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                // 2. Tela Inicial
                LauncherSettingsCategoryCard(
                    icon = Icons.Outlined.Home,
                    title = appString(R.string.section_home_layout),
                    summary = appString(R.string.summary_home_screen, database.homeGridColumns, database.homeGridRows, database.pageCount),
                    expanded = expandedSection == "home",
                    accentColor = previewAccent,
                    onToggle = { expandedSection = if (expandedSection == "home") "" else "home" },
                    preview = { HomeScreenPreviewCard(database, iconShape, previewAccent, previewHomeLabel, previewIndicator) },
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
                    KrillionToggleRow(appString(R.string.toggle_show_dock), database.showDock, repository::setShowDock)
                    KrillionToggleRow(appString(R.string.toggle_snap_grid), database.snapToGrid, repository::setSnapToGrid)
                    KrillionToggleRow(
                        label = appString(R.string.snap_center_label),
                        subtitle = appString(R.string.snap_center_sub),
                        checked = database.snapWidgetsToCenter,
                        onCheckedChange = repository::setSnapWidgetsToCenter,
                    )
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

                // 3. Dock
                LauncherSettingsCategoryCard(
                    icon = Icons.Outlined.ViewAgenda,
                    title = appString(R.string.section_dock_style),
                    summary = appString(R.string.summary_dock, database.dockSlots, database.dockRows),
                    expanded = expandedSection == "dock",
                    accentColor = previewAccent,
                    onToggle = { expandedSection = if (expandedSection == "dock") "" else "dock" },
                    preview = { DockPreviewCard(database, iconShape, previewAccent, previewDockColor, previewDockBg, previewHomeLabel) },
                ) {
                    KrillionToggleRow(appString(R.string.toggle_show_dock), database.showDock, repository::setShowDock)
                    KrillionToggleRow(appString(R.string.toggle_dock_bg), database.showDockBackground, repository::setShowDockBackground)
                    KrillionToggleRow(
                        label = appString(R.string.toggle_dock_labels),
                        checked = ap.showDockLabels,
                        onCheckedChange = { show -> repository.updateAppearance { it.copy(showDockLabels = show) } },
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
                    Button(onClick = onOpenDockEditor, modifier = Modifier.fillMaxWidth()) {
                        Text(appString(R.string.btn_customize_dock))
                    }
                }

                // 4. Gaveta de Apps
                LauncherSettingsCategoryCard(
                    icon = Icons.Outlined.Apps,
                    title = appString(R.string.section_drawer_style),
                    summary = appString(R.string.summary_drawer, database.gridColumns, ap.drawerBgOpacityPct),
                    expanded = expandedSection == "drawer",
                    accentColor = previewAccent,
                    onToggle = { expandedSection = if (expandedSection == "drawer") "" else "drawer" },
                    preview = { DrawerPreviewCard(database, iconShape, previewDrawerColor, previewDrawerLabel, previewAlphabet) },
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

                // 5. Pastas
                LauncherSettingsCategoryCard(
                    icon = Icons.Outlined.Folder,
                    title = appString(R.string.section_folder_style),
                    summary = appString(R.string.summary_folders, ap.folderBgOpacityPct),
                    expanded = expandedSection == "folders",
                    accentColor = previewAccent,
                    onToggle = { expandedSection = if (expandedSection == "folders") "" else "folders" },
                    preview = { FolderPreviewCard(database, iconShape, previewFolderColor, previewFolderLabel) },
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

                // 6. Gestos e Contadores de Notificação
                LauncherSettingsCategoryCard(
                    icon = Icons.Outlined.TouchApp,
                    title = appString(R.string.section_gestures_badges),
                    summary = appString(R.string.summary_gestures_badges),
                    expanded = expandedSection == "gestures",
                    accentColor = previewAccent,
                    onToggle = { expandedSection = if (expandedSection == "gestures") "" else "gestures" },
                    preview = {
                        NotificationBadgePreviewRow(
                            enabled = badgesEnabled,
                            accentColor = previewAccent,
                            onClick = { KrillionNotificationBadgeService.openAccessSettings(ctx) },
                        )
                    },
                ) {
                    GesturePickerRow(appString(R.string.label_swipe_up), database.gestures.swipeUp, repository::setSwipeUp)
                    GesturePickerRow(appString(R.string.label_swipe_down), database.gestures.swipeDown, repository::setSwipeDown)
                    GesturePickerRow(appString(R.string.label_double_tap), database.gestures.doubleTap, repository::setDoubleTap)
                }

                // 7. Pesquisa
                LauncherSettingsCategoryCard(
                    icon = Icons.Outlined.Search,
                    title = appString(R.string.section_search_settings),
                    summary = appString(R.string.summary_search_sources, database.searchConfig.enabledCount, 8),
                    expanded = expandedSection == "search",
                    accentColor = previewAccent,
                    onToggle = { expandedSection = if (expandedSection == "search") "" else "search" },
                    preview = { SearchSourcesPreviewCard(database.searchConfig, previewAccent) },
                ) {
                    val sc = database.searchConfig
                    KrillionToggleRow(
                        label = appString(R.string.search_source_web),
                        checked = sc.searchWeb,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchWeb = enabled) } },
                    )
                    KrillionToggleRow(
                        label = appString(R.string.search_source_apps),
                        checked = sc.searchApps,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchApps = enabled) } },
                    )
                    KrillionToggleRow(
                        label = appString(R.string.search_source_math),
                        checked = sc.searchMath,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchMath = enabled) } },
                    )
                    KrillionToggleRow(
                        label = appString(R.string.search_source_contacts),
                        checked = sc.searchContacts,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchContacts = enabled) } },
                    )
                    KrillionToggleRow(
                        label = appString(R.string.search_source_files),
                        checked = sc.searchFiles,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchFiles = enabled) } },
                    )
                    KrillionToggleRow(
                        label = appString(R.string.search_source_media),
                        checked = sc.searchMedia,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchMedia = enabled) } },
                    )
                    KrillionToggleRow(
                        label = appString(R.string.search_source_calendar),
                        checked = sc.searchCalendar,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchCalendar = enabled) } },
                    )
                    KrillionToggleRow(
                        label = appString(R.string.search_source_settings),
                        checked = sc.searchSettings,
                        onCheckedChange = { enabled -> repository.updateSearchConfig { it.copy(searchSettings = enabled) } },
                    )
                }
            } else {
                // Aba 2: Backups & Info
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Outlined.Backup, null, tint = previewAccent, modifier = Modifier.size(18.dp))
                            Text(appString(R.string.section_backups_layout), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        }
                        KrillionBackupSection(
                            onExportClick = onExportJson,
                            onImportClick = onImportJson,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = appString(R.string.section_hidden_apps, database.hiddenPackages.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (database.hiddenPackages.isEmpty()) {
                            Text(
                                text = appString(R.string.empty_hidden_apps),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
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
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(appString(R.string.section_system_perms), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                imageVector = if (isDefaultHome) Icons.Outlined.CheckCircle else Icons.Outlined.Home,
                                contentDescription = null,
                                tint = if (isDefaultHome) Color(0xFF2ECC71) else previewAccent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(appString(R.string.btn_set_default_launcher), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = appString(if (isDefaultHome) R.string.default_status_active else R.string.prompt_default_launcher),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (!isDefaultHome) {
                                TextButton(onClick = onRequestDefaultHome) {
                                    Text(appString(R.string.btn_set_default_short))
                                }
                            }
                        }
                        NotificationBadgePreviewRow(
                            enabled = badgesEnabled,
                            accentColor = previewAccent,
                            onClick = { KrillionNotificationBadgeService.openAccessSettings(ctx) },
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        val intent = android.content.Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        ctx.startActivity(intent)
                                    }
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(Icons.Outlined.BatteryChargingFull, null, tint = previewAccent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = appString(DesignR.string.krillion_pref_battery_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Text(
                                        text = appString(DesignR.string.krillion_pref_battery_optimized_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.Info, null, tint = previewAccent, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${appString(R.string.app_name)} v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = appString(R.string.pref_privacy_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun LauncherSettingsCategoryCard(
    icon: ImageVector,
    title: String,
    summary: String,
    expanded: Boolean,
    accentColor: Color,
    onToggle: () -> Unit,
    preview: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (expanded) accentColor.copy(alpha = 0.50f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            preview()
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(150)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(180)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    content()
                }
            }
        }
    }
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

