package com.krillion.reader.ui

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.reader.R
import kotlinx.coroutines.*

@Composable
internal fun ReadAloud(paragraphs: List<String>, close: () -> Unit) {
    val context = LocalContext.current
    val res = LocalAppResources.current
    val parts = remember(paragraphs) { paragraphs.flatMap { it.chunked(3000) }.filter(String::isNotBlank) }
    var initialized by remember { mutableStateOf<Int?>(null) }
    val speech = remember { TextToSpeech(context.applicationContext) { initialized = it } }
    var available by remember { mutableStateOf(false) }
    var speaking by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var word by remember { mutableStateOf("") }
    var index by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    fun play() {
        if (parts.isEmpty()) return
        speech.setSpeechRate(speed)
        speaking = speech.speak(parts[index], TextToSpeech.QUEUE_FLUSH, null, index.toString()) == TextToSpeech.SUCCESS
    }
    LaunchedEffect(initialized) {
        if (initialized != TextToSpeech.SUCCESS) return@LaunchedEffect
        val locale = res.configuration.locales[0]
        val voice = speech.voices.orEmpty().filter { !it.isNetworkConnectionRequired && it.locale.language == locale.language }
            .maxByOrNull { if (it.locale == locale) 1 else 0 }
        available = voice != null && speech.setVoice(voice) == TextToSpeech.SUCCESS
        speech.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = Unit
            override fun onError(id: String?) { scope.launch { speaking = false } }
            override fun onDone(id: String?) {
                scope.launch {
                    if (!speaking || id != index.toString()) return@launch
                    if (index < parts.lastIndex) { index++; play() }
                    else { speaking = false; index = 0 }
                }
            }
        })
    }
    DisposableEffect(speech) { onDispose { speech.stop(); speech.shutdown() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { speaking = false; speech.stop() }
    AlertDialog(onDismissRequest = close, title = { Text(appString(R.string.listen)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (available && parts.isNotEmpty()) {
                    Text("${index + 1}/${parts.size} · ${"%.1f".format(speed)}×")
                    Slider(speed, { speed = it }, valueRange = .5f..2f, steps = 14, enabled = !speaking)
                    Text(parts[index].take(150))
                    if (parts.size > 1) Slider(index.toFloat(), { index = it.toInt() }, valueRange = 0f..parts.lastIndex.toFloat(), enabled = !speaking)
                    Button({
                        if (speaking) { speaking = false; speech.stop() } else play()
                    }) { Text(appString(if (speaking) R.string.speech_stop else R.string.speech)) }
                } else if (initialized == null) LinearProgressIndicator() else Text(appString(R.string.speech_missing))
                OutlinedTextField(word, { word = it }, label = { Text(appString(R.string.speech_word)) })
                TextButton({
                    val lookup = Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")
                        .putExtra(Intent.EXTRA_PROCESS_TEXT, word).putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)
                    runCatching { context.startActivity(lookup) }.onFailure {
                        Toast.makeText(context, res.getString(R.string.speech_dictionary_missing), Toast.LENGTH_SHORT).show()
                    }
                }, enabled = word.isNotBlank()) { Text(appString(R.string.speech_lookup)) }
            }
        }, confirmButton = { TextButton(close) { Text(appString(android.R.string.ok)) } })
}

private fun stamp(ms: Int) = "%d:%02d:%02d".format(ms / 3600000, ms / 60000 % 60, ms / 1000 % 60)

