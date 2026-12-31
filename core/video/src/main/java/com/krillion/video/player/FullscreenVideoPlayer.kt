package com.krillion.video.player

import com.krillion.core.designsystem.components.KrillionPlaybackSlider
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.krillion.core.common.KrillionFormatters
import com.krillion.core.designsystem.R as DesignR
import com.krillion.core.designsystem.locale.LocalAppResources
import com.krillion.core.designsystem.locale.appString
import com.krillion.core.video.R
import com.krillion.video.model.PipAspectHelper
import com.krillion.video.model.VideoLibraryItem
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun formatVideoDuration(ms: Long): String = KrillionFormatters.formatDurationMs(ms, includeHours = true)

/**
 * Player de vídeo em tela cheia compartilhado entre Krillion Video e Krillion Gallery:
 * Media3 ExoPlayer, gestos de busca/toque duplo, bloqueio de tela, velocidade, loop A-B,
 * Picture-in-Picture e acesso direto ao editor multipista.
 */
@OptIn(UnstableApi::class)
@Composable
fun FullscreenVideoPlayer(
    item: VideoLibraryItem,
    initialResumeMs: Long,
    initialSpeed: Float,
    onSaveResume: (Long) -> Unit,
    onUpdateDefaultSpeed: (Float) -> Unit,
    onOpenEditor: (VideoLibraryItem) -> Unit,
    onDismiss: () -> Unit,
    topBarExtraActions: (@Composable RowScope.() -> Unit)? = null,
) {
    val context = LocalContext.current
    val appResources = LocalAppResources.current

    var errorMessage by remember(item.uriString) { mutableStateOf<String?>(null) }
    var isPlaying by remember(item.uriString) { mutableStateOf(false) }
    var isLocked by remember(item.uriString) { mutableStateOf(false) }
    var showControls by remember(item.uriString) { mutableStateOf(true) }
    var showSpeedDialog by remember(item.uriString) { mutableStateOf(false) }
    var speed by remember(item.uriString) { mutableFloatStateOf(initialSpeed.coerceIn(0.25f, 4.0f)) }
    var videoWidth by remember(item.uriString) { mutableIntStateOf(item.width) }
    var videoHeight by remember(item.uriString) { mutableIntStateOf(item.height) }
    var hudText by remember(item.uriString) { mutableStateOf<String?>(null) }

    var posMs by remember(item.uriString) { mutableLongStateOf(initialResumeMs.coerceAtLeast(0L)) }
    var durMs by remember(item.uriString) { mutableLongStateOf(item.durationMs.coerceAtLeast(1L)) }
    var showLoop by remember(item.uriString) { mutableStateOf(false) }
    var abPointA by remember(item.uriString) { mutableStateOf<Long?>(null) }
    var abPointB by remember(item.uriString) { mutableStateOf<Long?>(null) }

    val exoPlayer = remember(item.uriString) {
        ExoPlayer.Builder(context.applicationContext)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun safeSeekTo(targetMs: Long) {
        val total = runCatching { exoPlayer.duration }.getOrDefault(C.TIME_UNSET)
        val upper = if (total > 0L && total != C.TIME_UNSET) total else durMs
        val clamped = targetMs.coerceIn(0L, upper.coerceAtLeast(1L))
        runCatching { exoPlayer.seekTo(clamped) }
        posMs = clamped
    }

    DisposableEffect(exoPlayer, item.uriString) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    val total = runCatching { exoPlayer.duration }.getOrDefault(C.TIME_UNSET)
                    if (total > 0L && total != C.TIME_UNSET) {
                        durMs = total
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidth = videoSize.width
                    videoHeight = videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isPlaying = false
                errorMessage = error.errorCodeName + (error.cause?.localizedMessage?.let { ": $it" } ?: "")
            }
        }
        exoPlayer.addListener(listener)
        runCatching {
            exoPlayer.setMediaItem(MediaItem.fromUri(Uri.parse(item.uriString)))
            if (initialResumeMs > 1000L) {
                exoPlayer.seekTo(initialResumeMs)
            }
            val safeSpeed = initialSpeed.coerceIn(0.25f, 4.0f)
            if (safeSpeed != 1.0f) {
                exoPlayer.playbackParameters = PlaybackParameters(safeSpeed)
            }
            exoPlayer.playWhenReady = true
            exoPlayer.prepare()
        }.onFailure { err ->
            errorMessage = err.localizedMessage ?: "Unable to open video"
        }

        onDispose {
            val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
            onSaveResume(savedPos)
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.release() }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
        onSaveResume(savedPos)
        if (context.findActivity()?.isInPictureInPictureMode != true) {
            runCatching { exoPlayer.pause() }
        }
    }

    LaunchedEffect(exoPlayer, isPlaying, showControls, isLocked, abPointA, abPointB) {
        while (true) {
            val current = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
            posMs = current
            val a = abPointA
            val b = abPointB
            if (a != null && b != null && b > a && current >= b) {
                safeSeekTo(a)
            }
            if (!isPlaying) break
            if (showControls && !isLocked) {
                withFrameNanos { }
            } else {
                delay(if (b != null) 40L else 250L)
            }
        }
    }

    BackHandler {
        val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
        onSaveResume(savedPos)
        runCatching { exoPlayer.pause() }
        onDismiss()
    }

    val accessibility = androidx.compose.ui.platform.LocalAccessibilityManager.current
    var touching by remember { mutableStateOf(false) }
    LaunchedEffect(isPlaying) {
        if (!isPlaying && context.findActivity()?.isInPictureInPictureMode != true) {
            showControls = true
        }
    }
    LaunchedEffect(isPlaying, showControls, showLoop, showSpeedDialog, touching, isLocked) {
        if (isPlaying && showControls && !touching && !showLoop && !showSpeedDialog && !isLocked) {
            delay(accessibility?.calculateRecommendedTimeoutMillis(
                originalTimeoutMillis = 4000L, containsIcons = true, containsText = true, containsControls = true,
            ) ?: 4000L)
            showControls = false
        }
    }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                touching = event.changes.any { it.pressed }
            }
        }
    }) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    keepScreenOn = true
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                    player = exoPlayer
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            },
            onRelease = { view ->
                view.player = null
            },
        )

        errorMessage?.let { err ->
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.85f),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(err, color = Color.White, textAlign = TextAlign.Center)
                    OutlinedButton(onClick = { onDismiss() }) {
                        Text(appString(DesignR.string.krillion_btn_close), color = Color.White)
                    }
                }
            }
        }

        // Camada de gestos: toque (controles), toque duplo (-10s/+10s) e arrasto horizontal (seek)
        var dragSeekAccumulatorMs by remember(item.uriString) { mutableLongStateOf(0L) }
        LaunchedEffect(hudText, dragSeekAccumulatorMs) {
            if (hudText != null && dragSeekAccumulatorMs == 0L) {
                delay(900L)
                hudText = null
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isLocked) {
                    detectTapGestures(
                        onTap = { showControls = !showControls },
                        onDoubleTap = { offset ->
                            if (isLocked) return@detectTapGestures
                            val deltaMs = if (offset.x < size.width / 2f) -10_000L else 10_000L
                            val current = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                            safeSeekTo(current + deltaMs)
                            hudText = appResources.getString(R.string.kv_gesture_seek_hud, (deltaMs / 1000L).toInt())
                        },
                    )
                }
                .pointerInput(isLocked, durMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragSeekAccumulatorMs = 0L },
                        onDragEnd = {
                            if (!isLocked && abs(dragSeekAccumulatorMs) >= 1000L) {
                                val current = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                                safeSeekTo(current + dragSeekAccumulatorMs)
                            }
                            dragSeekAccumulatorMs = 0L
                            hudText = null
                        },
                        onDragCancel = {
                            dragSeekAccumulatorMs = 0L
                            hudText = null
                        },
                    ) { change, dragAmount ->
                        if (isLocked) return@detectHorizontalDragGestures
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        dragSeekAccumulatorMs += ((dragAmount / w) * 60_000f).toLong()
                        hudText = appResources.getString(R.string.kv_gesture_seek_hud, (dragSeekAccumulatorMs / 1000L).toInt())
                    }
                },
        )

        hudText?.let { hud ->
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(14.dp),
                color = Color.Black.copy(alpha = 0.72f),
            ) {
                Text(
                    hud,
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }

        if (showControls) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 0.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    item.title,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!isLocked && topBarExtraActions != null) {
                    topBarExtraActions()
                }
                IconButton(onClick = { isLocked = !isLocked }) {
                    Icon(
                        imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = appString(if (isLocked) R.string.kv_btn_unlock_screen else R.string.kv_btn_lock_screen),
                        tint = Color.White,
                    )
                }
                if (!isLocked) {
                    TextButton(
                        onClick = {
                            val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                            onSaveResume(savedPos)
                            runCatching { exoPlayer.pause() }
                            onDismiss()
                        },
                    ) {
                        Text(appString(DesignR.string.krillion_btn_close), color = Color.White)
                    }
                }
            }

            if (!isLocked) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.76f))
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp),
                ) {
                    val actions: @Composable RowScope.() -> Unit = {
                        TextButton(
                            onClick = { showLoop = !showLoop },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(
                                "A–B",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (showLoop || abPointA != null) MaterialTheme.colorScheme.primary else Color.White,
                            )
                        }
                        TextButton(
                            onClick = { showSpeedDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                        ) {
                            Text(
                                text = "${String.format(Locale.US, "%.2g", speed)}x",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                val savedPos = runCatching { exoPlayer.currentPosition.coerceAtLeast(0L) }.getOrDefault(posMs)
                                onSaveResume(savedPos)
                                runCatching { exoPlayer.pause() }
                                onOpenEditor(item.copy(durationMs = durMs, width = videoWidth, height = videoHeight))
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Edit, appString(R.string.kv_btn_edit_video), Modifier.size(18.dp), tint = Color.White)
                        }
                        TextButton(
                            onClick = {
                                val act = context.findActivity() ?: return@TextButton
                                showControls = false
                                val (w, h) = PipAspectHelper.clampPipAspectRatio(videoWidth, videoHeight)
                                val params = android.app.PictureInPictureParams.Builder()
                                    .setAspectRatio(android.util.Rational(w, h))
                                    .build()
                                runCatching { act.enterPictureInPictureMode(params) }
                            },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                        ) {
                            Text(
                                text = appString(R.string.kv_btn_pip),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val wide = maxWidth >= 560.dp
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        runCatching {
                                            if (exoPlayer.isPlaying) {
                                                exoPlayer.pause()
                                            } else {
                                                if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                                    exoPlayer.seekTo(0L)
                                                }
                                                exoPlayer.play()
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = appString(if (isPlaying) R.string.kv_pause else R.string.kv_play),
                                        modifier = Modifier.size(22.dp),
                                        tint = Color.White,
                                    )
                                }
                                PlaybackProgress(
                                    position = { posMs },
                                    duration = durMs,
                                    onSeek = { safeSeekTo(it) },
                                    modifier = Modifier.weight(1f),
                                )
                                if (wide) Row(Modifier.width(212.dp), content = actions)
                            }
                            if (!wide) Row(Modifier.fillMaxWidth(), content = actions)
                        }
                    }
                    if (showLoop) {
                        val pointA = abPointA
                        val pointB = abPointB
                        val abStatus = when {
                            pointA != null && pointB != null -> appString(
                                R.string.kv_ab_loop_active_fmt,
                                formatVideoDuration(pointA),
                                formatVideoDuration(pointB),
                                formatVideoDuration((pointB - pointA).coerceAtLeast(0L)),
                            )
                            pointA != null -> appString(R.string.kv_ab_loop_waiting_b, formatVideoDuration(pointA))
                            else -> appString(R.string.kv_ab_loop_off)
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(
                                1.dp,
                                if (abPointA != null && abPointB != null) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.18f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = appString(R.string.kv_ab_loop_title),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = abStatus,
                                        color = if (abPointA != null && abPointB != null) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.78f),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                val safeDur = durMs.coerceAtLeast(1L).toFloat()
                                val startFrac = ((abPointA ?: 0L).toFloat() / safeDur).coerceIn(0f, 1f)
                                val endFrac = ((abPointB ?: abPointA ?: 0L).toFloat() / safeDur).coerceIn(startFrac, 1f)
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White.copy(alpha = 0.18f)),
                                ) {
                                    if (abPointA != null) {
                                        val barW = maxWidth * (endFrac - startFrac).coerceAtLeast(0.02f)
                                        Box(
                                            modifier = Modifier
                                                .padding(start = maxWidth * startFrac)
                                                .width(barW)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(MaterialTheme.colorScheme.primary),
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val nextA = posMs
                                            abPointA = nextA
                                            val curB = abPointB
                                            if (curB != null && curB <= nextA) abPointB = null
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = abPointA?.let { "A: ${formatVideoDuration(it)}" } ?: appString(R.string.kv_ab_loop_set_a),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (abPointA == null) {
                                                abPointA = 0L
                                            }
                                            val aVal = abPointA ?: 0L
                                            abPointB = posMs.coerceAtLeast(aVal + 500L).coerceAtMost(durMs)
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = abPointB?.let { "B: ${formatVideoDuration(it)}" } ?: appString(R.string.kv_ab_loop_set_b),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { abPointA = null; abPointB = null },
                                        enabled = abPointA != null || abPointB != null,
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = appString(R.string.kv_ab_loop_clear),
                                            color = if (abPointA != null || abPointB != null) Color.White else Color.White.copy(alpha = 0.4f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        var speedInput by remember(item.uriString) { mutableStateOf(String.format(Locale.US, "%.2f", speed)) }
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text(appString(R.string.kv_dialog_speed_title)) },
            text = {
                OutlinedTextField(
                    value = speedInput,
                    onValueChange = { speedInput = it },
                    label = { Text(appString(R.string.kv_dialog_speed_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = (speedInput.replace(',', '.').toFloatOrNull() ?: speed).coerceIn(0.25f, 4.0f)
                        speed = parsed
                        onUpdateDefaultSpeed(parsed)
                        runCatching { exoPlayer.playbackParameters = PlaybackParameters(parsed) }
                        showSpeedDialog = false
                    },
                ) {
                    Text(appString(R.string.kv_btn_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text(appString(DesignR.string.krillion_btn_cancel))
                }
            },
        )
    }
}

@Composable
private fun PlaybackProgress(
    position: () -> Long,
    duration: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier,
) {
    var preview by remember { mutableStateOf<Long?>(null) }
    val seconds by remember(position, duration) {
        derivedStateOf { (preview ?: position()) / 1000L }
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        KrillionPlaybackSlider(
            positionMs = position(),
            durationMs = duration,
            onSeek = onSeek,
            modifier = Modifier.weight(1f),
            onPreview = { preview = it },
        )
        Text(
            remember(seconds, duration) { "${formatVideoDuration(seconds * 1000)} / ${formatVideoDuration(duration)}" },
            modifier = Modifier.padding(horizontal = 4.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}
