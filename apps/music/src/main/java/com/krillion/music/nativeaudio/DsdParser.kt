package com.krillion.music.nativeaudio

import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class DsdContainer {
    DSF,
    DFF,
}

data class DsdMetadata(
    val container: DsdContainer,
    val sampleRateHz: Int,
    val channelCount: Int,
    val lsbFirst: Boolean,
    val dataOffset: Long,
    val dataSizeBytes: Long,
    val blockSizePerChannel: Int,
)

/**
 * Parser puro para cabeçalhos de arquivos audiófilos DSD (`.dsf` e `.dff` DSDIFF).
 */
object DsdParser {
    fun parseHeader(headerBytes: ByteArray): DsdMetadata? {
        if (headerBytes.size < 16) return null
        val magic = String(headerBytes, 0, 4, Charsets.US_ASCII)
        return when (magic) {
            "DSD " -> parseDsf(headerBytes)
            "FRM8" -> parseDff(headerBytes)
            else -> null
        }
    }

    private fun parseDsf(bytes: ByteArray): DsdMetadata? {
        if (bytes.size < 92) return null
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val fmtMagic = String(bytes, 28, 4, Charsets.US_ASCII)
        if (fmtMagic != "fmt ") return null
        val channelCount = buf.getInt(52).coerceAtLeast(1)
        val sampleRateHz = buf.getInt(56)
        val bitsPerSample = buf.getInt(60)
        val blockSizePerChannel = buf.getInt(68).coerceAtLeast(1)
        val dataMagic = String(bytes, 80, 4, Charsets.US_ASCII)
        val dataSize = if (dataMagic == "data") (buf.getLong(84) - 12L).coerceAtLeast(0L) else 0L
        if (sampleRateHz <= 0) return null
        return DsdMetadata(
            container = DsdContainer.DSF,
            sampleRateHz = sampleRateHz,
            channelCount = channelCount,
            lsbFirst = bitsPerSample == 1,
            dataOffset = 92L,
            dataSizeBytes = dataSize,
            blockSizePerChannel = blockSizePerChannel,
        )
    }

    private fun parseDff(bytes: ByteArray): DsdMetadata? {
        if (bytes.size < 32) return null
        val formType = String(bytes, 12, 4, Charsets.US_ASCII)
        if (formType != "DSD ") return null

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        var sampleRateHz = 0
        var channelCount = 2
        var dataOffset = -1L
        var dataSize = 0L

        var offset = 16
        while (offset + 12 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buf.getLong(offset + 4)
            offset += 12
            if (chunkSize < 0) break

            when (chunkId) {
                "PROP" -> {
                    val propEnd = (offset + chunkSize).coerceAtMost(bytes.size.toLong()).toInt()
                    var pOff = offset + 4 // pula tipo "SND "
                    while (pOff + 12 <= propEnd) {
                        val subId = String(bytes, pOff, 4, Charsets.US_ASCII)
                        val subSize = buf.getLong(pOff + 4)
                        pOff += 12
                        when (subId) {
                            "FS  " -> if (pOff + 4 <= bytes.size) sampleRateHz = buf.getInt(pOff)
                            "CHNL" -> if (pOff + 2 <= bytes.size) channelCount = buf.getShort(pOff).toInt() and 0xFFFF
                        }
                        if (subSize < 0 || pOff + subSize > propEnd) break
                        pOff += subSize.toInt()
                    }
                }
                "DSD " -> {
                    dataOffset = offset.toLong()
                    dataSize = chunkSize
                    break
                }
            }
            if (offset + chunkSize > bytes.size) break
            offset += chunkSize.toInt() + (chunkSize.toInt() and 1)
        }

        if (sampleRateHz <= 0) return null
        return DsdMetadata(
            container = DsdContainer.DFF,
            sampleRateHz = sampleRateHz,
            channelCount = channelCount.coerceAtLeast(1),
            lsbFirst = false,
            dataOffset = if (dataOffset >= 0L) dataOffset else bytes.size.toLong(),
            dataSizeBytes = dataSize,
            blockSizePerChannel = 1,
        )
    }
}
