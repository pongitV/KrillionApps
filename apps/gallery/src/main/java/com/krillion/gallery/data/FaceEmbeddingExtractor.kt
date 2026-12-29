package com.krillion.gallery.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Rect
import com.krillion.gallery.model.BlazeFaceDecoder
import com.krillion.gallery.model.FaceEmbeddingRecord
import com.krillion.gallery.model.SmartGroupingClusterer
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Pure offline TensorFlow Lite face detector (BlazeFace short-range, Apache-2.0)
 * + eye-landmark aligner + MobileFaceNet embedding extractor.
 * Zero Google Play Services, zero ML Kit, zero DataTransport, zero network.
 */
class FaceEmbeddingExtractor(private val context: Context) {
    private val anchors = BlazeFaceDecoder.generateShortRangeAnchors()

    private var detectorInterpreter: Interpreter? = null
    private var regressorsOutputIdx: Int = 0
    private var scoresOutputIdx: Int = 1
    private var detectorReadyAttempted = false

    private var embedInterpreter: Interpreter? = null
    private var inputSize: Int = 112
    private var embeddingDim: Int = 192
    private var embedReadyAttempted = false

    private fun ensureDetector(): Interpreter? {
        if (detectorReadyAttempted) return detectorInterpreter
        detectorReadyAttempted = true
        runCatching {
            val model = loadModelBuffer("blaze_face_short_range.tflite") ?: return null
            val opts = Interpreter.Options().apply { setNumThreads(4) }
            val interp = Interpreter(model, opts)
            // Dynamically detect which output tensor is [1, 896, 16] (regressors) vs [1, 896, 1] (scores)
            val out0Shape = interp.getOutputTensor(0).shape()
            val out1Shape = interp.getOutputTensor(1).shape()
            if (out0Shape.lastOrNull() == 1 && out1Shape.lastOrNull() != 1) {
                scoresOutputIdx = 0
                regressorsOutputIdx = 1
            } else {
                regressorsOutputIdx = 0
                scoresOutputIdx = 1
            }
            detectorInterpreter = interp
        }
        return detectorInterpreter
    }

    private fun ensureEmbedder(): Interpreter? {
        if (embedReadyAttempted) return embedInterpreter
        embedReadyAttempted = true
        runCatching {
            val model = loadModelBuffer("mobilefacenet.tflite") ?: return null
            val opts = Interpreter.Options().apply { setNumThreads(4) }
            val interp = Interpreter(model, opts)
            val inShape = interp.getInputTensor(0).shape() // [1, H, W, 3]
            val outShape = interp.getOutputTensor(0).shape() // [1, D]
            if (inShape.size >= 4 && inShape[1] > 0) {
                inputSize = inShape[1]
            }
            if (outShape.isNotEmpty() && outShape.last() > 0) {
                embeddingDim = outShape.last()
            }
            embedInterpreter = interp
        }
        return embedInterpreter
    }

    private fun loadModelBuffer(assetName: String): MappedByteBuffer? = runCatching {
        val afd = context.assets.openFd(assetName)
        FileInputStream(afd.fileDescriptor).use { fis ->
            fis.channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
        }
    }.getOrNull()

