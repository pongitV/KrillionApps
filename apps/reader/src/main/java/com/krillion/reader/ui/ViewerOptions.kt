package com.krillion.reader.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import com.krillion.reader.model.MangaReadingMode
import com.krillion.reader.ui.ViewOption.*
import android.content.Context
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalConfiguration

internal enum class ViewOption(val label: Int, val initial: Int = 0, val choices: Int = 0) {
    ROTATION(R.string.rv_rotation, choices = R.string.rv_rotation_choices),
    ZONES(R.string.rv_zones, choices = R.string.rv_zones_choices),
    INVERT(R.string.rv_invert, choices = R.string.rv_invert_choices),
    LAYOUT(R.string.rv_layout, choices = R.string.rv_layout_choices),
    MARGIN(R.string.rv_margin, choices = R.string.rv_margin_choices),
    SCALE(R.string.rv_scale, choices = R.string.rv_scale_choices),
    ORIGIN(R.string.rv_origin, choices = R.string.rv_origin_choices),
    SMALL(R.string.rv_small),
    CROP(R.string.rv_crop),
    WIDE(R.string.rv_wide, 1),
    SPLIT(R.string.rv_split),
    REVERSE_SPLIT(R.string.rv_reverse_split),
    ROTATE(R.string.rv_rotate),
    REVERSE_ROTATE(R.string.rv_reverse_rotate),
    ANIMATE(R.string.rv_animate, 1),
    REVERSE_PAIR(R.string.rv_reverse_pair),
    SHIFT(R.string.rv_shift),
    NOZOOM(R.string.rv_nozoom),
    DOUBLETAP(R.string.rv_doubletap, 1),
    PINCH(R.string.rv_pinch, 1),
    SMOOTH(R.string.rv_smooth, 1),
    PADDING(R.string.rv_padding, 0),
    GAP(R.string.rv_gap, 12),
    BACKGROUND(R.string.rv_background, choices = R.string.rv_background_choices),
    NUMBER(R.string.rv_number, 1),
    HORIZONTAL(R.string.rv_horizontal),
    LANDSCAPE(R.string.rv_landscape),
    LEFT(R.string.rv_left),
    FULLSCREEN(R.string.rv_fullscreen),
    AWAKE(R.string.rv_awake, 1),
    LONGPRESS(R.string.rv_longpress, 1),
    TRANSITION(R.string.rv_transition, 1),
    FLASH(R.string.rv_flash),
    FLASH_STYLE(R.string.rv_flash_style, choices = R.string.rv_flash_style_choices),
    DURATION(R.string.rv_duration, 100),
    INTERVAL(R.string.rv_interval, 1),
    AUTO(R.string.rv_auto, 1),
    BRIGHTNESS(R.string.rv_brightness),
    LIGHT(R.string.rv_light, 55),
    TINT(R.string.rv_tint),
    RED(R.string.rv_red, 255),
    GREEN(R.string.rv_green, 170),
    BLUE(R.string.rv_blue, 70),
    ALPHA(R.string.rv_alpha, 25),
    BLEND(R.string.rv_blend, choices = R.string.rv_blend_choices),
    GRAY(R.string.rv_gray),
    NEGATIVE(R.string.rv_negative),
    LAND_ZOOM(R.string.rv_land_zoom),
    NOOUT(R.string.rv_noout),
    CUTOUT(R.string.rv_cutout),
    STRIP_CROP(R.string.rv_strip_crop),
    GAPPED_CROP(R.string.rv_gapped_crop),
    STRIP_ANIMATE(R.string.rv_animate, 1),
    STRIP_REVERSE_SPLIT(R.string.rv_reverse_split),
    STRIP_ROTATE(R.string.rv_rotate),
    STRIP_REVERSE_ROTATE(R.string.rv_reverse_rotate),
    STRIP_DOUBLETAP(R.string.rv_doubletap, 1),
    STRIP_PINCH(R.string.rv_pinch, 1),
    STRIP_SCALE(R.string.rv_strip_scale, choices = R.string.rv_strip_scale_choices),
    STRIP_SPLIT(R.string.rv_strip_split),
    STRIP_ZONES(R.string.rv_strip_zones, choices = R.string.rv_strip_zones_choices),
    STRIP_INVERT(R.string.rv_strip_invert, choices = R.string.rv_strip_invert_choices),
}

internal class ViewerOptions(context: Context, workId: String) {
    private val store = context.getSharedPreferences("manga_viewer", Context.MODE_PRIVATE)
    private val values = mutableStateMapOf<ViewOption, Int>()
    private val rotationKey = "rotation:$workId"
    private fun name(key: ViewOption) = if (key == ROTATION) rotationKey else key.name
    init {
        ViewOption.entries.forEach { values[it] = store.getInt(name(it), it.initial) }
    }
    operator fun get(key: ViewOption) = values[key] ?: key.initial
    fun enabled(key: ViewOption) = get(key) != 0
    fun toggle(key: ViewOption) = set(key, 1 - get(key))
    operator fun set(key: ViewOption, value: Int) {
        values[key] = value
        store.edit().putInt(name(key), value).apply()
    }
}

