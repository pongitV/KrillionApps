package com.krillion.phone.telecom

import android.os.Bundle
import android.telecom.Call
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.core.common.KrillionSuiteThemeSync
import com.krillion.core.common.ThemePreferencesRepository
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.designsystem.theme.KrillionTheme
import com.krillion.phone.R
import kotlinx.coroutines.delay

/**
 * Tela de chamada ativa/recebida exibida sobre a tela de bloqueio quando o Krillion Phone é o discador padrão.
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
                    InCallScreenContent(state = active)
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
private fun InCallScreenContent(state: ActiveCallUiState) {
    var showKeypad by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableLongStateOf(0L) }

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
        Call.STATE_ACTIVE -> String.format("%02d:%02d", elapsedSec / 60L, elapsedSec % 60L)
        else -> appString(R.string.call_status_calling)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.size(96.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp),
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
                                    .height(52.dp),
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
            verticalArrangement = Arrangement.spacedBy(24.dp),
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
                    CallToggleButton(
                        icon = Icons.Rounded.Pause,
                        label = appString(R.string.call_btn_hold),
                        active = state.isOnHold,
                        onClick = KrillionCallManager::toggleHold,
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
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
