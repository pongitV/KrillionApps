package com.krillion.phone.telecom

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.telecom.Call
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.common.KrillionSuiteThemeSync
import com.krillion.core.common.ThemePreferencesRepository
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.KrillionTheme
import com.krillion.phone.R
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Tela de chamada ativa/recebida exibida sobre a tela de bloqueio com gravação em tempo real
 * integrada ao Krillion Recorder.
 */
class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()

        val isDark = ThemePreferencesRepository.isDarkThemeSync(applicationContext)
        val appearance = KrillionSuiteThemeSync.loadCachedSync(applicationContext)
            .resolveForPackage(applicationContext.packageName)

        setContent {
            val callState by KrillionCallManager.uiState.collectAsStateWithLifecycle()
            val recState by KrillionCallRecorder.liveState.collectAsStateWithLifecycle()
            LaunchedEffect(callState) {
                val st = callState?.state
                if (callState == null || st == Call.STATE_DISCONNECTED) {
                    delay(350L)
                    finish()
                }
            }

            KrillionTheme(
                isDarkTheme = isDark,
                dynamicColor = false,
                suiteAppearance = appearance,
            ) {
                val active = callState
                if (active != null) {
                    InCallScreenContent(state = active, recState = recState)
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    )
                }
            }
        }
    }
}

@Composable
private fun InCallScreenContent(
    state: ActiveCallUiState,
    recState: CallRecordingLiveState,
) {
    val context = LocalContext.current
    var showKeypad by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableLongStateOf(0L) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            KrillionCallRecorder.startRecording(
                context = context,
                callerName = state.displayName,
                callerNumber = state.number,
            )
        } else {
            Toast.makeText(context, context.getString(R.string.call_rec_perm_denied), Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(state.state, state.connectedAtMillis) {
        if (state.state == Call.STATE_ACTIVE && state.connectedAtMillis > 0L) {
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - state.connectedAtMillis) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    val statusLabel = when (state.state) {
        Call.STATE_RINGING -> appString(R.string.call_status_incoming)
        Call.STATE_DIALING, Call.STATE_CONNECTING -> appString(R.string.call_status_calling)
        Call.STATE_HOLDING -> appString(R.string.call_status_holding)
        Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING -> appString(R.string.call_status_ended)
        Call.STATE_ACTIVE -> String.format(Locale.US, "%02d:%02d", elapsedSec / 60L, elapsedSec % 60L)
        else -> appString(R.string.call_status_calling)
    }

    fun toggleRecord() {
        if (recState.isRecording) {
            KrillionCallRecorder.stopAndAutoSave(context)
        } else {
            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                KrillionCallRecorder.startRecording(
                    context = context,
                    callerName = state.displayName,
                    callerNumber = state.number,
                )
            } else {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.size(90.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
            Text(
                text = state.displayName.ifBlank { state.number.ifBlank { appString(R.string.call_unknown_caller) } },
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (state.displayName.isNotBlank() && state.number.isNotBlank() && state.displayName != state.number) {
                Text(
                    text = state.number,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            if (recState.isRecording) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFDC2626).copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (recState.isPaused) Color(0xFFF59E0B) else Color(0xFFDC2626)),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "REC ${KrillionFormatters.formatDurationMs(recState.elapsedMs)}  ${recState.activeFormat.label}" +
                                    if (recState.chapters.isNotEmpty()) "  (${recState.chapters.size})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
                                val bars = recState.waveformBars
                                val count = 28
                                val step = size.width / count
                                val barW = (step * 0.55f).coerceAtLeast(2f)
                                val midY = size.height / 2f
                                for (i in 0 until count) {
                                    val idx = bars.size - count + i
                                    val amp = if (idx >= 0 && idx < bars.size) bars[idx] else 0.08f
                                    val h = (amp * size.height * 0.95f).coerceAtLeast(3f)
                                    drawRoundRect(
                                        color = Color(0xFFDC2626),
                                        topLeft = Offset(i * step, midY - h / 2f),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                                    )
                                }
                            }
                        }
                        IconButton(onClick = KrillionCallRecorder::togglePause, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = if (recState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = appString(R.string.call_btn_hold),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { KrillionCallRecorder.addBookmark(context) }, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.BookmarkAdd,
                                contentDescription = appString(R.string.call_btn_bookmark),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            } else {
                val infoMsg = recState.lastError ?: recState.lastSavedSummary
                if (!infoMsg.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (recState.lastError != null) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = infoMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (recState.lastError != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        if (showKeypad && state.state != Call.STATE_RINGING) {
            val rows = listOf(
                listOf('1', '2', '3'),
                listOf('4', '5', '6'),
                listOf('7', '8', '9'),
                listOf('*', '0', '#'),
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { ch ->
                            Surface(
                                onClick = { KrillionCallManager.playDtmf(ch) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ch.toString(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (state.state != Call.STATE_RINGING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallToggleButton(
                        icon = Icons.Rounded.MicOff,
                        label = appString(R.string.call_btn_mute),
                        active = state.isMuted,
                        onClick = KrillionCallManager::toggleMute,
                    )
                    CallToggleButton(
                        icon = Icons.Rounded.Dialpad,
                        label = appString(R.string.tab_keypad),
                        active = showKeypad,
                        onClick = { showKeypad = !showKeypad },
                    )
                    CallToggleButton(
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        label = appString(R.string.call_btn_speaker),
                        active = state.isSpeakerOn,
                        onClick = KrillionCallManager::toggleSpeaker,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallToggleButton(
                        icon = if (recState.isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                        label = appString(if (recState.isRecording) R.string.call_btn_rec_stop else R.string.call_btn_record),
                        active = recState.isRecording,
                        activeColor = Color(0xFFDC2626),
                        onClick = ::toggleRecord,
                    )
                    CallToggleButton(
                        icon = Icons.Rounded.Pause,
                        label = appString(R.string.call_btn_hold),
                        active = state.isOnHold,
                        onClick = KrillionCallManager::toggleHold,
                    )
                    CallToggleButton(
                        icon = Icons.Rounded.BookmarkAdd,
                        label = appString(R.string.call_btn_bookmark),
                        active = false,
                        enabled = recState.isRecording,
                        onClick = { KrillionCallRecorder.addBookmark(context) },
                    )
                }
            }

            if (state.state == Call.STATE_RINGING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallRoundActionButton(
                        icon = Icons.Rounded.CallEnd,
                        contentDescription = appString(R.string.call_btn_reject),
                        bgColor = Color(0xFFDC2626),
                        onClick = KrillionCallManager::reject,
                    )
                    CallRoundActionButton(
                        icon = Icons.Rounded.Call,
                        contentDescription = appString(R.string.call_btn_answer),
                        bgColor = Color(0xFF16A34A),
                        onClick = KrillionCallManager::answer,
                    )
                }
            } else {
                CallRoundActionButton(
                    icon = Icons.Rounded.CallEnd,
                    contentDescription = appString(R.string.call_btn_hangup),
                    bgColor = Color(0xFFDC2626),
                    onClick = KrillionCallManager::hangup,
                )
            }
        }
    }
}

@Composable
private fun CallToggleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.width(78.dp),
    ) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = when {
                !enabled -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
                active -> activeColor
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
            border = BorderStroke(
                1.dp,
                when {
                    !enabled -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    active -> activeColor
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
            ),
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = when {
                        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        active -> Color.White
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                active -> activeColor
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CallRoundActionButton(
    icon: ImageVector,
    contentDescription: String,
    bgColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        modifier = Modifier.size(72.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}
