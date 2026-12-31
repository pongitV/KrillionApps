package com.krillion.video.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.krillion.video.model.EditorColorPreset
import com.krillion.video.model.EditorMediaOverlayLayer
import com.krillion.video.model.EditorProject
import com.krillion.video.model.EditorTextLayer
import com.krillion.video.model.MediaOverlayType
import com.krillion.video.model.VideoEditorTimelineEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Processador de áudio PCM 16-bit para aplicar ganho de volume por clipe/faixa na exportação.
 */
@OptIn(UnstableApi::class)
private class VolumeAudioProcessor(
    private val gain: Float,
) : BaseAudioProcessor() {
    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return if (abs(gain - 1.0f) < 0.01f) AudioProcessor.AudioFormat.NOT_SET else inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        val out = replaceOutputBuffer(remaining)
        while (inputBuffer.remaining() >= 2) {
            val sample = inputBuffer.short.toInt()
            val scaled = (sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out.putShort(scaled.toShort())
        }
        if (inputBuffer.hasRemaining()) {
            out.put(inputBuffer)
        }
        out.flip()
    }
}

/**
 * Overlay composto reutilizável que desenha camadas de imagem, vídeo (PiP) e texto com tempo A-B na exportação MP4.
 */
@OptIn(UnstableApi::class)
private class TimedCompositeBitmapOverlay(
    private val context: Context?,
    private val mediaLayers: List<EditorMediaOverlayLayer>,
    private val textLayers: List<EditorTextLayer>,
    private val canvasW: Int = 1280,
    private val canvasH: Int = 720,
) : BitmapOverlay() {
    private val bitmap: Bitmap = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
    private val canvas: Canvas = Canvas(bitmap)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(175, 0, 0, 0)
    }

    private val imageCache: Map<String, Bitmap> = buildMap {
        val ctx = context ?: return@buildMap
        mediaLayers.filter { it.type == MediaOverlayType.IMAGE }.forEach { layer ->
            decodeSampledBitmap(ctx, Uri.parse(layer.uriString), 1024)?.let { put(layer.id, it) }
        }
    }

    private val videoRetrievers: Map<String, MediaMetadataRetriever> = buildMap {
        val ctx = context ?: return@buildMap
        mediaLayers.filter { it.type == MediaOverlayType.VIDEO }.forEach { layer ->
            runCatching {
                MediaMetadataRetriever().apply { setDataSource(ctx, Uri.parse(layer.uriString)) }
            }.getOrNull()?.let { put(layer.id, it) }
        }
    }

    private val lastVideoFrameBucket = mutableMapOf<String, Long>()
    private val lastVideoFrameBitmap = mutableMapOf<String, Bitmap>()

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val nowMs = presentationTimeUs / 1000L

        val activeMedia = VideoEditorTimelineEngine.activeMediaLayers(mediaLayers, nowMs)
        for (layer in activeMedia) {
            val drawBmp = when (layer.type) {
                MediaOverlayType.IMAGE -> imageCache[layer.id]
                MediaOverlayType.VIDEO -> resolveVideoFrame(layer, nowMs)
            } ?: continue
            drawOverlayBitmap(drawBmp, layer)
        }

        val activeText = VideoEditorTimelineEngine.activeTextLayers(textLayers, nowMs)
        for (layer in activeText) {
            if (layer.text.isBlank()) continue
            textPaint.color = layer.colorArgb.toInt()
            textPaint.textSize = (layer.fontSizeSp * 2.2f).coerceIn(24f, 160f)
            textPaint.typeface = if (layer.bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            val cx = layer.posX.coerceIn(0.05f, 0.95f) * canvasW
            val cy = layer.posY.coerceIn(0.05f, 0.95f) * canvasH
            val lines = layer.text.split('\n')
            val lineHeight = textPaint.fontSpacing
            val totalHeight = lineHeight * lines.size
            val maxWidth = lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f
            val topY = cy - (totalHeight / 2f)

            if (layer.hasBackground) {
                val padX = 24f
                val padY = 12f
                val rect = RectF(
                    cx - (maxWidth / 2f) - padX,
                    topY - padY,
                    cx + (maxWidth / 2f) + padX,
                    topY + totalHeight + padY,
                )
                canvas.drawRoundRect(rect, 18f, 18f, bgPaint)
            }

            var baseline = topY - textPaint.fontMetrics.ascent
            for (line in lines) {
                canvas.drawText(line, cx, baseline, textPaint)
                baseline += lineHeight
            }
        }
        return bitmap
    }

    private fun resolveVideoFrame(layer: EditorMediaOverlayLayer, nowMs: Long): Bitmap? {
        val retriever = videoRetrievers[layer.id] ?: return null
        val localMs = (layer.sourceTrimStartMs + (nowMs - layer.startMs)).coerceAtLeast(0L)
        val bucket = localMs / 33L
        if (lastVideoFrameBucket[layer.id] == bucket) {
            return lastVideoFrameBitmap[layer.id]
        }
        val frame = runCatching {
            retriever.getFrameAtTime(localMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }.getOrNull() ?: lastVideoFrameBitmap[layer.id]
        if (frame != null) {
            val prev = lastVideoFrameBitmap.put(layer.id, frame)
            if (prev != null && prev !== frame && !prev.isRecycled) {
                prev.recycle()
            }
            lastVideoFrameBucket[layer.id] = bucket
        }
        return frame
    }

    private fun drawOverlayBitmap(src: Bitmap, layer: EditorMediaOverlayLayer) {
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return
        val targetW = (canvasW * layer.scale.coerceIn(0.1f, 1.0f))
        val aspect = src.height.toFloat() / src.width.toFloat()
        val targetH = targetW * aspect
        val cx = layer.posX.coerceIn(0.05f, 0.95f) * canvasW
        val cy = layer.posY.coerceIn(0.05f, 0.95f) * canvasH
        val dest = RectF(
            cx - targetW / 2f,
            cy - targetH / 2f,
            cx + targetW / 2f,
            cy + targetH / 2f,
        )
        bitmapPaint.alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).toInt()
        canvas.drawBitmap(src, null, dest, bitmapPaint)
    }

    override fun release() {
        super.release()
        imageCache.values.forEach { if (!it.isRecycled) it.recycle() }
        lastVideoFrameBitmap.values.forEach { if (!it.isRecycled) it.recycle() }
        lastVideoFrameBitmap.clear()
        videoRetrievers.values.forEach { runCatching { it.release() } }
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }

    private fun decodeSampledBitmap(ctx: Context, uri: Uri, maxDim: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()
}