internal fun MangaReadingMode.label() = when (this) {
    MangaReadingMode.RTL -> R.string.mode_rtl
    MangaReadingMode.LTR -> R.string.mode_ltr
    MangaReadingMode.WEBTOON -> R.string.mode_webtoon
    MangaReadingMode.GAPPED -> R.string.rv_gaps
    MangaReadingMode.SINGLE_VERTICAL -> R.string.mode_vertical
}

@Composable
private fun Heading(label: Int) {
    Text(appString(label), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
}

@Composable
internal fun Chips(labels: List<String>, value: Int, select: (Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { i, title ->
            FilterChip(selected = i == value, onClick = { select(i) }, label = { Text(title) })
        }
    }
}

@Composable
internal fun ViewerOptions.choices(vararg keys: ViewOption) {
    for (key in keys) {
        Heading(key.label)
        Chips(appString(key.choices).split('/'), this[key]) { this[key] = it }
    }
}

@Composable
internal fun ViewerOptions.flags(vararg keys: ViewOption) {
    for (key in keys) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(enabled(key), role = Role.Checkbox) { toggle(key) },
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(enabled(key), onCheckedChange = null)
            Text(appString(key.label), Modifier.padding(start = 14.dp))
        }
    }
}

@Composable
private fun ViewerOptions.range(key: ViewOption, max: Int, min: Int = 0) {
    Text("${appString(key.label)}  ·  ${this[key]}", style = MaterialTheme.typography.labelLarge)
    Slider(this[key].toFloat(), { this[key] = it.toInt() }, valueRange = min.toFloat()..max.toFloat())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSettingsSheet(
    options: ViewerOptions, override: MangaReadingMode?, choose: (MangaReadingMode?) -> Unit, close: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ReaderSettingsContent(options, override, choose)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSettingsContent(
    options: ViewerOptions, override: MangaReadingMode?, choose: (MangaReadingMode?) -> Unit,
    initialTab: Int = 0,
) {
    var tab by remember { mutableIntStateOf(initialTab) }
    val height = LocalConfiguration.current.screenHeightDp.dp
    Column(Modifier.fillMaxWidth().heightIn(max = height * 0.76f)) {
        PrimaryTabRow(selectedTabIndex = tab) {
            listOf(R.string.label_reading_mode, R.string.rv_general, R.string.rv_filters).forEachIndexed { i, label ->
                Tab(tab == i, onClick = { tab = i }, text = { Text(appString(label), maxLines = 2) })
            }
        }
        key(tab) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(bottom = 24.dp)) {
                with(options) {
                    when (tab) {
                        0 -> {
                            Heading(R.string.rv_series)
                            val modes = listOf(null) + MangaReadingMode.entries
                            Chips(modes.map { appString(it?.label() ?: R.string.rv_default_mode) }, modes.indexOf(override)) { choose(modes[it]) }
                            choices(ROTATION)
                            Heading(R.string.rv_paged)
                            choices(ZONES, INVERT, SCALE, ORIGIN, LAYOUT)
                            flags(SMALL, CROP, WIDE, SPLIT)
                            if (enabled(SPLIT)) flags(REVERSE_SPLIT)
                            flags(ROTATE)
                            if (enabled(ROTATE)) flags(REVERSE_ROTATE)
                            flags(ANIMATE, REVERSE_PAIR, SHIFT, NOZOOM, DOUBLETAP, PINCH, LAND_ZOOM)
                            choices(MARGIN)
                            Heading(R.string.rv_strip)
                            choices(STRIP_ZONES, STRIP_INVERT, STRIP_SCALE)
                            flags(STRIP_CROP, GAPPED_CROP, SMOOTH, STRIP_ANIMATE, STRIP_SPLIT)
                            if (enabled(STRIP_SPLIT)) flags(STRIP_REVERSE_SPLIT)
                            flags(STRIP_ROTATE)
                            if (enabled(STRIP_ROTATE)) flags(STRIP_REVERSE_ROTATE)
                            flags(STRIP_DOUBLETAP, STRIP_PINCH, NOOUT)
                            range(PADDING, 30)
                            range(GAP, 48)
                        }
                        1 -> {
                            choices(BACKGROUND)
                            flags(NUMBER, HORIZONTAL, LANDSCAPE, LEFT, FULLSCREEN, CUTOUT, AWAKE, LONGPRESS, TRANSITION, FLASH)
                            if (enabled(FLASH)) {
                                choices(FLASH_STYLE)
                                range(DURATION, 500, 40)
                                range(INTERVAL, 30, 1)
                            }
                            flags(AUTO)
                        }
                        else -> {
                            flags(BRIGHTNESS)
                            if (enabled(BRIGHTNESS)) range(LIGHT, 100, 1)
                            flags(TINT)
                            if (enabled(TINT)) {
                                choices(BLEND)
                                range(RED, 255)
                                range(GREEN, 255)
                                range(BLUE, 255)
                                range(ALPHA, 100)
                            }
                            flags(GRAY, NEGATIVE)
                        }
                    }
                }
            }
        }
    }
}
