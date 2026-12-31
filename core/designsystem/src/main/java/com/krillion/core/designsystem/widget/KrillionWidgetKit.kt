package com.krillion.core.designsystem.widget

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krillion.core.common.KrillionWidgetConfig
import com.krillion.core.common.KrillionWidgetConfigStore
import com.krillion.core.common.KrillionWidgetMetrics
import com.krillion.core.designsystem.R
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionSwitchRow
import com.krillion.core.designsystem.locale.appString
import kotlin.math.roundToInt

data class KrillionWidgetModeOption(
    val id: String,
    val label: String,
)

data class KrillionWidgetPalette(
    val primaryText: Int,
    val secondaryText: Int,
    val accentText: Int,
    val borderColor: Int,
    val borderAlpha: Int,
    val bgColor: Int,
    val bgAlpha: Int,
)

data class KrillionWidgetPreviewData(
    val headerTitle: String,
    val badgeText: String,
    val heroValue: String = "",
    val heroSubtitle: String = "",
    val rows: List<Pair<String, String>> = emptyList(),
    val actions: List<String> = emptyList(),
    val badgeIconRes: Int? = null,
    val rowIcons: List<Pair<Int, Color?>?> = emptyList(),
    val actionIconRes: List<Int> = emptyList(),
)

/**
 * Shared RemoteViews styling and layout helper for all Krillion editable widgets.
 */
object KrillionWidgetRemoteHelper {
    private val rowContainerIds = intArrayOf(
        R.id.kw_row_0,
        R.id.kw_row_1,
        R.id.kw_row_2,
        R.id.kw_row_3,
        R.id.kw_row_4,
        R.id.kw_row_5,
    )
    private val rowTitleIds = intArrayOf(
        R.id.kw_row_0_title,
        R.id.kw_row_1_title,
        R.id.kw_row_2_title,
        R.id.kw_row_3_title,
        R.id.kw_row_4_title,
        R.id.kw_row_5_title,
    )
    private val rowSubIds = intArrayOf(
        R.id.kw_row_0_sub,
        R.id.kw_row_1_sub,
        R.id.kw_row_2_sub,
        R.id.kw_row_3_sub,
        R.id.kw_row_4_sub,
        R.id.kw_row_5_sub,
    )
    private val rowIconIds = intArrayOf(
        R.id.kw_row_0_icon,
        R.id.kw_row_1_icon,
        R.id.kw_row_2_icon,
        R.id.kw_row_3_icon,
        R.id.kw_row_4_icon,
        R.id.kw_row_5_icon,
    )
    private val metricColIds = intArrayOf(R.id.kw_m0_col, R.id.kw_m1_col, R.id.kw_m2_col)
    private val metricLabelIds = intArrayOf(R.id.kw_m0_label, R.id.kw_m1_label, R.id.kw_m2_label)
    private val metricValIds = intArrayOf(R.id.kw_m0_val, R.id.kw_m1_val, R.id.kw_m2_val)
    private val actionWrapIds = intArrayOf(R.id.kw_act_0_wrap, R.id.kw_act_1_wrap, R.id.kw_act_2_wrap)
    private val actionBtnIds = intArrayOf(R.id.kw_act_0, R.id.kw_act_1, R.id.kw_act_2)
    private val actionIconIds = intArrayOf(R.id.kw_act_0_icon, R.id.kw_act_1_icon, R.id.kw_act_2_icon)