/**
 * Motor real de exportação de vídeo MP4 via AndroidX Media3 Transformer com camadas A-B.
 */
@OptIn(UnstableApi::class)
object VideoExportEngine {
    fun buildVideoEffects(project: EditorProject, context: Context? = null): List<Effect> = buildList {
        when (project.colorPreset) {
            EditorColorPreset.NONE -> Unit
            EditorColorPreset.VIVID -> {
                add(Contrast(0.18f))
                add(HslAdjustment.Builder().adjustSaturation(35f).build())
            }
            EditorColorPreset.WARM -> {
                add(RgbAdjustment.Builder().setRedScale(1.14f).setBlueScale(0.86f).build())
            }
            EditorColorPreset.COOL -> {
                add(RgbAdjustment.Builder().setRedScale(0.88f).setBlueScale(1.14f).build())
            }
            EditorColorPreset.BW -> {
                add(RgbFilter.createGrayscaleFilter())
            }
            EditorColorPreset.VINTAGE -> {
                add(Contrast(-0.08f))
                add(HslAdjustment.Builder().adjustSaturation(-35f).build())
                add(RgbAdjustment.Builder().setRedScale(1.12f).setGreenScale(1.04f).setBlueScale(0.84f).build())
            }
            EditorColorPreset.CINEMA -> {
                add(Contrast(0.22f))
                add(HslAdjustment.Builder().adjustSaturation(-12f).build())
                add(RgbAdjustment.Builder().setRedScale(0.95f).setGreenScale(1.02f).setBlueScale(1.08f).build())
            }
            EditorColorPreset.INVERT -> {
                add(RgbFilter.createInvertedFilter())
            }
        }

        if (abs(project.brightness) > 0.005f) {
            add(Brightness(project.brightness.coerceIn(-0.5f, 0.5f)))
        }
        if (abs(project.contrast) > 0.005f) {
            add(Contrast(project.contrast.coerceIn(-0.5f, 0.5f)))
        }
        if (abs(project.saturation) > 0.5f || abs(project.hue) > 0.5f) {
            add(
                HslAdjustment.Builder()
                    .adjustSaturation(project.saturation.coerceIn(-100f, 100f))
                    .adjustHue(project.hue.coerceIn(-180f, 180f))
                    .build(),
            )
        }

        if (project.rotationDegrees % 360 != 0 || project.flipHorizontal || project.flipVertical) {
            val sx = if (project.flipHorizontal) -1f else 1f
            val sy = if (project.flipVertical) -1f else 1f
            add(
                ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees((360 - (project.rotationDegrees % 360)) % 360f)
                    .setScale(sx, sy)
                    .build(),
            )
        }

        project.aspectRatio.ratioFloat?.let { ratio ->
            add(Presentation.createForAspectRatio(ratio, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP))
        }

        project.exportResolution.targetHeight?.let { h ->
            add(Presentation.createForHeight(h))
        }

        if (project.textLayers.isNotEmpty() || project.mediaLayers.isNotEmpty()) {
            add(OverlayEffect(listOf(TimedCompositeBitmapOverlay(context, project.mediaLayers, project.textLayers))))
        }
    }

