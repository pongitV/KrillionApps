package com.krillion.files.model

// Inspetor seguro de arquivos locais com visualização de texto numerado e dump hexadecimal
object FileInspectorEngine {
    fun isLikelyText(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return true
        val sampleSize = bytes.size.coerceAtMost(2048)
        var nonPrintable = 0
        for (i in 0 until sampleSize) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return false
            if (b < 0x20 && b != 0x09 && b != 0x0A && b != 0x0D) {
                nonPrintable++
            }
        }
        return nonPrintable * 10 <= sampleSize
    }

    fun formatNumberedText(text: String, maxLines: Int = 300): String = buildString {
        val lines = text.lines()
        val limit = maxLines.coerceAtLeast(1).coerceAtMost(lines.size)
        for (i in 0 until limit) {
            if (i > 0) append('\n')
            append("%4d | %s".format(i + 1, lines[i]))
        }
        if (lines.size > limit) {
            append("\n... (${lines.size - limit} more lines)")
        }
    }

    fun formatHexDump(bytes: ByteArray, maxBytes: Int = 2048): String = buildString {
        val limit = bytes.size.coerceAtMost(maxBytes.coerceAtLeast(0))
        val rowSize = 8
        var offset = 0
        while (offset < limit) {
            if (offset > 0) append('\n')
            append("%04X  ".format(offset))
            val end = (offset + rowSize).coerceAtMost(limit)
            for (i in offset until offset + rowSize) {
                if (i < end) {
                    append("%02X ".format(bytes[i].toInt() and 0xFF))
                } else {
                    append("   ")
                }
            }
            append(' ')
            for (i in offset until end) {
                val c = bytes[i].toInt() and 0xFF
                append(if (c in 0x20..0x7E) c.toChar() else '.')
            }
            offset += rowSize
        }
        if (bytes.size > limit) {
            append("\n... (${bytes.size - limit} more bytes)")
        }
    }
}