    fun extractWidgetSizeDp(manager: AppWidgetManager, appWidgetId: Int, override: Bundle? = null): Pair<Int, Int> {
        val options = override ?: runCatching { manager.getAppWidgetOptions(appWidgetId) }.getOrNull()
        if (options == null) return 0 to 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val sizes = options.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
            val first = sizes?.firstOrNull()
            if (first != null && first.width > 0f && first.height > 0f) {
                return first.width.toInt() to first.height.toInt()
            }
        }
        val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        return (if (minW > 0) minW else maxW) to (if (minH > 0) minH else maxH)
    }

    fun resolvePalette(config: KrillionWidgetConfig): KrillionWidgetPalette {
        val (br, bg, bb) = KrillionWidgetConfigStore.parseRgb(config.bgColorHex)
        val (ar, ag, ab) = KrillionWidgetConfigStore.parseRgb(config.accentColorHex)
        val isLight = config.bgOpacityPct >= 45 && KrillionWidgetConfigStore.isLightColorHex(config.bgColorHex)
        return KrillionWidgetPalette(
            primaryText = if (isLight) AndroidColor.rgb(17, 24, 39) else AndroidColor.WHITE,
            secondaryText = if (isLight) AndroidColor.rgb(55, 65, 81) else AndroidColor.rgb(203, 213, 225),
            accentText = AndroidColor.rgb(ar, ag, ab),
            borderColor = if (isLight) AndroidColor.BLACK else AndroidColor.WHITE,
            borderAlpha = if (isLight) 36 else 52,
            bgColor = AndroidColor.rgb(br, bg, bb),
            bgAlpha = (config.bgOpacityPct.coerceIn(0, 100) * 255 / 100).coerceIn(0, 255),
        )
    }

    fun applyChrome(
        context: Context,
        views: RemoteViews,
        config: KrillionWidgetConfig,
        metrics: KrillionWidgetMetrics,
        palette: KrillionWidgetPalette,
        pillBackground: Boolean = false,
    ) {
        views.setImageViewResource(
            R.id.kw_bg_solid,
            if (pillBackground) R.drawable.krillion_widget_pill_fill else R.drawable.krillion_widget_solid_fill,
        )
        views.setInt(R.id.kw_bg_solid, "setColorFilter", palette.bgColor)
        views.setInt(R.id.kw_bg_solid, "setImageAlpha", palette.bgAlpha)
        views.setImageViewResource(
            R.id.kw_bg_border,
            if (pillBackground) R.drawable.krillion_widget_pill_border else R.drawable.krillion_widget_border,
        )
        views.setInt(R.id.kw_bg_border, "setColorFilter", palette.borderColor)
        views.setInt(R.id.kw_bg_border, "setImageAlpha", palette.borderAlpha)
        if (!pillBackground) {
            val padPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                metrics.paddingDp.toFloat(),
                context.resources.displayMetrics,
            ).toInt()
            views.setViewPadding(R.id.kw_content, padPx, padPx, padPx, padPx)
        }
    }

    fun launchActivityPendingIntent(
        context: Context,
        targetClass: Class<*>,
        requestCode: Int = 0,
        configureIntent: (Intent.() -> Unit)? = null,
    ): PendingIntent {
        val intent = Intent(context, targetClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            configureIntent?.invoke(this)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun renderListWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
        defaultTitle: String,
        badgeText: String,
        emptyText: String,
        items: List<Pair<String, String>>,
        rootClick: PendingIntent,
        footerLabel: String? = null,
        footerClick: PendingIntent? = null,
        optionsOverride: Bundle? = null,
        rowClicks: List<PendingIntent?> = emptyList(),
        rowIcons: List<Pair<Int, Int?>?> = emptyList(),
    ) {
        val (wDp, hDp) = extractWidgetSizeDp(manager, appWidgetId, optionsOverride)
        val metrics = KrillionWidgetConfigStore.computeWidgetMetrics(wDp, hDp, config.maxItems)
        val palette = resolvePalette(config)
        val views = RemoteViews(context.packageName, R.layout.krillion_widget_list)
        applyChrome(context, views, config, metrics, palette)
        views.setOnClickPendingIntent(R.id.kw_root, rootClick)

        views.setTextViewText(R.id.kw_title, config.titleOverride.ifBlank { defaultTitle })
        views.setTextColor(R.id.kw_title, palette.primaryText)
        views.setTextViewTextSize(R.id.kw_title, TypedValue.COMPLEX_UNIT_SP, metrics.titleSp)
        views.setTextViewText(R.id.kw_badge, badgeText)
        views.setTextColor(R.id.kw_badge, palette.accentText)
        views.setViewVisibility(R.id.kw_badge, if (badgeText.isNotBlank()) View.VISIBLE else View.GONE)

        if (items.isEmpty()) {
            views.setViewVisibility(R.id.kw_empty, View.VISIBLE)
            views.setTextViewText(R.id.kw_empty, emptyText)
            views.setTextColor(R.id.kw_empty, palette.secondaryText)
            views.setViewVisibility(R.id.kw_rows_container, View.GONE)
        } else {
            views.setViewVisibility(R.id.kw_empty, View.GONE)
            views.setViewVisibility(R.id.kw_rows_container, View.VISIBLE)
            rowContainerIds.forEachIndexed { idx, rowId ->
                val pair = if (idx < metrics.visibleRows) items.getOrNull(idx) else null
                if (pair == null) {
                    views.setViewVisibility(rowId, View.GONE)
                } else {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    rowClicks.getOrNull(idx)?.let { clickPi ->
                        views.setOnClickPendingIntent(rowId, clickPi)
                    }
                    val iconSpec = rowIcons.getOrNull(idx)
                    if (iconSpec != null) {
                        views.setViewVisibility(rowIconIds[idx], View.VISIBLE)
                        views.setImageViewResource(rowIconIds[idx], iconSpec.first)
                        views.setInt(rowIconIds[idx], "setColorFilter", iconSpec.second ?: palette.accentText)
                    } else {
                        views.setViewVisibility(rowIconIds[idx], View.GONE)
                    }
                    views.setTextViewText(rowTitleIds[idx], pair.first)
                    views.setTextColor(rowTitleIds[idx], palette.primaryText)
                    views.setTextViewTextSize(rowTitleIds[idx], TypedValue.COMPLEX_UNIT_SP, metrics.itemSp)
                    if (config.showMeta && metrics.showSubtitle && pair.second.isNotBlank()) {
                        views.setViewVisibility(rowSubIds[idx], View.VISIBLE)
                        views.setTextViewText(rowSubIds[idx], pair.second)
                        views.setTextColor(rowSubIds[idx], palette.secondaryText)
                        views.setTextViewTextSize(rowSubIds[idx], TypedValue.COMPLEX_UNIT_SP, metrics.metaSp)
                    } else {
                        views.setViewVisibility(rowSubIds[idx], View.GONE)
                    }
                }
            }
        }

        if (!footerLabel.isNullOrBlank() && footerClick != null && metrics.showActionRow) {
            views.setViewVisibility(R.id.kw_footer_btn, View.VISIBLE)
            views.setTextViewText(R.id.kw_footer_btn, footerLabel)
            views.setTextColor(R.id.kw_footer_btn, palette.accentText)
            views.setOnClickPendingIntent(R.id.kw_footer_btn, footerClick)
        } else {
            views.setViewVisibility(R.id.kw_footer_btn, View.GONE)
        }

        manager.updateAppWidget(appWidgetId, views)
    }

    fun renderMetricWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
        defaultTitle: String,
        badgeText: String,
        heroValue: String,
        heroSubtitle: String,
        metricsTriple: List<Pair<String, String>> = emptyList(),
        actions: List<Pair<String, PendingIntent>> = emptyList(),
        rootClick: PendingIntent,
        optionsOverride: Bundle? = null,
        badgeIconRes: Int? = null,
        actionIcons: List<Pair<Int, PendingIntent>> = emptyList(),
    ) {
        val (wDp, hDp) = extractWidgetSizeDp(manager, appWidgetId, optionsOverride)
        val metrics = KrillionWidgetConfigStore.computeWidgetMetrics(wDp, hDp, config.maxItems)
        val palette = resolvePalette(config)
        val views = RemoteViews(context.packageName, R.layout.krillion_widget_metric)
        applyChrome(context, views, config, metrics, palette)
        views.setOnClickPendingIntent(R.id.kw_root, rootClick)

        views.setTextViewText(R.id.kw_title, config.titleOverride.ifBlank { defaultTitle })
        views.setTextColor(R.id.kw_title, palette.primaryText)
        views.setTextViewTextSize(R.id.kw_title, TypedValue.COMPLEX_UNIT_SP, metrics.titleSp)
        applyBadgeContent(context, views, badgeText, badgeIconRes, palette.accentText)

        views.setTextViewText(R.id.kw_hero_value, heroValue)
        views.setTextColor(R.id.kw_hero_value, palette.accentText)
        views.setTextViewTextSize(
            R.id.kw_hero_value,
            TypedValue.COMPLEX_UNIT_SP,
            if ((wDp in 1..159) || (hDp in 1..95)) 17f else 22f,
        )
        views.setTextViewText(R.id.kw_hero_sub, heroSubtitle)
        views.setTextColor(R.id.kw_hero_sub, palette.secondaryText)
        views.setViewVisibility(R.id.kw_hero_sub, if (config.showMeta && heroSubtitle.isNotBlank()) View.VISIBLE else View.GONE)

        val showMetrics = config.showMeta && metricsTriple.isNotEmpty() && metrics.showSubtitle
        views.setViewVisibility(R.id.kw_metrics_row, if (showMetrics) View.VISIBLE else View.GONE)
        if (showMetrics) {
            metricColIds.forEachIndexed { idx, colId ->
                val pair = metricsTriple.getOrNull(idx)
                if (pair == null) {
                    views.setViewVisibility(colId, View.GONE)
                } else {
                    views.setViewVisibility(colId, View.VISIBLE)
                    views.setTextViewText(metricLabelIds[idx], pair.first)
                    views.setTextColor(metricLabelIds[idx], palette.secondaryText)
                    views.setTextViewText(metricValIds[idx], pair.second)
                    views.setTextColor(metricValIds[idx], palette.primaryText)
                }
            }
        }

        val showActions = (actions.isNotEmpty() || actionIcons.isNotEmpty()) && metrics.showActionRow
        views.setViewVisibility(R.id.kw_actions_row, if (showActions) View.VISIBLE else View.GONE)
        if (showActions) {
            if (actionIcons.isNotEmpty()) {
                actionWrapIds.forEachIndexed { idx, wrapId ->
                    val act = actionIcons.getOrNull(idx)
                    if (act == null) {
                        views.setViewVisibility(wrapId, View.GONE)
                    } else {
                        views.setViewVisibility(wrapId, View.VISIBLE)
                        views.setViewVisibility(actionBtnIds[idx], View.GONE)
                        views.setViewVisibility(actionIconIds[idx], View.VISIBLE)
                        views.setImageViewResource(actionIconIds[idx], act.first)
                        views.setInt(actionIconIds[idx], "setColorFilter", if (idx == 1) palette.accentText else palette.primaryText)
                        views.setOnClickPendingIntent(wrapId, act.second)
                    }
                }
            } else {
                actionWrapIds.forEachIndexed { idx, wrapId ->
                    val act = actions.getOrNull(idx)
                    if (act == null) {
                        views.setViewVisibility(wrapId, View.GONE)
                    } else {
                        views.setViewVisibility(wrapId, View.VISIBLE)
                        views.setViewVisibility(actionIconIds[idx], View.GONE)
                        views.setViewVisibility(actionBtnIds[idx], View.VISIBLE)
                        views.setTextViewText(actionBtnIds[idx], act.first)
                        views.setTextColor(actionBtnIds[idx], if (idx == 1) palette.accentText else palette.primaryText)
                        views.setOnClickPendingIntent(wrapId, act.second)
                    }
                }
            }
        }

        manager.updateAppWidget(appWidgetId, views)
    }

    private fun applyBadgeContent(
        context: Context,
        views: RemoteViews,
        badgeText: String,
        badgeIconRes: Int?,
        tintColor: Int,
    ) {
        val hasText = badgeText.isNotBlank()
        val hasIcon = badgeIconRes != null
        views.setViewVisibility(R.id.kw_badge_wrap, if (hasText || hasIcon) View.VISIBLE else View.GONE)
        if (hasIcon) {
            views.setViewVisibility(R.id.kw_badge_icon, View.VISIBLE)
            views.setImageViewResource(R.id.kw_badge_icon, badgeIconRes)
            views.setInt(R.id.kw_badge_icon, "setColorFilter", tintColor)
            val endPadPx = if (hasText) {
                TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    4f,
                    context.resources.displayMetrics,
                ).toInt()
            } else {
                0
            }
            views.setViewPadding(R.id.kw_badge_icon, 0, 0, endPadPx, 0)
        } else {
            views.setViewVisibility(R.id.kw_badge_icon, View.GONE)
        }
        if (hasText) {
            views.setViewVisibility(R.id.kw_badge, View.VISIBLE)
            views.setTextViewText(R.id.kw_badge, badgeText)
            views.setTextColor(R.id.kw_badge, tintColor)
        } else {
            views.setViewVisibility(R.id.kw_badge, View.GONE)
        }
    }

    fun renderClockWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
        badgeText: String,
        subtitleText: String,
        extraLines: List<String> = emptyList(),
        rootClick: PendingIntent,
        optionsOverride: Bundle? = null,
        badgeIconRes: Int? = null,
    ) {
        val (wDp, hDp) = extractWidgetSizeDp(manager, appWidgetId, optionsOverride)
        val metrics = KrillionWidgetConfigStore.computeWidgetMetrics(wDp, hDp, config.maxItems)
        val palette = resolvePalette(config)
        val views = RemoteViews(context.packageName, R.layout.krillion_widget_clock)
        applyChrome(context, views, config, metrics, palette)
        views.setOnClickPendingIntent(R.id.kw_root, rootClick)

        views.setTextColor(R.id.kw_clock_time, palette.accentText)
        views.setTextColor(R.id.kw_clock_date, palette.primaryText)
        applyBadgeContent(context, views, badgeText, badgeIconRes, palette.primaryText)
        views.setTextViewText(R.id.kw_clock_sub, subtitleText)
        views.setTextColor(R.id.kw_clock_sub, palette.secondaryText)
        views.setViewVisibility(R.id.kw_clock_sub, if (subtitleText.isNotBlank()) View.VISIBLE else View.GONE)

        val extraIds = intArrayOf(R.id.kw_clock_extra_0, R.id.kw_clock_extra_1)
        extraIds.forEachIndexed { idx, viewId ->
            val line = if (config.showMeta && metrics.showSubtitle) extraLines.getOrNull(idx) else null
            if (line.isNullOrBlank()) {
                views.setViewVisibility(viewId, View.GONE)
            } else {
                views.setViewVisibility(viewId, View.VISIBLE)
                views.setTextViewText(viewId, line)
                views.setTextColor(viewId, palette.secondaryText)
            }
        }

        manager.updateAppWidget(appWidgetId, views)
    }

    fun renderSearchWidget(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
        defaultLabel: String,
        rootClick: PendingIntent,
        optionsOverride: Bundle? = null,
    ) {
        val (wDp, hDp) = extractWidgetSizeDp(manager, appWidgetId, optionsOverride)
        val metrics = KrillionWidgetConfigStore.computeWidgetMetrics(wDp, hDp, 1)
        val palette = resolvePalette(config)
        val views = RemoteViews(context.packageName, R.layout.krillion_widget_search)
        applyChrome(context, views, config, metrics, palette, pillBackground = true)
        views.setOnClickPendingIntent(R.id.kw_search_root, rootClick)
        views.setTextViewText(R.id.kw_search_label, config.titleOverride.ifBlank { defaultLabel })
        views.setTextColor(R.id.kw_search_label, palette.secondaryText)
        views.setInt(R.id.kw_search_badge, "setColorFilter", palette.accentText)
        manager.updateAppWidget(appWidgetId, views)
    }
}

