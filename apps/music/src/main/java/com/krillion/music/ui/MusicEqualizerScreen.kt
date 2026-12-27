package com.krillion.music.ui

import android.Manifest
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.core.designsystem.components.KrillionGlideNavigationBar
import com.krillion.core.designsystem.components.krillionListPaddingWithDock
import com.krillion.core.designsystem.components.KrillionNavItem
import com.krillion.core.designsystem.components.KrillionSwitch
import androidx.compose.ui.graphics.TransformOrigin
import com.krillion.core.designsystem.components.KrillionSkeletonBox
import com.krillion.core.designsystem.components.KrillionOriginMenu
import com.krillion.core.designsystem.components.KrillionExpandableSearchFab
import com.krillion.core.designsystem.components.KrillionActionInputBar
import com.krillion.core.designsystem.components.KrillionActiveSearchChip
import com.krillion.core.designsystem.components.KrillionBackupSection
import com.krillion.core.designsystem.components.KrillionDefaultAppConfig
import com.krillion.core.designsystem.components.KrillionDirectNumberInput
import com.krillion.core.designsystem.components.KrillionDropdownSelector
import com.krillion.core.designsystem.components.KrillionEditableFilterBar
import com.krillion.core.designsystem.components.KrillionEmptyState
import com.krillion.core.designsystem.components.KrillionFloatingSearchFab
import com.krillion.core.designsystem.components.KrillionGridSortConfig
import com.krillion.core.designsystem.components.KrillionGridSortDialog
import com.krillion.core.designsystem.components.KrillionPermissionCard
import com.krillion.core.designsystem.components.KrillionSearchDialog
import com.krillion.core.designsystem.components.KrillionSectionHeader
import com.krillion.core.designsystem.components.KrillionSettingsScreen
import com.krillion.core.designsystem.components.KrillionSortOption
import com.krillion.core.designsystem.components.KrillionTokens
import com.krillion.core.designsystem.components.KrillionTopAppBar
import com.krillion.core.designsystem.components.KrillionValueStepper
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.music.data.AlbumArtLoader
import com.krillion.music.data.AudioPipelineInfo
import com.krillion.music.data.AudioTagWriter
import com.krillion.music.data.MusicLibraryLoader
import com.krillion.music.data.MusicRepository
import com.krillion.music.data.MusicBrainzMatch
import com.krillion.music.data.OnlineMetadataClient
import com.krillion.music.data.SubsonicClient
import com.krillion.music.dsp.AutoEqParser
import com.krillion.music.dsp.FirConvolver
import com.krillion.music.dsp.ReplayGainScanner
import com.krillion.music.model.AudioTrackItem
import com.krillion.music.model.EqPresetId
import com.krillion.music.model.LibraryBrowseMode
import com.krillion.music.model.LrcParser
import com.krillion.music.model.MusicDatabase
import com.krillion.music.model.MusicFilterEngine
import com.krillion.music.model.PlaylistCodec
import com.krillion.music.model.RepeatMode
import com.krillion.music.model.ReplayGainMode
import com.krillion.music.model.SmartPlaylistEngine
import com.krillion.music.model.SmartPlaylistKind
import com.krillion.music.model.TrackMetadataResolver
import com.krillion.music.model.TrackTagOverride
import com.krillion.music.nativeaudio.KrillionNativeAudio
import com.krillion.music.nativeaudio.UsbAudioDriver
import com.krillion.music.ui.OceanShrimpSpectrogram
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import com.krillion.music.*
@Composable
internal fun DspScreen(
    database: MusicDatabase,
    pipelineInfo: AudioPipelineInfo?,
    currentTrack: AudioTrackItem?,
    onSetHiResEnabled: (Boolean) -> Unit,
    onSetBitPerfect: (Boolean) -> Unit,
    onSetReplayGain: (Boolean) -> Unit,
    onSetReplayGainMode: (ReplayGainMode) -> Unit,
    onSetUniversalReplayGainDb: (Float) -> Unit,
    onSetLimiter: (Boolean) -> Unit,
    onSetCrossfeed: (Boolean) -> Unit,
    onSetDither: (Boolean) -> Unit,
    onSetIrEnabled: (Boolean) -> Unit,
    onSetDopEnabled: (Boolean) -> Unit,
    onScanReplayGain: (AudioTrackItem) -> Unit,
    onSetPreampDb: (Float) -> Unit,
    onSetBalance: (Float) -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPresetId) -> Unit,
    onSetBand10Db: (Int, Float) -> Unit,
    onClearAutoEq: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appResources = LocalAppResources.current
    val bandLabels = remember {
        listOf("31 Hz", "62 Hz", "125 Hz", "250 Hz", "500 Hz", "1 kHz", "2 kHz", "4 kHz", "8 kHz", "16 kHz")
    }
    var preampText by remember(database.preampDb) { mutableStateOf(String.format(Locale.US, "%.1f", database.preampDb)) }
    var balTextInput by remember(database.balance) { mutableStateOf(String.format(Locale.US, "%.0f", database.balance * 100f)) }
    var universalRgText by remember(database.universalReplayGainDb) { mutableStateOf(String.format(Locale.US, "%.1f", database.universalReplayGainDb)) }

    LazyColumn(modifier = modifier, contentPadding = krillionListPaddingWithDock(PaddingValues(16.dp)), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Seção 1 (Topo): ReplayGain em espaço horizontal dedicado + Pre-Amp e Balance abaixo
        item {
            KrillionSectionHeader(title = appString(R.string.section_dsp_top))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ReplayGain", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KrillionDropdownSelector(
                                items = ReplayGainMode.entries,
                                selectedItem = database.replayGainMode,
                                itemLabel = { m ->
                                    when (m) {
                                        ReplayGainMode.UNIVERSAL -> appString(R.string.rg_mode_universal)
                                        ReplayGainMode.TRACK -> appString(R.string.rg_mode_track)
                                        ReplayGainMode.ALBUM -> appString(R.string.rg_mode_album)
                                    }
                                },
                                onSelect = onSetReplayGainMode,
                                modifier = Modifier.weight(1f),
                            )
                            if (database.replayGainMode == ReplayGainMode.UNIVERSAL) {
                                KrillionDirectNumberInput(
                                    value = universalRgText,
                                    onValueChange = {
                                        universalRgText = it
                                        it.replace(',', '.').toFloatOrNull()?.let { v -> onSetUniversalReplayGainDb(v) }
                                    },
                                    label = "dB",
                                    allowDecimal = true,
                                    modifier = Modifier.width(120.dp),
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Pre-Amp", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            KrillionDirectNumberInput(
                                value = preampText,
                                onValueChange = {
                                    preampText = it
                                    it.replace(',', '.').toFloatOrNull()?.let { v -> onSetPreampDb(v) }
                                },
                                label = "dB",
                                allowDecimal = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Balance", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            KrillionDirectNumberInput(
                                value = balTextInput,
                                onValueChange = {
                                    balTextInput = it
                                    it.toFloatOrNull()?.let { pct -> onSetBalance((pct / 100f).coerceIn(-1f, 1f)) }
                                },
                                label = "%",
                                allowDecimal = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        // Seção 2: Equalizadores logo abaixo do topo
        item {
            KrillionSectionHeader(title = appString(R.string.section_dsp_eq))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(appString(R.string.eq_enable_label), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                KrillionSwitch(checked = database.eqEnabled, onCheckedChange = onSetEnabled)
            }
            if (database.parametricBands.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = appResources.getString(R.string.autoeq_active_fmt, database.autoEqName.ifBlank { "AutoEQ" }, database.parametricBands.size),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    TextButton(onClick = onClearAutoEq) { Text(appString(R.string.btn_clear_autoeq)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            KrillionDropdownSelector(
                items = EqPresetId.entries,
                selectedItem = database.eqPreset,
                itemLabel = { preset ->
                    val labelRes = when (preset) {
                        EqPresetId.FLAT -> R.string.preset_flat
                        EqPresetId.BASS_BOOST -> R.string.preset_bass
                        EqPresetId.VOCAL -> R.string.preset_vocal
                        EqPresetId.ROCK -> R.string.preset_rock
                        EqPresetId.ACOUSTIC -> R.string.preset_acoustic
                        EqPresetId.HARMAN -> R.string.preset_harman
                        EqPresetId.CUSTOM -> R.string.preset_custom
                    }
                    appString(labelRes)
                },
                onSelect = onSelectPreset,
                leadingIcon = Icons.Outlined.Equalizer,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until 5) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (col in 0..1) {
                            val idx = row * 2 + col
                            val valueDb = database.customEq10BandsDb.getOrElse(idx) { 0f }
                            KrillionValueStepper(
                                label = bandLabels[idx],
                                valueText = String.format(Locale.US, "%+.1f", valueDb),
                                isHighlighted = kotlin.math.abs(valueDb) > 0.05f,
                                onDecrement = { onSetBand10Db(idx, (valueDb - 0.5f).coerceIn(-12f, 12f)) },
                                onIncrement = { onSetBand10Db(idx, (valueDb + 0.5f).coerceIn(-12f, 12f)) },
                                onReset = { onSetBand10Db(idx, 0f) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Seção 3: Motor de Áudio, ReplayGain e Saída USB DAC
        item {
            val isDark = com.krillion.core.designsystem.theme.LocalKrillionIsDark.current
            var showOceanDspDialog by remember { mutableStateOf(false) }
            val tideActive = database.replayGainEnabled || kotlin.math.abs(database.preampDb) > 0.05f
            val shrimpEqActive = database.eqEnabled || database.irEnabled || database.parametricBands.isNotEmpty()
            val currentsActive = database.crossfeedEnabled || kotlin.math.abs(database.balance) > 0.02f
            val shellActive = database.limiterEnabled || database.ditherEnabled
            val activeCount = listOf(tideActive, shrimpEqActive, currentsActive, shellActive, database.bitPerfectUsbDac).count { it }

            KrillionSectionHeader(title = appString(R.string.section_dsp_engine))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(appString(R.string.signal_path_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (pipelineInfo != null) {
                        SignalPathBadge(info = pipelineInfo)
                    } else {
                        Text(appString(R.string.signal_path_idle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = { showOceanDspDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(44.dp)) {
                        drawCircle(color = androidx.compose.ui.graphics.Color(0xFF0A3D62))
                        drawArc(
                            color = androidx.compose.ui.graphics.Color(0xFF38BDF8),
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = true,
                        )
                        drawCircle(
                            color = if (isDark) androidx.compose.ui.graphics.Color(0xFFFF6D1A) else androidx.compose.ui.graphics.Color(0xFF5A5E66),
                            radius = size.minDimension * 0.22f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.52f, size.height * 0.50f),
                        )
                        drawCircle(
                            color = androidx.compose.ui.graphics.Color(0xFF14100E),
                            radius = size.minDimension * 0.055f,
                            center = androidx.compose.ui.geometry.Offset(size.width * 0.60f, size.height * 0.46f),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appString(R.string.btn_ocean_dsp_map),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = appResources.getString(R.string.btn_ocean_dsp_map_sub, activeCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (showOceanDspDialog) {
                OceanDspPipelineDialog(
                    database = database,
                    pipelineInfo = pipelineInfo,
                    onDismiss = { showOceanDspDialog = false },
                )
            }
            Spacer(Modifier.height(6.dp))
            SwitchSettingRow(appString(R.string.hires_enable_label), appString(R.string.hires_enable_sub), database.hiResEngineEnabled, onSetHiResEnabled)
            SwitchSettingRow(appString(R.string.bit_perfect_label), appString(R.string.bit_perfect_sub), database.bitPerfectUsbDac, onSetBitPerfect)
            SwitchSettingRow(appString(R.string.replaygain_label), appString(R.string.replaygain_sub), database.replayGainEnabled, onSetReplayGain)
            SwitchSettingRow(appString(R.string.limiter_label), appString(R.string.limiter_sub), database.limiterEnabled, onSetLimiter)
            SwitchSettingRow(appString(R.string.crossfeed_label), appString(R.string.crossfeed_sub), database.crossfeedEnabled, onSetCrossfeed)
            SwitchSettingRow(appString(R.string.dither_label), appString(R.string.dither_sub), database.ditherEnabled, onSetDither)
            SwitchSettingRow(
                title = appString(R.string.ir_label),
                subtitle = if (database.irTaps.isNotEmpty()) {
                    appResources.getString(R.string.ir_active_fmt, database.irName.ifBlank { "IR.wav" }, database.irTaps.size)
                } else {
                    appString(R.string.ir_sub_empty)
                },
                checked = database.irEnabled && database.irTaps.isNotEmpty(),
                onCheckedChange = onSetIrEnabled,
            )
            if (currentTrack != null) {
                OutlinedButton(
                    onClick = { onScanReplayGain(currentTrack) },
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                ) {
                    Text(appString(R.string.btn_scan_rg))
                }
            }
            val context = LocalContext.current
            var usbDacRefresh by remember { mutableStateOf(0) }
            val usbDacs = remember(usbDacRefresh) { UsbAudioDriver.findUsbAudioDacs(context) }
            Spacer(modifier = Modifier.height(6.dp))
            SwitchSettingRow(appString(R.string.dop_label), appString(R.string.dop_sub), database.dopOutputEnabled, onSetDopEnabled)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appResources.getString(R.string.native_audio_status_fmt, if (KrillionNativeAudio.isLoaded) "NDK OK" else "Fallback"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (usbDacs.isEmpty()) appString(R.string.usb_dac_none) else usbDacs.joinToString(", ") { it.productName },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { usbDacRefresh++ }) { Icon(Icons.Outlined.Refresh, contentDescription = appString(DesignR.string.krillion_cd_refresh)) }
                }
            }
        }
    }
}

@Composable
internal fun SignalPathBadge(info: AudioPipelineInfo) {
    val codec = info.mimeType.substringAfter('/').uppercase(Locale.US)
    val khz = String.format(Locale.US, "%.1f kHz", info.sampleRateHz / 1000f)
    val rgPart = info.replayGainDb?.let { String.format(Locale.US, " • RG %+.1f dB", it) }.orEmpty()
    val text = "${info.engineLabel} • $codec • $khz • ${info.bitDepth}-bit$rgPart"
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (info.bitPerfectActive) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (info.bitPerfectActive) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
internal fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        KrillionSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OceanDspPipelineDialog(
    database: MusicDatabase,
    pipelineInfo: AudioPipelineInfo?,
    onDismiss: () -> Unit,
) {
    val isDark = com.krillion.core.designsystem.theme.LocalKrillionIsDark.current
    val tideActive = database.replayGainEnabled || kotlin.math.abs(database.preampDb) > 0.05f
    val shrimpEqActive = database.eqEnabled || database.irEnabled || database.parametricBands.isNotEmpty()
    val currentsActive = database.crossfeedEnabled || kotlin.math.abs(database.balance) > 0.02f
    val shellActive = database.limiterEnabled || database.ditherEnabled
    val bypass = database.bitPerfectUsbDac

    val stages = listOf(
        Triple(appString(R.string.ocean_dsp_stage_source), pipelineInfo?.let { "${it.sampleRateHz / 1000} kHz • ${it.bitDepth}-bit" } ?: "PCM / DSD", true),
        Triple(appString(R.string.ocean_dsp_stage_tide), if (bypass) "Bypass" else "${database.replayGainMode.name} • ${String.format(Locale.US, "%+.1f dB", database.preampDb)}", !bypass && tideActive),
        Triple(appString(R.string.ocean_dsp_stage_shrimp_eq), if (bypass) "Bypass" else database.eqPreset.name, !bypass && shrimpEqActive),
        Triple(appString(R.string.ocean_dsp_stage_currents), if (bypass) "Bypass" else if (currentsActive) "Stereo Shaped" else "Neutral", !bypass && currentsActive),
        Triple(appString(R.string.ocean_dsp_stage_shell), if (bypass) "Bypass" else listOfNotNull("Limiter".takeIf { database.limiterEnabled }, "TPDF".takeIf { database.ditherEnabled }).joinToString(" + ").ifBlank { "Off" }, !bypass && shellActive),
        Triple(appString(R.string.ocean_dsp_stage_pearl), if (bypass) "Bit-Perfect USB" else if (database.dopOutputEnabled) "DoP Output" else "AudioTrack", true),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(appString(R.string.ocean_dsp_dialog_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp)),
                ) {
                    val w = size.width
                    val h = size.height
                    drawRect(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                androidx.compose.ui.graphics.Color(0xFF0A2E6E),
                                androidx.compose.ui.graphics.Color(0xFF041736),
                            ),
                        ),
                    )
                    val xs = List(stages.size) { idx -> (w * 0.10f) + (w * 0.80f) * (idx.toFloat() / (stages.size - 1).coerceAtLeast(1)) }
                    val midY = h * 0.54f

                    // Linha de corrente principal
                    drawLine(
                        color = if (bypass) androidx.compose.ui.graphics.Color(0x5594A3B8) else androidx.compose.ui.graphics.Color(0xFF38BDF8),
                        start = androidx.compose.ui.geometry.Offset(xs.first(), midY),
                        end = androidx.compose.ui.geometry.Offset(xs.last(), midY),
                        strokeWidth = 4.dp.toPx(),
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    )

                    // Arco dourado Bit-Perfect ignorando o DSP
                    if (bypass) {
                        val bypassPath = androidx.compose.ui.graphics.Path().apply {
                            moveTo(xs.first(), midY)
                            quadraticTo(w * 0.5f, h * 0.08f, xs.last(), midY)
                        }
                        drawPath(
                            path = bypassPath,
                            color = androidx.compose.ui.graphics.Color(0xFFFBBF24),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
                        )
                    }

                    // Nós marinhos (recife, maré, camarão EQ, correntes, náutilus, pérola)
                    stages.forEachIndexed { idx, (_, _, active) ->
                        val nodeColor = when {
                            idx == 2 && active -> if (isDark) androidx.compose.ui.graphics.Color(0xFFFF6D1A) else androidx.compose.ui.graphics.Color(0xFF5A5E66)
                            idx == 5 -> androidx.compose.ui.graphics.Color(0xFFFDE68A)
                            active -> androidx.compose.ui.graphics.Color(0xFF38BDF8)
                            else -> androidx.compose.ui.graphics.Color(0xFF475569)
                        }
                        val radius = if (idx == 0 || idx == 2 || idx == 5) 11.dp.toPx() else 8.dp.toPx()
                        drawCircle(color = nodeColor.copy(alpha = 0.28f), radius = radius * 1.45f, center = androidx.compose.ui.geometry.Offset(xs[idx], midY))
                        drawCircle(color = nodeColor, radius = radius, center = androidx.compose.ui.geometry.Offset(xs[idx], midY))
                        if (idx == 2) {
                            drawCircle(
                                color = androidx.compose.ui.graphics.Color(0xFF14100E),
                                radius = 2.dp.toPx(),
                                center = androidx.compose.ui.geometry.Offset(xs[idx] + 4.dp.toPx(), midY - 2.dp.toPx()),
                            )
                        }
                    }
                }
                if (bypass) {
                    Text(
                        text = appString(R.string.ocean_dsp_bitperfect_bypass),
                        style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color(0xFFFBBF24),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                stages.forEach { (name, detail, active) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(appString(DesignR.string.krillion_btn_close))
            }
        },
    )
}
