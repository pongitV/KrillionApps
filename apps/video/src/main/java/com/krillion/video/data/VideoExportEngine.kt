package com.krillion.video.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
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
import com.krillion.video.model.EditorAspectRatio
import com.krillion.video.model.EditorColorPreset
import com.krillion.video.model.EditorExportResolution
import com.krillion.video.model.EditorProject
import com.krillion.video.model.EditorTextLayer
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
 * Overlay de bitmap reutilizável que desenha camadas de texto com tempo na exportação MP4.
 */
@OptIn(UnstableApi::class)
private class TimedTextBitmapOverlay(
    private val layers: List<EditorTextLayer>,
    private val canvasW: Int = 1280,
    private val canvasH: Int = 720,
) : BitmapOverlay() {
    private val bitmap: Bitmap = Bitmap.createBitmap(canvasW, canvasH, Bitmap.Config.ARGB_8888)
    private val canvas: Canvas = Canvas(bitmap)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(175, 0, 0, 0)
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        val nowMs = presentationTimeUs / 1000L
        val active = VideoEditorTimelineEngine.activeTextLayers(layers, nowMs)
        for (layer in active) {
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

    override fun release() {
        super.release()
        if (!bitmap.isRecycled) {
            bitmap.recycle()
        }
    }
}

/**
 * Motor real de exportação de vídeo MP4 via AndroidX Media3 Transformer.
 */
@OptIn(UnstableApi::class)
object VideoExportEngine {
    fun buildVideoEffects(project: EditorProject): List<Effect> = buildList {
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

        if (project.textLayers.isNotEmpty()) {
            add(OverlayEffect(listOf(TimedTextBitmapOverlay(project.textLayers))))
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
                val baseEffects = buildVideoEffects(project)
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
                val activeAudioTracks = if (project.muteAllAudio) {
                    emptyList()
                } else {
                    project.audioTracks.filter { !it.muted && it.volume > 0.001f }
                }
                if (activeAudioTracks.isNotEmpty()) {
                    val totalMs = VideoEditorTimelineEngine.totalDurationMs(project.clips)
                    val extraAudioItems = activeAudioTracks.map { track ->
                        val maxEnd = if (track.durationMs > 0L && totalMs > 0L) {
                            minOf(track.durationMs, totalMs)
                        } else if (track.durationMs > 0L) {
                            track.durationMs
                        } else {
                            C.TIME_END_OF_SOURCE
                        }
                        val mediaItem = MediaItem.Builder()
                            .setUri(Uri.parse(track.uriString))
                            .apply {
                                if (maxEnd != C.TIME_END_OF_SOURCE && maxEnd > 250L) {
                                    setClippingConfiguration(
                                        MediaItem.ClippingConfiguration.Builder()
                                            .setStartPositionMs(0L)
                                            .setEndPositionMs(maxEnd)
                                            .build(),
                                    )
                                }
                            }
                            .build()
                        val audioProcs = if (abs(track.volume - 1.0f) > 0.01f) {
                            listOf<AudioProcessor>(VolumeAudioProcessor(track.volume.coerceIn(0f, 2f)))
                        } else {
                            emptyList()
                        }
                        EditedMediaItem.Builder(mediaItem)
                            .setRemoveVideo(true)
                            .setEffects(Effects(audioProcs, emptyList()))
                            .build()
                    }
                    sequences += EditedMediaItemSequence.Builder(extraAudioItems).build()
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