    fun extractFaces(photoUri: String, bitmap: Bitmap): List<FaceEmbeddingRecord> {
        val detector = ensureDetector() ?: return emptyList()
        val embedder = ensureEmbedder() ?: return emptyList()

        // Letterbox into square 128x128 tensor preserving aspect ratio
        val detSize = BlazeFaceDecoder.INPUT_SIZE
        val squareBitmap = Bitmap.createBitmap(detSize, detSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(squareBitmap)
        canvas.drawColor(Color.BLACK)

        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        val scale = minOf(detSize / srcW, detSize / srcH)
        val drawW = srcW * scale
        val drawH = srcH * scale
        val padX = (detSize - drawW) * 0.5f
        val padY = (detSize - drawH) * 0.5f

        canvas.drawBitmap(
            bitmap,
            Rect(0, 0, bitmap.width, bitmap.height),
            Rect(padX.toInt(), padY.toInt(), (padX + drawW).toInt(), (padY + drawH).toInt()),
            null,
        )

        val inputBuf = ByteBuffer.allocateDirect(4 * detSize * detSize * 3).order(ByteOrder.nativeOrder())
        val detPixels = IntArray(detSize * detSize)
        squareBitmap.getPixels(detPixels, 0, detSize, 0, 0, detSize, detSize)
        squareBitmap.recycle()

        for (px in detPixels) {
            val r = ((px shr 16) and 0xFF)
            val g = ((px shr 8) and 0xFF)
            val b = (px and 0xFF)
            inputBuf.putFloat((r - 127.5f) / 127.5f)
            inputBuf.putFloat((g - 127.5f) / 127.5f)
            inputBuf.putFloat((b - 127.5f) / 127.5f)
        }
        inputBuf.rewind()

        val regressors = Array(1) { Array(BlazeFaceDecoder.NUM_ANCHORS) { FloatArray(16) } }
        val scores = Array(1) { Array(BlazeFaceDecoder.NUM_ANCHORS) { FloatArray(1) } }
        val outputs = HashMap<Int, Any>(2).apply {
            put(regressorsOutputIdx, regressors)
            put(scoresOutputIdx, scores)
        }

        val ok = runCatching {
            synchronized(detector) {
                detector.runForMultipleInputsOutputs(arrayOf<Any>(inputBuf), outputs)
            }
        }.isSuccess
        if (!ok) return emptyList()

        val detections = BlazeFaceDecoder.decodeDetections(
            regressors = regressors[0],
            scores = scores[0],
            anchors = anchors,
            scoreThreshold = 0.65f,
            iouThreshold = 0.30f,
        )
        if (detections.isEmpty()) return emptyList()

        val avatarDir = File(context.filesDir, "smart_faces").apply { mkdirs() }
        val results = mutableListOf<FaceEmbeddingRecord>()

        for ((idx, det) in detections.withIndex()) {
            val yawDeg = BlazeFaceDecoder.estimateYawDegrees(det)
            if (abs(yawDeg) > 52f) continue

            // Un-project normalized padded square coords back to original bitmap pixels
            val boxL = ((det.left * detSize - padX) / scale).coerceIn(0f, srcW - 1f)
            val boxT = ((det.top * detSize - padY) / scale).coerceIn(0f, srcH - 1f)
            val boxR = ((det.right * detSize - padX) / scale).coerceIn(boxL + 1f, srcW)
            val boxB = ((det.bottom * detSize - padY) / scale).coerceIn(boxT + 1f, srcH)
            val boxW = boxR - boxL
            val boxH = boxB - boxT
            if (boxW < 26f || boxH < 26f) continue

            val rEyeX = (det.rightEyeX * detSize - padX) / scale
            val rEyeY = (det.rightEyeY * detSize - padY) / scale
            val lEyeX = (det.leftEyeX * detSize - padX) / scale
            val lEyeY = (det.leftEyeY * detSize - padY) / scale

            val alignedCrop = alignAndCropFace(
                source = bitmap,
                boxL = boxL,
                boxT = boxT,
                boxR = boxR,
                boxB = boxB,
                rightEyeX = rEyeX,
                rightEyeY = rEyeY,
                leftEyeX = lEyeX,
                leftEyeY = lEyeY,
            ) ?: continue

            val embedding = runEmbedding(embedder, alignedCrop)
            val avatarFile = saveFaceAvatar(avatarDir, photoUri, idx, alignedCrop)
            alignedCrop.recycle()

            if (embedding != null && avatarFile != null) {
                val faceId = shortHash("${photoUri}_$idx")
                results += FaceEmbeddingRecord(
                    photoUri = photoUri,
                    faceId = faceId,
                    embedding = SmartGroupingClusterer.l2Normalize(embedding),
                    eulerY = yawDeg,
                    area = (boxW * boxH).toInt(),
                    avatarPath = avatarFile.absolutePath,
                )
            }
        }
        return results
    }

    private fun alignAndCropFace(
        source: Bitmap,
        boxL: Float,
        boxT: Float,
        boxR: Float,
        boxB: Float,
        rightEyeX: Float,
        rightEyeY: Float,
        leftEyeX: Float,
        leftEyeY: Float,
    ): Bitmap? = runCatching {
        val bw = boxR - boxL
        val bh = boxB - boxT
        val padX = bw * 0.22f
        val padY = bh * 0.22f
        val left = (boxL - padX).toInt().coerceIn(0, source.width - 1)
        val top = (boxT - padY).toInt().coerceIn(0, source.height - 1)
        val right = (boxR + padX).toInt().coerceIn(left + 1, source.width)
        val bottom = (boxB + padY).toInt().coerceIn(top + 1, source.height)
        val cropW = right - left
        val cropH = bottom - top
        if (cropW < 16 || cropH < 16) return@runCatching null

        val baseCrop = Bitmap.createBitmap(source, left, top, cropW, cropH)
        val dx = leftEyeX - rightEyeX
        val dy = leftEyeY - rightEyeY
        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
        if (abs(angleDeg) < 2.5f || abs(angleDeg) > 45f) {
            return@runCatching baseCrop
        }

        val matrix = Matrix().apply {
            postRotate(-angleDeg, cropW / 2f, cropH / 2f)
        }
        val rotated = Bitmap.createBitmap(baseCrop, 0, 0, cropW, cropH, matrix, true)
        if (rotated !== baseCrop) baseCrop.recycle()
        val side = minOf(rotated.width, rotated.height)
        val cx = (rotated.width - side) / 2
        val cy = (rotated.height - side) / 2
        val square = Bitmap.createBitmap(rotated, cx, cy, side, side)
        if (square !== rotated) rotated.recycle()
        square
    }.getOrNull()

    private fun runEmbedding(interp: Interpreter, faceCrop: Bitmap): FloatArray? = runCatching {
        val scaled = Bitmap.createScaledBitmap(faceCrop, inputSize, inputSize, true)
        val inputBuffer = ByteBuffer.allocateDirect(4 * inputSize * inputSize * 3).order(ByteOrder.nativeOrder())
        val pixels = IntArray(inputSize * inputSize)
        scaled.getPixels(pixels, 0, inputSize, 0, 0, inputSize, inputSize)
        if (scaled !== faceCrop) scaled.recycle()

        for (px in pixels) {
            val r = ((px shr 16) and 0xFF)
            val g = ((px shr 8) and 0xFF)
            val b = (px and 0xFF)
            inputBuffer.putFloat((r - 127.5f) / 128f)
            inputBuffer.putFloat((g - 127.5f) / 128f)
            inputBuffer.putFloat((b - 127.5f) / 128f)
        }
        inputBuffer.rewind()

        val output = Array(1) { FloatArray(embeddingDim) }
        synchronized(interp) {
            interp.run(inputBuffer, output)
        }
        output[0]
    }.getOrNull()

    private fun saveFaceAvatar(dir: File, photoUri: String, idx: Int, crop: Bitmap): File? = runCatching {
        val outFile = File(dir, "${shortHash("${photoUri}_$idx")}.jpg")
        val avatarSize = 160
        val square = Bitmap.createBitmap(avatarSize, avatarSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(square)
        val side = minOf(crop.width, crop.height)
        val srcLeft = (crop.width - side) / 2
        val srcTop = (crop.height - side) / 2
        canvas.drawBitmap(
            crop,
            Rect(srcLeft, srcTop, srcLeft + side, srcTop + side),
            Rect(0, 0, avatarSize, avatarSize),
            null,
        )
        FileOutputStream(outFile).use { fos ->
            square.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        square.recycle()
        outFile
    }.getOrNull()

    private fun shortHash(raw: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }

    fun close() {
        runCatching { detectorInterpreter?.close() }
        runCatching { embedInterpreter?.close() }
        detectorInterpreter = null
        embedInterpreter = null
    }
}
