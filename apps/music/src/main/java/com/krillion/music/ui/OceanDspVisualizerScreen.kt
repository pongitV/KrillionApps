package com.krillion.music.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import com.krillion.core.designsystem.components.krillionCanvasSemantics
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.components.KrillionBundledCard
import com.krillion.core.designsystem.components.KrillionSwitch
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.LocalKrillionIsDark
import com.krillion.music.R
import com.krillion.music.data.AudioPipelineInfo
import com.krillion.music.model.EqPresetId
import com.krillion.music.model.MusicDatabase
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SignalChainStage(
    val shortCode: String,
    val title: String,
    val telemetry: String,
    val explanation: String,
    val active: Boolean,
    val bypassed: Boolean = false,
)

/**
 * Full-screen professional audio signal chain inspector.
 * Draws a technical DSP block diagram with a single animated Krillion shrimp marker
 * tracking where the audio signal currently travels (or along the Bit-Perfect bypass rail).
 */
@Composable
fun OceanDspVisualizerScreen(
    database: MusicDatabase,
    pipelineInfo: AudioPipelineInfo?,
    isPlaying: Boolean = false,
    playbackSpeed: Float = 1f,
    onDismiss: () -> Unit,
) {
    val isDark = LocalKrillionIsDark.current
    val appResources = LocalAppResources.current
    val bypass = pipelineInfo?.bitPerfectActive == true
    val isMediaPlayer = pipelineInfo?.engineLabel == "MediaPlayer" ||
        !database.hiResEngineEnabled ||
        abs(playbackSpeed - 1.0f) >= 0.01f
    val gainActive = !bypass && !isMediaPlayer && (database.replayGainEnabled || abs(database.preampDb) > 0.05f)
    val eqActive = !bypass && (
        database.eqEnabled ||
            (!isMediaPlayer && ((database.irEnabled && database.irTaps.isNotEmpty()) || database.parametricBands.isNotEmpty()))
        )
    val stereoActive = !bypass && !isMediaPlayer && (database.crossfeedEnabled || abs(database.balance) > 0.02f)
    val dynamicsActive = !bypass && !isMediaPlayer && (database.limiterEnabled || database.ditherEnabled)

    val sourceTelemetry = pipelineInfo?.let {
        val codec = it.mimeType.substringAfter('/').uppercase(Locale.US)
        val state = if (isPlaying) "Playing" else "Paused"
        "$state • $codec • ${String.format(Locale.US, "%.1f kHz", it.sampleRateHz / 1000f)} • ${it.bitDepth}-bit"
    } ?: if (isPlaying) "PCM Float32 • Active" else "Idle • Ready"

    val gainTelemetry = when {
        bypass -> appString(R.string.dsp_status_bypassed)
        isMediaPlayer -> appString(R.string.dsp_status_off) + " (MediaPlayer)"
        else -> {
            val rgState = if (database.replayGainEnabled) database.replayGainMode.name else "RG Off"
            "$rgState • ${String.format(Locale.US, "%+.1f dB", database.preampDb)}"
        }
    }

    val eqTelemetry = when {
        bypass -> appString(R.string.dsp_status_bypassed)
        else -> buildList {
            if (database.eqEnabled) {
                val maxBoost = database.customEq10BandsDb.maxByOrNull { abs(it) } ?: 0f
                val peakStr = String.format(Locale.US, "%+.1f dB", maxBoost)
                if (isMediaPlayer) {
                    add("Native 5-Band (${database.eqPreset.name}, peak $peakStr)")
                } else {
                    add("10-Band (${database.eqPreset.name}, peak $peakStr)")
                }
            }
            if (!isMediaPlayer && database.parametricBands.isNotEmpty()) add("AutoEQ ${database.parametricBands.size}f")
            if (!isMediaPlayer && database.irEnabled && database.irTaps.isNotEmpty()) add("IR ${database.irTaps.size} taps")
        }.joinToString(" • ").ifBlank { appString(R.string.dsp_status_off) }
    }

    val stereoTelemetry = when {
        bypass -> appString(R.string.dsp_status_bypassed)
        isMediaPlayer -> appString(R.string.dsp_status_off) + " (MediaPlayer)"
        else -> {
            val balPct = (database.balance * 100f).roundToInt()
            val balStr = when {
                balPct == 0 -> "C"
                balPct > 0 -> "R+$balPct%"
                else -> "L+${-balPct}%"
            }
            val cfStr = if (database.crossfeedEnabled) "Crossfeed On" else "Crossfeed Off"
            "$cfStr • Bal $balStr"
        }
    }

    val dynamicsTelemetry = when {
        bypass -> appString(R.string.dsp_status_bypassed)
        isMediaPlayer -> appString(R.string.dsp_status_off) + " (MediaPlayer)"
        else -> listOfNotNull(
            "Limiter -0.7 dBFS".takeIf { database.limiterEnabled },
            "TPDF Dither".takeIf { database.ditherEnabled },
        ).joinToString(" • ").ifBlank { appString(R.string.dsp_status_off) }
    }

    val sinkTelemetry = when {
        bypass -> "USB DAC Bit-Perfect"
        pipelineInfo != null -> pipelineInfo.engineLabel
        isMediaPlayer -> "MediaPlayer (${String.format(Locale.US, "%.2fx", playbackSpeed)})"
        database.dopOutputEnabled -> "DoP 24-bit (Ready)"
        else -> "AudioTrack Float32 (Ready)"
    }

    val stages = listOf(
        SignalChainStage(
            shortCode = "IN",
            title = appString(R.string.ocean_dsp_stage_source),
            telemetry = sourceTelemetry,
            explanation = appString(R.string.ocean_dsp_desc_source),
            active = pipelineInfo != null || isPlaying,
        ),
        SignalChainStage(
            shortCode = "GAIN",
            title = appString(R.string.ocean_dsp_stage_tide),
            telemetry = gainTelemetry,
            explanation = appString(R.string.ocean_dsp_desc_tide),
            active = gainActive,
            bypassed = bypass,
        ),
        SignalChainStage(
            shortCode = "EQ",
            title = appString(R.string.ocean_dsp_stage_shrimp_eq),
            telemetry = eqTelemetry,
            explanation = appString(R.string.ocean_dsp_desc_shrimp_eq),
            active = eqActive,
            bypassed = bypass,
        ),
        SignalChainStage(
            shortCode = "L/R",
            title = appString(R.string.ocean_dsp_stage_currents),
            telemetry = stereoTelemetry,
            explanation = appString(R.string.ocean_dsp_desc_currents),
            active = stereoActive,
            bypassed = bypass,
        ),
        SignalChainStage(
            shortCode = "LIM",
            title = appString(R.string.ocean_dsp_stage_shell),
            telemetry = dynamicsTelemetry,
            explanation = appString(R.string.ocean_dsp_desc_shell),
            active = dynamicsActive,
            bypassed = bypass,
        ),
        SignalChainStage(
            shortCode = "OUT",
            title = appString(R.string.ocean_dsp_stage_pearl),
            telemetry = sinkTelemetry,
            explanation = appString(R.string.ocean_dsp_desc_pearl),
            active = pipelineInfo != null || isPlaying,
        ),
    )

    var selectedIdx by remember { mutableIntStateOf(0) }
    val animProgress by rememberInfiniteTransition(label = "dsp_signal_flow").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "signal_t",
    )
    val flowProgress = if (isPlaying) animProgress else 0f

    val currentStageIdx = when {
        !isPlaying -> -1
        bypass -> if (flowProgress < 0.14f) 0 else if (flowProgress > 0.86f) 5 else -1
        else -> (flowProgress * stages.size).toInt().coerceIn(0, stages.lastIndex)
    }
    val currentStageLabel = when {
        !isPlaying && pipelineInfo != null -> "Paused"
        !isPlaying -> "Idle"
        currentStageIdx >= 0 -> stages[currentStageIdx].shortCode + " - " + stages[currentStageIdx].title
        else -> "Bit-Perfect Direct Rail"
    }

    val panelBg = if (isDark) Color(0xFF11161D) else Color(0xFFEEF2F7)
    val gridColor = if (isDark) Color.White.copy(alpha = 0.055f) else Color.Black.copy(alpha = 0.06f)
    val busColor = if (isDark) Color(0xFF475569) else Color(0xFF94A3B8)
    val activeAccent = MaterialTheme.colorScheme.primary
    val bypassAccent = Color(0xFFF59E0B)
    val nodeSurface = if (isDark) Color(0xFF1B2430) else Color.White
    val activeStatusLabel = appString(R.string.dsp_status_active)
    val bypassedStatusLabel = appString(R.string.dsp_status_bypassed)
    val offStatusLabel = appString(R.string.dsp_status_off)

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
                            color = if (bypass) bypassAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Technical signal-chain diagram card (no ocean/sea visuals)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = panelBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Live tracking caption
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = (if (bypass) bypassAccent else activeAccent).copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = appResources.getString(R.string.dsp_signal_at_fmt, currentStageLabel),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (bypass) bypassAccent else activeAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(156.dp),
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .krillionCanvasSemantics("DSP frequency response"),
                            ) {
                                val w = size.width
                                val h = size.height

                                // Technical subtle grid
                                val gridStep = 24.dp.toPx()
                                var gx = gridStep
                                while (gx < w) {
                                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                                    gx += gridStep
                                }
                                var gy = gridStep
                                while (gy < h) {
                                    drawLine(gridColor, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                                    gy += gridStep
                                }

                                val busY = h * 0.60f
                                val bypassY = h * 0.24f
                                val xs = List(stages.size) { idx ->
                                    w * 0.085f + w * 0.83f * (idx.toFloat() / (stages.size - 1))
                                }

                                // Main DSP signal bus
                                drawLine(
                                    color = if (bypass) busColor.copy(alpha = 0.45f) else activeAccent.copy(alpha = 0.55f),
                                    start = Offset(xs.first(), busY),
                                    end = Offset(xs.last(), busY),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    pathEffect = if (bypass) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null,
                                )

                                // Bit-Perfect direct bypass rail above the DSP chain
                                if (bypass) {
                                    val bypassRail = Path().apply {
                                        moveTo(xs.first(), busY)
                                        lineTo(xs.first(), bypassY)
                                        lineTo(xs.last(), bypassY)
                                        lineTo(xs.last(), busY)
                                    }
                                    drawPath(
                                        path = bypassRail,
                                        color = bypassAccent,
                                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    )
                                }

                                // Directional segment chevrons along active path
                                if (!bypass) {
                                    for (i in 0 until xs.lastIndex) {
                                        val mx = (xs[i] + xs[i + 1]) * 0.5f
                                        drawPath(
                                            Path().apply {
                                                moveTo(mx - 4.dp.toPx(), busY - 4.dp.toPx())
                                                lineTo(mx + 2.dp.toPx(), busY)
                                                lineTo(mx - 4.dp.toPx(), busY + 4.dp.toPx())
                                            },
                                            color = activeAccent.copy(alpha = 0.72f),
                                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                        )
                                    }
                                }

                                // Draw 6 rectangular technical block nodes
                                val boxW = 40.dp.toPx()
                                val boxH = 28.dp.toPx()
                                stages.forEachIndexed { idx, st ->
                                    val cx = xs[idx]
                                    val isCurrent = idx == currentStageIdx
                                    val isSelected = idx == selectedIdx
                                    val borderColor = when {
                                        st.bypassed -> busColor.copy(alpha = 0.45f)
                                        isCurrent || isSelected -> activeAccent
                                        st.active -> activeAccent.copy(alpha = 0.70f)
                                        else -> busColor.copy(alpha = 0.65f)
                                    }
                                    if (isCurrent) {
                                        drawRoundRect(
                                            color = (if (bypass && (idx == 0 || idx == 5)) bypassAccent else activeAccent).copy(alpha = 0.22f),
                                            topLeft = Offset(cx - boxW / 2 - 4.dp.toPx(), busY - boxH / 2 - 4.dp.toPx()),
                                            size = Size(boxW + 8.dp.toPx(), boxH + 8.dp.toPx()),
                                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                        )
                                    }
                                    drawRoundRect(
                                        color = nodeSurface,
                                        topLeft = Offset(cx - boxW / 2, busY - boxH / 2),
                                        size = Size(boxW, boxH),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                    )
                                    drawRoundRect(
                                        color = borderColor,
                                        topLeft = Offset(cx - boxW / 2, busY - boxH / 2),
                                        size = Size(boxW, boxH),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                                        style = Stroke(width = if (isSelected || isCurrent) 2.2.dp.toPx() else 1.3.dp.toPx()),
                                    )
                                    // Status LED dot inside block top-right
                                    val ledColor = when {
                                        st.bypassed -> bypassAccent.copy(alpha = 0.6f)
                                        st.active -> Color(0xFF22C55E)
                                        else -> busColor.copy(alpha = 0.55f)
                                    }
                                    drawCircle(
                                        color = ledColor,
                                        radius = 2.6.dp.toPx(),
                                        center = Offset(cx + boxW / 2 - 6.dp.toPx(), busY - boxH / 2 + 6.dp.toPx()),
                                    )
                                }

                                // Single animated detailed Krillion shrimp marker showing exact audio position
                                val markerPos = if (bypass) {
                                    when {
                                        flowProgress < 0.14f -> {
                                            val lt = flowProgress / 0.14f
                                            Offset(xs.first(), busY + (bypassY - busY) * lt)
                                        }
                                        flowProgress > 0.86f -> {
                                            val lt = (flowProgress - 0.86f) / 0.14f
                                            Offset(xs.last(), bypassY + (busY - bypassY) * lt)
                                        }
                                        else -> {
                                            val lt = (flowProgress - 0.14f) / 0.72f
                                            Offset(xs.first() + (xs.last() - xs.first()) * lt, bypassY)
                                        }
                                    }
                                } else {
                                    Offset(xs.first() + (xs.last() - xs.first()) * flowProgress, busY - 28.dp.toPx())
                                }

                                drawDetailedShrimp(
                                    center = markerPos,
                                    scale = 0.52f,
                                    isDark = isDark,
                                    active = true,
                                )
                            }

                            // Crisp Compose labels aligned directly under the 6 technical blocks
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                                stages.forEachIndexed { idx, st ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { selectedIdx = idx }
                                            .padding(vertical = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = st.shortCode,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (idx == selectedIdx || idx == currentStageIdx) FontWeight.Bold else FontWeight.Medium,
                                            color = when {
                                                idx == currentStageIdx -> activeAccent
                                                idx == selectedIdx -> MaterialTheme.colorScheme.onSurface
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Detailed technical stage cards grouped on secondary background
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(stages) { idx, stage ->
                        val selected = idx == selectedIdx
                        val statusText = when {
                            stage.bypassed -> bypassedStatusLabel
                            stage.active -> activeStatusLabel
                            else -> offStatusLabel
                        }
                        val statusColor = when {
                            stage.bypassed -> bypassAccent
                            stage.active -> Color(0xFF22C55E)
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        KrillionBundledCard(
                            onClick = { selectedIdx = idx },
                            selected = selected,
                            accentStripeColor = when {
                                idx == currentStageIdx -> activeAccent
                                stage.bypassed -> bypassAccent
                                stage.active -> activeAccent
                                else -> null
                            },
                            contentPadding = PaddingValues(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${stage.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = statusColor.copy(alpha = 0.14f),
                                    ) {
                                        Text(
                                            text = statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    Text(
                                        text = stage.telemetry,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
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
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .krillionCanvasSemantics("Audio waveform visualizer"),
                    ) {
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