    suspend fun exportProject(
        context: Context,
        project: EditorProject,
        onProgress: (Float) -> Unit,
        onCancelHandle: (() -> Unit) -> Unit,
    ): Result<Uri> {
        val appContext = context.applicationContext
        val exportDir = File(appContext.cacheDir, "video_exports").apply { mkdirs() }
        val fileName = "krillion_edit_${System.currentTimeMillis()}.mp4"
        val tempFile = File(exportDir, fileName)

        return try {
            withContext(Dispatchers.Main) {
                val baseEffects = buildVideoEffects(project, appContext)
                val videoItems = project.clips.map { clip ->
                    val mediaItem = MediaItem.Builder()
                        .setUri(Uri.parse(clip.uriString))
                        .setClippingConfiguration(
                            MediaItem.ClippingConfiguration.Builder()
                                .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                                .setEndPositionMs(clip.trimEndMs.coerceAtLeast(clip.trimStartMs + 250L))
                                .build(),
                        )
                        .build()

                    val safeSpeed = clip.speed.coerceIn(0.25f, 4.0f)
                    val clipVolume = (clip.volume * project.masterVolume).coerceIn(0f, 2f)
                    val audioProcessors = buildList<AudioProcessor> {
                        if (abs(safeSpeed - 1.0f) > 0.01f) {
                            add(SonicAudioProcessor().apply { setSpeed(safeSpeed) })
                        }
                        if (abs(clipVolume - 1.0f) > 0.01f) {
                            add(VolumeAudioProcessor(clipVolume))
                        }
                    }
                    val videoEffects = buildList<Effect> {
                        if (abs(safeSpeed - 1.0f) > 0.01f) {
                            add(SpeedChangeEffect(safeSpeed))
                        }
                        addAll(baseEffects)
                    }
                    EditedMediaItem.Builder(mediaItem)
                        .setEffects(Effects(audioProcessors, videoEffects))
                        .setRemoveAudio(project.muteAllAudio || clip.muted || clipVolume <= 0.001f)
                        .build()
                }

                val sequences = mutableListOf(EditedMediaItemSequence.Builder(videoItems).build())
                val totalMs = VideoEditorTimelineEngine.totalDurationMs(project.clips).coerceAtLeast(1000L)

                if (!project.muteAllAudio) {
                    project.audioTracks
                        .filter { !it.muted && it.volume > 0.001f }
                        .forEach { track ->
                            val startMs = track.startMs.coerceIn(0L, totalMs)
                            val endMs = track.effectiveEndMs(totalMs)
                            val activeLenMs = (endMs - startMs).coerceAtLeast(250L)
                            val clipStart = track.sourceStartMs.coerceAtLeast(0L)
                            val maxSrcEnd = if (track.durationMs > 0L) {
                                minOf(clipStart + activeLenMs, track.durationMs)
                            } else {
                                clipStart + activeLenMs
                            }
                            if (maxSrcEnd <= clipStart + 50L) return@forEach

                            val mediaItem = MediaItem.Builder()
                                .setUri(Uri.parse(track.uriString))
                                .setClippingConfiguration(
                                    MediaItem.ClippingConfiguration.Builder()
                                        .setStartPositionMs(clipStart)
                                        .setEndPositionMs(maxSrcEnd)
                                        .build(),
                                )
                                .build()
                            val audioProcs = if (abs(track.volume - 1.0f) > 0.01f) {
                                listOf<AudioProcessor>(VolumeAudioProcessor(track.volume.coerceIn(0f, 2f)))
                            } else {
                                emptyList()
                            }
                            val item = EditedMediaItem.Builder(mediaItem)
                                .setRemoveVideo(true)
                                .setEffects(Effects(audioProcs, emptyList()))
                                .build()

                            val seqBuilder = EditedMediaItemSequence.Builder()
                            if (startMs > 0L) {
                                seqBuilder.addGap(startMs * 1000L)
                            }
                            seqBuilder.addItem(item)
                            sequences += seqBuilder.build()
                        }

                    project.mediaLayers
                        .filter { it.type == MediaOverlayType.VIDEO && !it.muted && it.volume > 0.001f }
                        .forEach { layer ->
                            val startMs = layer.startMs.coerceIn(0L, totalMs)
                            val endMs = layer.endMs.coerceIn(startMs + 250L, totalMs)
                            val activeLenMs = (endMs - startMs).coerceAtLeast(250L)
                            val clipStart = layer.sourceTrimStartMs.coerceAtLeast(0L)
                            val maxSrcEnd = if (layer.sourceDurationMs > 0L) {
                                minOf(clipStart + activeLenMs, layer.sourceDurationMs)
                            } else {
                                clipStart + activeLenMs
                            }
                            if (maxSrcEnd <= clipStart + 50L) return@forEach

                            val mediaItem = MediaItem.Builder()
                                .setUri(Uri.parse(layer.uriString))
                                .setClippingConfiguration(
                                    MediaItem.ClippingConfiguration.Builder()
                                        .setStartPositionMs(clipStart)
                                        .setEndPositionMs(maxSrcEnd)
                                        .build(),
                                )
                                .build()
                            val audioProcs = if (abs(layer.volume - 1.0f) > 0.01f) {
                                listOf<AudioProcessor>(VolumeAudioProcessor(layer.volume.coerceIn(0f, 2f)))
                            } else {
                                emptyList()
                            }
                            val item = EditedMediaItem.Builder(mediaItem)
                                .setRemoveVideo(true)
                                .setEffects(Effects(audioProcs, emptyList()))
                                .build()

                            val seqBuilder = EditedMediaItemSequence.Builder()
                            if (startMs > 0L) {
                                seqBuilder.addGap(startMs * 1000L)
                            }
                            seqBuilder.addItem(item)
                            sequences += seqBuilder.build()
                        }
                }

                val composition = Composition.Builder(sequences).build()
                val progressHolder = ProgressHolder()

                suspendCancellableCoroutine<Unit> { cont ->
                    var cancelled = false
                    val transformer = Transformer.Builder(appContext)
                        .addListener(
                            object : Transformer.Listener {
                                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                    if (cont.isActive) cont.resume(Unit)
                                }

                                override fun onError(
                                    composition: Composition,
                                    exportResult: ExportResult,
                                    exportException: ExportException,
                                ) {
                                    if (cont.isActive) cont.cancel(exportException)
                                }
                            },
                        )
                        .build()

                    val pollJob = launch {
                        while (!cancelled && cont.isActive) {
                            val state = transformer.getProgress(progressHolder)
                            if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                                onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                            }
                            delay(150L)
                        }
                    }

                    val cancelAction = {
                        cancelled = true
                        pollJob.cancel()
                        runCatching { transformer.cancel() }
                        if (cont.isActive) cont.cancel(CancellationException("Export cancelled"))
                    }
                    onCancelHandle(cancelAction)
                    cont.invokeOnCancellation {
                        cancelled = true
                        pollJob.cancel()
                        runCatching { transformer.cancel() }
                    }

                    transformer.start(composition, tempFile.absolutePath)
                }
            }

            onProgress(1f)
            val savedUri = saveExportToGallery(appContext, tempFile, fileName)
            Result.success(savedUri)
        } catch (e: CancellationException) {
            tempFile.delete()
            Result.failure(e)
        } catch (e: Throwable) {
            tempFile.delete()
            Result.failure(e)
        }
    }

    private suspend fun saveExportToGallery(context: Context, tempFile: File, fileName: String): Uri =
        withContext(Dispatchers.IO) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/KrillionVideo")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore video entry")
                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        FileInputStream(tempFile).use { input -> input.copyTo(out) }
                    } ?: error("Output stream unavailable")
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (e: Throwable) {
                    runCatching { resolver.delete(uri, null, null) }
                    throw e
                } finally {
                    tempFile.delete()
                }
                uri
            } else {
                val outDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir,
                    "KrillionVideo",
                ).apply { mkdirs() }
                val dest = File(outDir, fileName)
                tempFile.copyTo(dest, overwrite = true)
                tempFile.delete()
                Uri.fromFile(dest)
            }
        }
}
