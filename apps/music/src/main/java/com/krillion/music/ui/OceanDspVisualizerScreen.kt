package com.krillion.music.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.music.R
import com.krillion.music.data.AudioPipelineInfo
import com.krillion.music.model.EqPresetId
import com.krillion.music.model.MusicDatabase
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private data class OceanDspStage(
    val title: String,
    val badge: String,
    val explanation: String,
    val active: Boolean,
    val isShrimpNode: Boolean = false,
)

/**
 * Full-screen interactive Ocean DSP Processing Map featuring a detailed anatomical Krillion shrimp
 * representing the EQ/AutoEQ engine alongside animated ocean currents and detailed stage explanations.
 */
@Composable
fun OceanDspVisualizerScreen(
    database: MusicDatabase,
    pipelineInfo: AudioPipelineInfo?,
    onDismiss: () -> Unit,
) {
    val isDark = LocalKrillionIsDark.current
    val bypass = database.bitPerfectUsbDac
    val tideActive = database.replayGainEnabled || abs(database.preampDb) > 0.05f
    val shrimpEqActive = database.eqEnabled || database.irEnabled || database.parametricBands.isNotEmpty()
    val currentsActive = database.crossfeedEnabled || abs(database.balance) > 0.02f
    val shellActive = database.limiterEnabled || database.ditherEnabled

    val stages = listOf(
        OceanDspStage(
            title = appString(R.string.ocean_dsp_stage_source),
            badge = pipelineInfo?.let { "${it.sampleRateHz / 1000} kHz • ${it.bitDepth}-bit" } ?: "PCM / DSD",
            explanation = appString(R.string.ocean_dsp_desc_source),
            active = true,
        ),
        OceanDspStage(
            title = appString(R.string.ocean_dsp_stage_tide),
            badge = if (bypass) "Bypass" else "${database.replayGainMode.name} • ${String.format(Locale.US, "%+.1f dB", database.preampDb)}",
            explanation = appString(R.string.ocean_dsp_desc_tide),
            active = !bypass && tideActive,
        ),
        OceanDspStage(
            title = appString(R.string.ocean_dsp_stage_shrimp_eq),
            badge = if (bypass) "Bypass" else database.eqPreset.name,
            explanation = appString(R.string.ocean_dsp_desc_shrimp_eq),
            active = !bypass && shrimpEqActive,
            isShrimpNode = true,
        ),
        OceanDspStage(
            title = appString(R.string.ocean_dsp_stage_currents),
            badge = if (bypass) "Bypass" else if (currentsActive) "Crossfeed" else "Neutral",
            explanation = appString(R.string.ocean_dsp_desc_currents),
            active = !bypass && currentsActive,
        ),
        OceanDspStage(
            title = appString(R.string.ocean_dsp_stage_shell),
            badge = if (bypass) "Bypass" else listOfNotNull("Limiter".takeIf { database.limiterEnabled }, "TPDF".takeIf { database.ditherEnabled }).joinToString(" + ").ifBlank { "Off" },
            explanation = appString(R.string.ocean_dsp_desc_shell),
            active = !bypass && shellActive,
        ),
        OceanDspStage(
            title = appString(R.string.ocean_dsp_stage_pearl),
            badge = if (bypass) "Bit-Perfect USB" else if (database.dopOutputEnabled) "DoP" else "AudioTrack",
            explanation = appString(R.string.ocean_dsp_desc_pearl),
            active = true,
        ),
    )

    var selectedIdx by remember { mutableIntStateOf(2) }
    val pulse by rememberInfiniteTransition(label = "ocean_dsp_flow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "flow_t",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = appString(DesignR.string.krillion_cd_back),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.ocean_dsp_dialog_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (bypass) appString(R.string.ocean_dsp_bitperfect_bypass) else appString(R.string.ocean_dsp_map_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (bypass) Color(0xFFFBBF24) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Detailed interactive ocean scene canvas with anatomical Krillion shrimp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(22.dp)),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF0A2E6E), Color(0xFF051A3E), Color(0xFF030D21))
                                } else {
                                    listOf(Color(0xFF4FC3F7), Color(0xFF0288D1), Color(0xFF01579B))
                                },
                            ),
                        )

                        // Layered static ocean wave ridges
                        for (layer in 0..2) {
                            val baseY = h * (0.30f + layer * 0.22f)
                            val wave = Path().apply {
                                moveTo(0f, baseY)
                                val steps = 40
                                for (i in 1..steps) {
                                    val t = i / steps.toFloat()
                                    val y = baseY + sin(t * 2 * PI * (2 + layer) + layer).toFloat() * (6.dp.toPx())
                                    lineTo(t * w, y)
                                }
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(wave, color = Color(0xFF7DD3FC).copy(alpha = 0.08f + layer * 0.03f))
                        }

                        val midY = h * 0.56f
                        val xs = List(stages.size) { idx -> w * 0.09f + w * 0.82f * (idx.toFloat() / (stages.size - 1)) }

                        // Main signal current line
                        drawLine(
                            color = if (bypass) Color(0x5594A3B8) else Color(0xFF38BDF8),
                            start = Offset(xs.first(), midY),
                            end = Offset(xs.last(), midY),
                            strokeWidth = 4.5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )

                        // Animated signal particles flowing left to right
                        val particleCount = 6
                        for (i in 0 until particleCount) {
                            val frac = (pulse + i.toFloat() / particleCount) % 1f
                            val px = xs.first() + (xs.last() - xs.first()) * frac
                            val py = if (bypass) {
                                val t = frac
                                (1 - t) * (1 - t) * midY + 2 * (1 - t) * t * (h * 0.14f) + t * t * midY
                            } else {
                                midY
                            }
                            drawCircle(
                                color = if (bypass) Color(0xFFFBBF24) else Color(0xFFE0F2FE),
                                radius = 3.6.dp.toPx(),
                                center = Offset(px, py),
                            )
                        }

                        // Golden bit-perfect bypass arc above the DSP chain
                        if (bypass) {
                            val bypassPath = Path().apply {
                                moveTo(xs.first(), midY)
                                quadraticTo(w * 0.5f, h * 0.10f, xs.last(), midY)
                            }
                            drawPath(
                                path = bypassPath,
                                color = Color(0xFFFBBF24),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }

                        // Draw each stage node
                        stages.forEachIndexed { idx, st ->
                            val isSelected = idx == selectedIdx
                            val cx = xs[idx]
                            val nodeColor = when {
                                idx == 5 -> Color(0xFFFDE68A)
                                st.active -> Color(0xFF38BDF8)
                                else -> Color(0xFF64748B)
                            }
                            if (st.isShrimpNode) {
                                if (isSelected) {
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.25f),
                                        radius = 36.dp.toPx(),
                                        center = Offset(cx, midY - 6.dp.toPx()),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                                drawDetailedShrimp(
                                    center = Offset(cx, midY - 6.dp.toPx()),
                                    scale = 1.15f,
                                    isDark = isDark,
                                    active = st.active,
                                )
                            } else {
                                val r = if (isSelected) 16.dp.toPx() else 12.dp.toPx()
                                drawCircle(color = nodeColor.copy(alpha = 0.26f), radius = r * 1.45f, center = Offset(cx, midY))
                                drawCircle(color = nodeColor, radius = r, center = Offset(cx, midY))
                                if (isSelected) {
                                    drawCircle(
                                        color = Color.White,
                                        radius = r + 3.dp.toPx(),
                                        center = Offset(cx, midY),
                                        style = Stroke(width = 2.dp.toPx()),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(stages) { idx, stage ->
                        val selected = idx == selectedIdx
                        KrillionBundledCard(
                            onClick = { selectedIdx = idx },
                            selected = selected,
                            accentStripeColor = when {
                                stage.isShrimpNode && stage.active -> if (isDark) Color(0xFFFF6D1A) else Color(0xFF5A5E66)
                                stage.active -> MaterialTheme.colorScheme.primary
                                else -> null
                            },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${stage.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (stage.active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = stage.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (stage.active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = stage.explanation,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Draws a detailed anatomical Krillion shrimp (segmented abdomen, carapace, serrated rostrum,
 * fan tail, long antennae, legs, and stalked glossy eye).
 */
internal fun DrawScope.drawDetailedShrimp(
    center: Offset,
    scale: Float,
    isDark: Boolean,
    active: Boolean,
) {
    val body = when {
        !active -> Color(0xFF64748B)
        isDark -> Color(0xFFFF7043)
        else -> Color(0xFF5A5E66)
    }
    val shade = when {
        !active -> Color(0xFF475569)
        isDark -> Color(0xFFD84315)
        else -> Color(0xFF3E4147)
    }
    val highlight = when {
        !active -> Color(0xFF94A3B8)
        isDark -> Color(0xFFFFAB91)
        else -> Color(0xFF8B909A)
    }
    val u = 22.dp.toPx() * scale

    withTransform({
        translate(left = center.x, top = center.y)
    }) {
        // Long sweeping antennae
        val ant1 = Path().apply {
            moveTo(u * 0.42f, -u * 0.36f)
            cubicTo(u * 0.95f, -u * 1.05f, u * 1.45f, -u * 0.95f, u * 1.65f, -u * 0.55f)
        }
        val ant2 = Path().apply {
            moveTo(u * 0.45f, -u * 0.25f)
            cubicTo(u * 1.02f, -u * 0.58f, u * 1.42f, -u * 0.45f, u * 1.56f, -u * 0.12f)
        }
        drawPath(ant1, color = shade, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
        drawPath(ant2, color = body, style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))

        // Articulated walking legs
        for (i in 0..3) {
            val lx = (-0.12f + i * 0.17f) * u
            drawPath(
                Path().apply {
                    moveTo(lx, u * 0.18f)
                    lineTo(lx - u * 0.08f, u * 0.46f)
                    lineTo(lx + u * 0.10f, u * 0.62f)
                },
                color = shade,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Layered fan tail (uropods + telson)
        val tailUpper = Path().apply {
            moveTo(-u * 0.72f, u * 0.22f)
            quadraticTo(-u * 1.32f, -u * 0.06f, -u * 1.25f, u * 0.28f)
            close()
        }
        val tailLower = Path().apply {
            moveTo(-u * 0.72f, u * 0.26f)
            quadraticTo(-u * 1.28f, u * 0.42f, -u * 1.08f, u * 0.68f)
            close()
        }
        drawPath(tailUpper, color = shade)
        drawPath(tailLower, color = body)

        // Segmented curved abdomen (4 somites)
        drawOval(body, Offset(-u * 0.86f, -u * 0.06f), androidx.compose.ui.geometry.Size(u * 0.56f, u * 0.52f))
        drawOval(shade, Offset(-u * 0.58f, -u * 0.26f), androidx.compose.ui.geometry.Size(u * 0.60f, u * 0.62f))
        drawOval(body, Offset(-u * 0.30f, -u * 0.44f), androidx.compose.ui.geometry.Size(u * 0.66f, u * 0.70f))

        // Carapace + pointed rostrum
        val carapace = Path().apply {
            moveTo(-u * 0.06f, -u * 0.48f)
            quadraticTo(u * 0.48f, -u * 0.68f, u * 0.92f, -u * 0.32f)
            quadraticTo(u * 0.68f, -u * 0.14f, u * 0.55f, u * 0.14f)
            quadraticTo(u * 0.12f, u * 0.28f, -u * 0.06f, u * 0.12f)
            close()
        }
        drawPath(carapace, color = body)
        drawPath(carapace, color = shade.copy(alpha = 0.7f), style = Stroke(width = 1.2.dp.toPx()))

        // Dorsal highlight sheen
        drawOval(
            color = highlight.copy(alpha = 0.62f),
            topLeft = Offset(u * 0.02f, -u * 0.44f),
            size = androidx.compose.ui.geometry.Size(u * 0.42f, u * 0.14f),
        )

        // Segment seam lines
        drawArc(
            color = shade.copy(alpha = 0.78f),
            startAngle = 115f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(-u * 0.58f, -u * 0.26f),
            size = androidx.compose.ui.geometry.Size(u * 0.60f, u * 0.62f),
            style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round),
        )

        // Stalked glossy eye
        val eye = Offset(u * 0.52f, -u * 0.24f)
        drawCircle(color = Color(0xFF14100E), radius = u * 0.095f, center = eye)
        drawCircle(color = Color.White, radius = u * 0.036f, center = Offset(eye.x + u * 0.03f, eye.y - u * 0.03f))
    }
}

/**
 * Full-screen spacious 10-band Equalizer editor with live frequency curve, presets,
 * large legible band rows, and Pre-Amp / Balance controls.
 */
@Composable
fun FullScreenEqualizerDialog(
    database: MusicDatabase,
    onSetEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPresetId) -> Unit,
    onSetBand10Db: (Int, Float) -> Unit,
    onSetPreampDb: (Float) -> Unit,
    onSetBalance: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val bandLabels = remember {
        listOf("31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz", "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz")
    }
    val accent = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = appString(DesignR.string.krillion_cd_back))
                    }
                    Text(
                        text = appString(R.string.eq_full_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onSelectPreset(EqPresetId.FLAT) }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = appString(R.string.preset_flat))
                    }
                    KrillionSwitch(checked = database.eqEnabled, onCheckedChange = onSetEnabled)
                }

                // Live frequency response curve preview
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .padding(horizontal = 16.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
                        val w = size.width
                        val h = size.height
                        val midY = h / 2f
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.35f),
                            start = Offset(0f, midY),
                            end = Offset(w, midY),
                            strokeWidth = 1.dp.toPx(),
                        )
                        val pts = (0 until 10).map { i ->
                            val db = database.customEq10BandsDb.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
                            val x = w * (i / 9f)
                            val y = midY - (db / 12f) * (h * 0.44f)
                            Offset(x, y)
                        }
                        val curve = Path().apply {
                            moveTo(pts.first().x, pts.first().y)
                            for (i in 1 until pts.size) {
                                val prev = pts[i - 1]
                                val curr = pts[i]
                                val cx = (prev.x + curr.x) / 2f
                                cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                            }
                        }
                        drawPath(
                            path = curve,
                            color = if (database.eqEnabled) accent else Color.Gray,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                        pts.forEach { p ->
                            drawCircle(
                                color = if (database.eqEnabled) accent else Color.Gray,
                                radius = 4.dp.toPx(),
                                center = p,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Preset chips row
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(EqPresetId.entries) { _, preset ->
                        val labelRes = when (preset) {
                            EqPresetId.FLAT -> R.string.preset_flat
                            EqPresetId.BASS_BOOST -> R.string.preset_bass
                            EqPresetId.VOCAL -> R.string.preset_vocal
                            EqPresetId.ROCK -> R.string.preset_rock
                            EqPresetId.ACOUSTIC -> R.string.preset_acoustic
                            EqPresetId.HARMAN -> R.string.preset_harman
                            EqPresetId.CUSTOM -> R.string.preset_custom
                        }
                        val selected = database.eqPreset == preset
                        Surface(
                            onClick = { onSelectPreset(preset) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) accent else MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = appString(labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(bandLabels) { idx, freq ->
                        val valueDb = database.customEq10BandsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
                        KrillionBundledCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = freq,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%+.1f dB", valueDb),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (abs(valueDb) > 0.05f) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { onSetBand10Db(idx, (valueDb - 0.5f).coerceIn(-12f, 12f)) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.size(36.dp),
                                    ) { Text("-", fontWeight = FontWeight.Bold) }
                                    Slider(
                                        value = valueDb,
                                        onValueChange = { onSetBand10Db(idx, it.coerceIn(-12f, 12f)) },
                                        valueRange = -12f..12f,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedButton(
                                        onClick = { onSetBand10Db(idx, (valueDb + 0.5f).coerceIn(-12f, 12f)) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.size(36.dp),
                                    ) { Text("+", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                    item {
                        KrillionBundledCard(contentPadding = PaddingValues(14.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Pre-Amp", fontWeight = FontWeight.Bold)
                                    Text(String.format(Locale.US, "%+.1f dB", database.preampDb), color = accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = database.preampDb.coerceIn(-12f, 12f),
                                    onValueChange = onSetPreampDb,
                                    valueRange = -12f..12f,
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Balance", fontWeight = FontWeight.Bold)
                                    Text(String.format(Locale.US, "%+.0f%%", database.balance * 100f), color = accent, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = database.balance.coerceIn(-1f, 1f),
                                    onValueChange = onSetBalance,
                                    valueRange = -1f..1f,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
