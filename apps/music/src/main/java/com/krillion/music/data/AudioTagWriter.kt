package com.krillion.music.data

import android.content.Context
import android.net.Uri
import com.krillion.music.model.TrackTagOverride
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Escritor binário puro em Kotlin para gravar metadados in-place em arquivos MP3 (ID3v2.3) e FLAC (Vorbis Comment).
 */
object AudioTagWriter {
    fun buildId3v23Tag(override: TrackTagOverride): ByteArray {
        val frames = ByteArrayOutputStream()
        fun addTextFrame(id: String, value: String?) {
            val clean = value?.trim().orEmpty()
            if (clean.isEmpty()) return
            val encoded = clean.toByteArray(Charsets.UTF_16LE)
            val payloadSize = 1 + 2 + encoded.size // encoding byte + BOM + UTF-16LE
            frames.write(id.toByteArray(Charsets.US_ASCII))
            frames.write(intToBigEndian(payloadSize))
            frames.write(byteArrayOf(0, 0)) // flags
            frames.write(0x01) // UTF-16 with BOM
            frames.write(byteArrayOf(0xFF.toByte(), 0xFE.toByte()))
            frames.write(encoded)
        }
        addTextFrame("TIT2", override.title)
        addTextFrame("TPE1", override.artist)
        addTextFrame("TALB", override.album)
        addTextFrame("TCON", override.genre)
        override.year?.takeIf { it > 0 }?.let { addTextFrame("TYER", it.toString()) }
        override.trackNumber?.takeIf { it > 0 }?.let { addTextFrame("TRCK", it.toString()) }

        val body = frames.toByteArray()
        val header = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            3, 0, // v2.3.0
            0, // flags
            ((body.size shr 21) and 0x7F).toByte(),
            ((body.size shr 14) and 0x7F).toByte(),
            ((body.size shr 7) and 0x7F).toByte(),
            (body.size and 0x7F).toByte(),
        )
        return header + body
    }

    fun patchMp3Bytes(original: ByteArray, newTag: ByteArray): ByteArray {
        var audioStart = 0
        if (original.size >= 10 &&
            original[0] == 'I'.code.toByte() &&
            original[1] == 'D'.code.toByte() &&
            original[2] == '3'.code.toByte()
        ) {
            val size = ((original[6].toInt() and 0x7F) shl 21) or
                ((original[7].toInt() and 0x7F) shl 14) or
                ((original[8].toInt() and 0x7F) shl 7) or
                (original[9].toInt() and 0x7F)
            val total = 10 + size
            if (total <= original.size) {
                audioStart = total
            }
        }
        val out = ByteArrayOutputStream(newTag.size + (original.size - audioStart))
        out.write(newTag)
        out.write(original, audioStart, original.size - audioStart)
        return out.toByteArray()
    }

    fun buildVorbisCommentPayload(override: TrackTagOverride): ByteArray {
        val comments = buildList {
            override.title?.trim()?.takeIf { it.isNotEmpty() }?.let { add("TITLE=$it") }
            override.artist?.trim()?.takeIf { it.isNotEmpty() }?.let { add("ARTIST=$it") }
            override.album?.trim()?.takeIf { it.isNotEmpty() }?.let { add("ALBUM=$it") }
            override.genre?.trim()?.takeIf { it.isNotEmpty() }?.let { add("GENRE=$it") }
            override.year?.takeIf { it > 0 }?.let { add("DATE=$it") }
            override.trackNumber?.takeIf { it > 0 }?.let { add("TRACKNUMBER=$it") }
        }
        val vendor = "KrillionMusic".toByteArray(Charsets.UTF_8)
        val out = ByteArrayOutputStream()
        out.write(intToLittleEndian(vendor.size))
        out.write(vendor)
        out.write(intToLittleEndian(comments.size))
        comments.forEach { c ->
            val raw = c.toByteArray(Charsets.UTF_8)
            out.write(intToLittleEndian(raw.size))
            out.write(raw)
        }
        return out.toByteArray()
    }

    fun patchFlacBytes(original: ByteArray, commentPayload: ByteArray): ByteArray? {
        if (original.size < 8 ||
            original[0] != 'f'.code.toByte() ||
            original[1] != 'L'.code.toByte() ||
            original[2] != 'a'.code.toByte() ||
            original[3] != 'C'.code.toByte()
        ) {
            return null
        }

        val blocks = mutableListOf<Pair<Int, ByteArray>>()
        var offset = 4
        while (offset + 4 <= original.size) {
            val header = original[offset].toInt() and 0xFF
            val isLast = (header and 0x80) != 0
            val type = header and 0x7F
            val len = ((original[offset + 1].toInt() and 0xFF) shl 16) or
                ((original[offset + 2].toInt() and 0xFF) shl 8) or
                (original[offset + 3].toInt() and 0xFF)
            offset += 4
            if (offset + len > original.size) return null
            if (type != 4) { // substitui qualquer bloco VORBIS_COMMENT existente
                blocks.add(type to original.copyOfRange(offset, offset + len))
            }
            offset += len
            if (isLast) break
        }
        if (blocks.isEmpty()) return null
        val insertPos = if (blocks[0].first == 0) 1 else 0
        blocks.add(insertPos, 4 to commentPayload)

        val out = ByteArrayOutputStream()
        out.write(byteArrayOf('f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte()))
        blocks.forEachIndexed { idx, (type, payload) ->
            val isLast = idx == blocks.lastIndex
            val hdr = (if (isLast) 0x80 else 0) or (type and 0x7F)
            out.write(hdr)
            out.write((payload.size shr 16) and 0xFF)
            out.write((payload.size shr 8) and 0xFF)
            out.write(payload.size and 0xFF)
            out.write(payload)
        }
        if (offset < original.size) {
            out.write(original, offset, original.size - offset)
        }
        return out.toByteArray()
    }

    suspend fun writeTagsToUri(
        context: Context,
        uriString: String,
        mimeType: String,
        override: TrackTagOverride,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val original = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@runCatching false
            val patched = when {
                mimeType.contains("flac", ignoreCase = true) ||
                    (original.size >= 4 && String(original, 0, 4, Charsets.US_ASCII) == "fLaC") ->
                    patchFlacBytes(original, buildVorbisCommentPayload(override)) ?: return@runCatching false
                mimeType.contains("mpeg", ignoreCase = true) || mimeType.contains("mp3", ignoreCase = true) ->
                    patchMp3Bytes(original, buildId3v23Tag(override))
                else -> return@runCatching false
            }
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(patched)
            } ?: return@runCatching false
            true
        }.getOrDefault(false)
    }

    private fun intToBigEndian(v: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(v).array()

    private fun intToLittleEndian(v: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()
}