/**
 * Base configuration Activity shared by Krillion app widgets.
 * Works both when adding a new widget and when pressing "Edit widget" from a launcher.
 */
abstract class KrillionBaseWidgetConfigActivity : KrillionActivity() {
    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    protected abstract val defaultTitle: String
    protected open val modeOptions: List<KrillionWidgetModeOption> = emptyList()
    protected open val showMaxItemsSlider: Boolean = true
    protected open val showMetaToggle: Boolean = true
    protected open val defaultMode: String
        get() = modeOptions.firstOrNull()?.id ?: "default"

    protected abstract suspend fun buildPreviewData(
        context: Context,
        config: KrillionWidgetConfig,
    ): KrillionWidgetPreviewData

    protected abstract suspend fun onWidgetConfigured(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        config: KrillionWidgetConfig,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val ctx = LocalContext.current
        val initialConfig = remember(appWidgetId, defaultMode) {
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                KrillionWidgetConfigStore.get(ctx, appWidgetId, defaultMode)
            } else {
                KrillionWidgetConfig(appWidgetId = -1, mode = defaultMode)
            }
        }

        hostContent {
            KrillionWidgetEditorScreen(
                defaultTitle = defaultTitle,
                modeOptions = modeOptions,
                initialConfig = initialConfig,
                showMaxItemsSlider = showMaxItemsSlider,
                showMetaToggle = showMetaToggle,
                previewProvider = { cfg -> buildPreviewData(ctx, cfg) },
                onCancel = { finish() },
                onSave = { saved ->
                    if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                        val finalCfg = saved.copy(appWidgetId = appWidgetId)
                        KrillionWidgetConfigStore.save(ctx, finalCfg)
                        AppWidgetManager.getInstance(ctx)?.let { mgr ->
                            com.krillion.core.common.KrillionWidgetProvider.enqueue {
                                onWidgetConfigured(ctx.applicationContext, mgr, appWidgetId, finalCfg)
                            }
                        }
                        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, result)
                    }
                    finish()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KrillionWidgetEditorScreen(
    defaultTitle: String,
    modeOptions: List<KrillionWidgetModeOption>,
    initialConfig: KrillionWidgetConfig,
    showMaxItemsSlider: Boolean,
    showMetaToggle: Boolean,
    previewProvider: suspend (KrillionWidgetConfig) -> KrillionWidgetPreviewData,
    onCancel: () -> Unit,
    onSave: (KrillionWidgetConfig) -> Unit,
) {
    val bgSwatches = remember {
        listOf("#121418", "#0D1B2A", "#1E1B2E", "#FFFFFF", "#FF6D1A", "#0B2E26")
    }
    val accentSwatches = remember {
        listOf("#FF6D1A", "#0EA5E9", "#10B981", "#8B5CF6", "#F43F5E", "#F59E0B")
    }

    var mode by remember { mutableStateOf(initialConfig.mode) }
    var titleOverride by remember { mutableStateOf(initialConfig.titleOverride) }
    var bgColorHex by remember { mutableStateOf(initialConfig.bgColorHex) }
    var accentColorHex by remember { mutableStateOf(initialConfig.accentColorHex) }
    var bgOpacityPct by remember { mutableIntStateOf(initialConfig.bgOpacityPct) }
    var maxItems by remember { mutableIntStateOf(initialConfig.maxItems) }
    var showMeta by remember { mutableStateOf(initialConfig.showMeta) }

    val draftConfig = remember(mode, titleOverride, bgColorHex, accentColorHex, bgOpacityPct, maxItems, showMeta) {
        initialConfig.copy(
            mode = mode,
            titleOverride = titleOverride.trim(),
            bgColorHex = bgColorHex,
            accentColorHex = accentColorHex,
            bgOpacityPct = bgOpacityPct,
            maxItems = maxItems,
            showMeta = showMeta,
        )
    }
    val preview by androidx.compose.runtime.produceState(
        initialValue = KrillionWidgetPreviewData(defaultTitle, ""),
        key1 = draftConfig.mode,
        key2 = draftConfig.maxItems,
        key3 = draftConfig.showMeta,
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            previewProvider(draftConfig)
        }
    }
    val (br, bg, bb) = KrillionWidgetConfigStore.parseRgb(bgColorHex)
    val (ar, ag, ab) = KrillionWidgetConfigStore.parseRgb(accentColorHex)
    val isLight = bgOpacityPct >= 45 && KrillionWidgetConfigStore.isLightColorHex(bgColorHex)
    val primaryColor = if (isLight) Color(0xFF111827) else Color.White
    val secondaryColor = if (isLight) Color(0xFF374151) else Color(0xFFCBD5E1)
    val accentColor = Color(ar, ag, ab)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(appString(R.string.krillion_widget_cfg_title), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = appString(R.string.krillion_cd_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live preview card over wallpaper gradient
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF1F2A44), Color(0xFF0F172A), Color(0xFF090B10))),
                    )
                    .padding(horizontal = 16.dp, vertical = 22.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(br, bg, bb).copy(alpha = bgOpacityPct / 100f),
                    border = BorderStroke(
                        1.dp,
                        if (isLight) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = titleOverride.trim().ifBlank { preview.headerTitle.ifBlank { defaultTitle } },
                                color = primaryColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (preview.badgeText.isNotBlank() || preview.badgeIconRes != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = accentColor.copy(alpha = 0.18f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        preview.badgeIconRes?.let { res ->
                                            Icon(
                                                painter = painterResource(res),
                                                contentDescription = null,
                                                tint = accentColor,
                                                modifier = Modifier.size(12.dp),
                                            )
                                        }
                                        if (preview.badgeText.isNotBlank()) {
                                            Text(
                                                text = preview.badgeText,
                                                color = accentColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (preview.heroValue.isNotBlank()) {
                            Text(
                                text = preview.heroValue,
                                color = accentColor,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (showMeta && preview.heroSubtitle.isNotBlank()) {
                            Text(
                                text = preview.heroSubtitle,
                                color = secondaryColor,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        preview.rows.take(maxItems).forEachIndexed { idx, (title, sub) ->
                            val iconSpec = preview.rowIcons.getOrNull(idx)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 1.dp),
                            ) {
                                if (iconSpec != null) {
                                    Icon(
                                        painter = painterResource(iconSpec.first),
                                        contentDescription = null,
                                        tint = iconSpec.second ?: accentColor,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Column {
                                    Text(title, color = primaryColor, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (showMeta && sub.isNotBlank()) {
                                        Text(sub, color = secondaryColor, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (preview.actionIconRes.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            ) {
                                preview.actionIconRes.forEachIndexed { idx, res ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 5.dp),
                                        ) {
                                            Icon(
                                                painter = painterResource(res),
                                                contentDescription = null,
                                                tint = if (idx == 1) accentColor else primaryColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (preview.actions.isNotEmpty()) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            ) {
                                preview.actions.forEachIndexed { idx, label ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (idx == 1) accentColor else primaryColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (modeOptions.size > 1) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(appString(R.string.krillion_widget_cfg_mode), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        val selectedOpt = modeOptions.firstOrNull { it.id == mode } ?: modeOptions.first()
                        KrillionDropdownSelector(
                            items = modeOptions,
                            selectedItem = selectedOpt,
                            itemLabel = { it.label },
                            onSelect = { mode = it.id },
                            modifier = Modifier.fillMaxWidth(),
                        )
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
                    Text(appString(R.string.krillion_widget_cfg_style), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)

                    OutlinedTextField(
                        value = titleOverride,
                        onValueChange = { titleOverride = it },
                        label = { Text(appString(R.string.krillion_widget_cfg_title_label)) },
                        placeholder = { Text(defaultTitle) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(appString(R.string.krillion_widget_cfg_bg_color), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        bgSwatches.forEach { hex ->
                            val (r, g, b) = KrillionWidgetConfigStore.parseRgb(hex)
                            val selected = bgColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(r, g, b))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape,
                                    )
                                    .clickable { bgColorHex = hex },
                            )
                        }
                    }

                    Text(appString(R.string.krillion_widget_cfg_accent_color), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        accentSwatches.forEach { hex ->
                            val (r, g, b) = KrillionWidgetConfigStore.parseRgb(hex)
                            val selected = accentColorHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(r, g, b))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.35f),
                                        shape = CircleShape,
                                    )
                                    .clickable { accentColorHex = hex },
                            )
                        }
                    }

                    Text(
                        appString(R.string.krillion_widget_cfg_opacity, bgOpacityPct),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = bgOpacityPct.toFloat(),
                        onValueChange = { bgOpacityPct = it.roundToInt() },
                        valueRange = 0f..100f,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (showMaxItemsSlider) {
                        Text(
                            appString(R.string.krillion_widget_cfg_max_items, maxItems),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = maxItems.toFloat(),
                            onValueChange = { maxItems = it.roundToInt().coerceIn(2, 6) },
                            valueRange = 2f..6f,
                            steps = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (showMetaToggle) {
                        KrillionSwitchRow(
                            title = appString(R.string.krillion_widget_cfg_show_meta),
                            subtitle = null,
                            checked = showMeta,
                            onCheckedChange = { showMeta = it },
                        )
                    }
                }
            }

            Button(
                onClick = { onSave(draftConfig) },
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
                Text(appString(R.string.krillion_widget_cfg_save), fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
