package com.krillion.core.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache

/**
 * Shared thread-safe LRU bitmap cache and downsampling helpers to avoid OOMs and duplicated
 * `BitmapFactory` boilerplate across apps.
 */
object KrillionImageCache {
    private val maxCacheKb: Int =
        (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceIn(4 * 1024, 32 * 1024)

    private val cache: LruCache<String, Bitmap> by lazy {
        object : LruCache<String, Bitmap>(maxCacheKb) {
            override fun sizeOf(key: String, value: Bitmap): Int =
                (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    /**
     * Pure power-of-two downsampling calculator (safe for JVM unit tests).
     */
    fun calculateInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        if (srcWidth <= 0 || srcHeight <= 0 || reqWidth <= 0 || reqHeight <= 0) return 1
        var inSampleSize = 1
        if (srcHeight > reqHeight || srcWidth > reqWidth) {
            val halfHeight = srcHeight / 2
            val halfWidth = srcWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            cache.put(key, bitmap)
        }
    }

    fun evict(key: String) {
        cache.remove(key)
    }

    fun evictAll() {
        cache.evictAll()
    }

    fun decodeSampledBytes(bytes: ByteArray, reqWidth: Int, reqHeight: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Decodes a sampled bitmap from disk without inserting it into the shared LRU cache.
     * Safe for callers that intend to call [Bitmap.recycle] (such as PDF export).
     */
    fun decodeSampledFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        if (path.isBlank()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            }
            BitmapFactory.decodeFile(path, opts)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun getOrLoadFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        if (path.isBlank()) return null
        val key = "file:$path@${reqWidth}x$reqHeight"
        cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        val decoded = decodeSampledFile(path, reqWidth, reqHeight) ?: return null
        cache.put(key, decoded)
        return decoded
    }

    fun getOrLoadUri(context: Context, uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        val key = "uri:$uri@${reqWidth}x$reqHeight"
        cache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        val decoded = try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqWidth, reqHeight)
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        } ?: return null
        cache.put(key, decoded)
        return decoded
    }
}
