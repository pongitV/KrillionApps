package com.krillion.recorder.ui

import android.content.Intent
import android.media.AudioFormat
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.krillion.core.designsystem.locale.appString
import com.krillion.recorder.R
import com.krillion.recorder.model.RecordingEntry
import java.io.File
import kotlinx.coroutines.*

@androidx.annotation.RequiresApi(33)
@Composable
internal fun TranscriptDialog(file: File, entry: RecordingEntry, close: () -> Unit) {
    val context = LocalContext.current
    var started by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    val available = remember { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }
    val scope = rememberCoroutineScope()
    if (started && !done) DisposableEffect(file) {
        var client: SpeechRecognizer? = null
        var pipe: Array<ParcelFileDescriptor>? = null
        var task: Job? = null
        val timer = scope.launch {
            delay(entry.durationMs.coerceAtLeast(0) + 60000)
            failed = true
            done = true
        }
        runCatching {
            val recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            client = recognizer
            val fds = ParcelFileDescriptor.createPipe()
            pipe = fds
            recognizer.setRecognitionListener(object : RecognitionListener {
                private fun append(data: Bundle?) {
                    val result = data?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!result.isNullOrBlank()) text = (text + "\n" + result).trim()
                }
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(partialResults: Bundle?) = Unit
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
                override fun onError(error: Int) { failed = true; done = true }
                override fun onSegmentResults(segmentResults: Bundle) = append(segmentResults)
                override fun onEndOfSegmentedSession() { done = true }
                override fun onResults(results: Bundle?) { if (text.isEmpty()) append(results); done = true }
            })
            val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, fds[0])
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, entry.sampleRateHz)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                .putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
            recognizer.startListening(request)
            task = scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        ParcelFileDescriptor.AutoCloseOutputStream(fds[1]).use { output ->
                            file.inputStream().use { input ->
                                check(input.skip(44) == 44L)
                                input.copyTo(output)
                            }
                        }
                    }
                } catch (e: java.io.IOException) {
                    if (isActive) { failed = true; done = true }
                }
            }
        }.onFailure { failed = true; done = true }
        onDispose {
            timer.cancel()
            task?.cancel()
            client?.destroy()
            pipe?.forEach { runCatching { it.close() } }
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text(appString(R.string.transcribe)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!available || failed || done && text.isBlank()) Text(appString(R.string.speech_error))
                else if (!started) Text(appString(R.string.speech_info))
                else if (!done) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (text.isNotBlank()) SelectionContainer { Text(text) }
            }
        },
        confirmButton = {
            if (!started && available) Button({ started = true }) { Text(appString(R.string.transcribe)) }
            else if (text.isNotBlank()) TextButton({
                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, text).putExtra(Intent.EXTRA_SUBJECT, entry.title)
                runCatching { context.startActivity(Intent.createChooser(send, null)) }
            }) { Text(appString(R.string.btn_share)) }
        },
        dismissButton = { TextButton(close) { Text(appString(android.R.string.cancel)) } })
}
