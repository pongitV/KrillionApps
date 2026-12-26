package com.krillion.phone.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveCallUiState(
    val number: String = "",
    val displayName: String = "",
    val state: Int = Call.STATE_NEW,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val isOnHold: Boolean = false,
    val connectedAtMillis: Long = 0L,
)

/**
 * Gerenciador em memória da chamada ativa vinculada ao [KrillionInCallService].
 */
object KrillionCallManager {
    private var service: InCallService? = null
    private var activeCall: Call? = null

    private val _uiState = MutableStateFlow<ActiveCallUiState?>(null)
    val uiState: StateFlow<ActiveCallUiState?> = _uiState.asStateFlow()

    private val callback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (call != activeCall) return
            publishState(call, state)
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            if (call != activeCall) return
            publishState(call, readCallState(call))
        }
    }

    fun attachService(inCallService: InCallService) {
        service = inCallService
    }

    fun detachService(inCallService: InCallService) {
        if (service === inCallService) {
            service = null
        }
    }

    fun onCallAdded(call: Call) {
        activeCall?.unregisterCallback(callback)
        activeCall = call
        call.registerCallback(callback)
        publishState(call, readCallState(call))
    }

    fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        if (activeCall == call) {
            activeCall = null
            _uiState.value = null
        }
    }

    fun onAudioStateChanged(audioState: CallAudioState) {
        val current = _uiState.value ?: return
        _uiState.value = current.copy(
            isMuted = audioState.isMuted,
            isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER,
        )
    }

    fun answer() {
        activeCall?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun reject() {
        activeCall?.reject(false, null)
    }

    fun hangup() {
        activeCall?.disconnect()
    }

    fun toggleHold() {
        val call = activeCall ?: return
        if (readCallState(call) == Call.STATE_HOLDING) {
            call.unhold()
        } else {
            call.hold()
        }
    }

    fun toggleMute() {
        val currentMuted = _uiState.value?.isMuted ?: false
        service?.setMuted(!currentMuted)
    }

    fun toggleSpeaker() {
        val currentSpeaker = _uiState.value?.isSpeakerOn ?: false
        val targetRoute = if (currentSpeaker) {
            CallAudioState.ROUTE_WIRED_OR_EARPIECE
        } else {
            CallAudioState.ROUTE_SPEAKER
        }
        @Suppress("DEPRECATION")
        service?.setAudioRoute(targetRoute)
    }

    fun playDtmf(digit: Char) {
        val call = activeCall ?: return
        runCatching {
            call.playDtmfTone(digit)
            call.stopDtmfTone()
        }
    }

    private fun readCallState(call: Call): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details.state
        } else {
            @Suppress("DEPRECATION")
            call.state
        }
    }

    private fun publishState(call: Call, state: Int) {
        val number = call.details.handle?.schemeSpecificPart.orEmpty()
        val displayName = call.details.callerDisplayName.orEmpty().ifBlank { number }
        val prev = _uiState.value
        val connectedAt = when {
            state == Call.STATE_ACTIVE && (prev?.connectedAtMillis ?: 0L) > 0L -> prev?.connectedAtMillis ?: 0L
            state == Call.STATE_ACTIVE -> System.currentTimeMillis()
            else -> prev?.connectedAtMillis ?: 0L
        }
        _uiState.value = ActiveCallUiState(
            number = number,
            displayName = displayName,
            state = state,
            isMuted = prev?.isMuted ?: false,
            isSpeakerOn = prev?.isSpeakerOn ?: false,
            isOnHold = state == Call.STATE_HOLDING,
            connectedAtMillis = connectedAt,
        )
    }
}