@Composable
internal fun AudioLibrary() {
    val c = LocalContext.current
    val prefs = remember { c.getSharedPreferences("audio_history", 0) }
    var showing by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var current by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var files by remember { mutableStateOf(prefs.all.keys.sorted()) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val id = uri.toString()
            if (!prefs.contains(id)) prefs.edit().putInt(id, 0).apply()
            files = prefs.all.keys.sorted()
            current = id
        }
    }
    TextButton({ showing = true }, Modifier.padding(horizontal = 12.dp)) { Text(appString(R.string.audio_books)) }
    if (!showing) return
    val id = current
    if (id != null) {
        AudioPlayer(id, prefs.getInt(id, 0), { prefs.edit().putInt(id, it).apply() }) { current = null }
        return
    }
    AlertDialog(onDismissRequest = { showing = false }, title = { Text(appString(R.string.audio_books)) },
        text = {
            LazyColumn {
                items(files, key = { it }) { key ->
                    Column {
                        TextButton({ current = key }) { Text(Uri.parse(key).lastPathSegment?.substringAfterLast('/') ?: key) }
                        Text(appString(R.string.audio_position, stamp(prefs.getInt(key,0))))
                        TextButton({
                            prefs.edit().remove(key).apply()
                            files = prefs.all.keys.sorted()
                            runCatching { c.contentResolver.releasePersistableUriPermission(Uri.parse(key), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                        }) { Text(appString(R.string.audio_remove)) }
                    }
                }
            }
        }, confirmButton = { Button({ open.launch(arrayOf("audio/*")) }) { Text(appString(R.string.audio_add)) } },
        dismissButton = { TextButton({ showing = false }) { Text(appString(android.R.string.cancel)) } })
}

@Composable
private fun AudioPlayer(key: String, initial: Int, store: (Int) -> Unit, close: () -> Unit) {
    val c = LocalContext.current
    val player = remember(key) { MediaPlayer() }
    var duration by remember { mutableIntStateOf(0) }
    var position by remember { mutableIntStateOf(initial) }
    var playing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var timer by remember { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1f) }
    var drag by remember { mutableStateOf<Float?>(null) }
    fun pause() {
        if (playing) runCatching { player.pause() }
        playing = false
        if (duration > 0) store(position)
    }
    DisposableEffect(player) {
        player.setOnPreparedListener {
            duration = it.duration
            if (duration <= 0) error = true
            else it.seekTo(initial.coerceIn(0, duration))
        }
        player.setOnCompletionListener { playing = false; position = 0; it.seekTo(0); store(0) }
        player.setOnErrorListener { _, _, _ -> playing = false; error = true; true }
        runCatching { player.setDataSource(c, Uri.parse(key)); player.prepareAsync() }.onFailure { error = true }
        onDispose { pause(); player.release() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { pause() }
    LaunchedEffect(playing, timer) {
        if (!playing) return@LaunchedEffect
        val start = android.os.SystemClock.elapsedRealtime()
        var ticks = 0
        while (playing) {
            delay(500)
            if (!playing) break
            position = player.currentPosition
            if (++ticks % 20 == 0) store(position)
            if (timer > 0 && android.os.SystemClock.elapsedRealtime() - start >= timer * 60000L) pause()
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text(Uri.parse(key).lastPathSegment?.substringAfterLast('/') ?: key) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (error) Text(appString(R.string.audio_error))
                else if (duration == 0) LinearProgressIndicator()
                else {
                    Text(stamp(drag?.toInt() ?: position) + " / " + stamp(duration))
                    Slider(drag ?: position.toFloat(), { drag = it }, valueRange = 0f..duration.toFloat(),
                        onValueChangeFinished = {
                            position = drag?.toInt() ?: position
                            player.seekTo(position)
                            drag = null
                        })
                    Button({
                        if (playing) pause() else runCatching {
                            player.start()
                            player.playbackParams = player.playbackParams.setSpeed(speed)
                            playing = true
                        }.onFailure { error = true }
                    }) { Text(appString(if (playing) R.string.audio_pause else R.string.audio_play)) }
                    TextButton({
                        speed = if (speed >= 2f) .75f else speed + .25f
                        if (playing) runCatching { player.playbackParams = player.playbackParams.setSpeed(speed) }
                    }) { Text("$speed×") }
                    TextButton({ timer = if (timer == 60) 0 else timer + 15 }) {
                        Text(if (timer == 0) appString(R.string.audio_off) else appString(R.string.audio_sleep, timer))
                    }
                }
            }
        }, confirmButton = { TextButton(close) { Text(appString(android.R.string.ok)) } })
}
