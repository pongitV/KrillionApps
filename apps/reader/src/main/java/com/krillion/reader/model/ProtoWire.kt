package com.krillion.reader.model

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Codificador/decodificador leve de wire-format Protobuf (varint, fixed32/float32,
 * fixed64, length-delimited) compartilhado entre backups .tachibk e repositórios index.pb.
 */
object ProtoWire {
    const val WIRE_VARINT = 0
    const val WIRE_64BIT = 1
    const val WIRE_LEN = 2
    const val WIRE_32BIT = 5

    data class Field(val number: Int, val wireType: Int, val varint: Long = 0L, val bytes: ByteArray = EMPTY_BYTES) {
        fun asString(): String = bytes.toString(Charsets.UTF_8)
        fun asFloat(): Float = if (bytes.size == 4) {
            val bits = (bytes[0].toInt() and 0xFF) or
                ((bytes[1].toInt() and 0xFF) shl 8) or
                ((bytes[2].toInt() and 0xFF) shl 16) or
                ((bytes[3].toInt() and 0xFF) shl 24)
            java.lang.Float.intBitsToFloat(bits)
        } else {
            0f
        }
    }

    val EMPTY_BYTES = ByteArray(0)

    fun maybeGunzip(raw: ByteArray): ByteArray {
        return if (raw.size >= 2 && raw[0] == 0x1F.toByte() && raw[1] == 0x8B.toByte()) {
            GZIPInputStream(ByteArrayInputStream(raw)).use { it.readBytes() }
        } else {
            raw
        }
    }

    fun gzip(raw: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(raw) }
        return out.toByteArray()
    }

    fun parseMessage(buf: ByteArray, start: Int = 0, end: Int = buf.size): Map<Int, List<Field>> {
        val map = LinkedHashMap<Int, MutableList<Field>>()
        var pos = start
        while (pos < end) {
            val (tag, nextPos) = readVarint(buf, pos, end)
            pos = nextPos
            val fieldNum = (tag ushr 3).toInt()
            val wireType = (tag and 0x7L).toInt()
            if (fieldNum <= 0) break
            val field = when (wireType) {
                WIRE_VARINT -> {
                    val (v, p) = readVarint(buf, pos, end)
                    pos = p
                    Field(fieldNum, wireType, varint = v)
                }
                WIRE_64BIT -> {
                    if (pos + 8 > end) break
                    val slice = buf.copyOfRange(pos, pos + 8)
                    pos += 8
                    Field(fieldNum, wireType, bytes = slice)
                }
                WIRE_LEN -> {
                    val (lenLong, p) = readVarint(buf, pos, end)
                    pos = p
                    val len = lenLong.toInt()
                    if (len < 0 || pos + len > end) break
                    val slice = buf.copyOfRange(pos, pos + len)
                    pos += len
                    Field(fieldNum, wireType, bytes = slice)
                }
                WIRE_32BIT -> {
                    if (pos + 4 > end) break
                    val slice = buf.copyOfRange(pos, pos + 4)
                    pos += 4
                    Field(fieldNum, wireType, bytes = slice)
                }
                else -> break
            }
            map.getOrPut(fieldNum) { mutableListOf() }.add(field)
        }
        return map
    }

    fun readRepeatedVarints(fields: List<Field>?): List<Long> {
        if (fields.isNullOrEmpty()) return emptyList()
        val result = mutableListOf<Long>()
        for (f in fields) {
            when (f.wireType) {
                WIRE_VARINT -> result += f.varint
                WIRE_LEN -> {
                    var pos = 0
                    val end = f.bytes.size
                    while (pos < end) {
                        val (v, next) = readVarint(f.bytes, pos, end)
                        pos = next
                        result += v
                    }
                }
            }
        }
        return result
    }

    private fun readVarint(buf: ByteArray, start: Int, end: Int): Pair<Long, Int> {
        var result = 0L
        var shift = 0
        var pos = start
        while (pos < end && shift < 64) {
            val b = buf[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        return result to pos
    }

    class Writer {
        private val out = ByteArrayOutputStream()

        fun writeVarintField(fieldNum: Int, value: Long) {
            writeTag(fieldNum, WIRE_VARINT)
            writeVarint(value)
        }

        fun writeVarintIfNonZero(fieldNum: Int, value: Long) {
            if (value != 0L) writeVarintField(fieldNum, value)
        }

        fun writeBoolIfTrue(fieldNum: Int, value: Boolean) {
            if (value) writeVarintField(fieldNum, 1L)
        }

        fun writeFloatField(fieldNum: Int, value: Float) {
            writeTag(fieldNum, WIRE_32BIT)
            val bits = java.lang.Float.floatToRawIntBits(value)
            out.write(bits and 0xFF)
            out.write((bits ushr 8) and 0xFF)
            out.write((bits ushr 16) and 0xFF)
            out.write((bits ushr 24) and 0xFF)
        }

        fun writeStringField(fieldNum: Int, value: String) {
            if (value.isEmpty()) return
            writeBytesField(fieldNum, value.toByteArray(Charsets.UTF_8))
        }

        fun writeRequiredStringField(fieldNum: Int, value: String) {
            writeBytesField(fieldNum, value.toByteArray(Charsets.UTF_8))
        }

        fun writeBytesField(fieldNum: Int, bytes: ByteArray) {
            writeTag(fieldNum, WIRE_LEN)
            writeVarint(bytes.size.toLong())
            out.write(bytes)
        }

        fun writeMessageField(fieldNum: Int, build: Writer.() -> Unit) {
            val sub = Writer()
            sub.build()
            val bytes = sub.toByteArray()
            if (bytes.isNotEmpty()) {
                writeBytesField(fieldNum, bytes)
            }
        }

        fun toByteArray(): ByteArray = out.toByteArray()

        private fun writeTag(fieldNum: Int, wireType: Int) {
            writeVarint(((fieldNum.toLong()) shl 3) or wireType.toLong())
        }

        private fun writeVarint(rawValue: Long) {
            var v = rawValue
            while (true) {
                if ((v and 0x7FL.inv()) == 0L) {
                    out.write(v.toInt())
                    return
                }
                out.write(((v.toInt() and 0x7F) or 0x80))
                v = v ushr 7
            }
        }
    }
}
