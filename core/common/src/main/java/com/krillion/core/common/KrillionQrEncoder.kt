package com.krillion.core.common

/**
 * Matriz booleana de um código QR padrão (`true` = módulo escuro).
 */
data class QrMatrix(
    val size: Int,
    val modules: BooleanArray,
) {
    fun get(x: Int, y: Int): Boolean {
        if (x !in 0 until size || y !in 0 until size) return false
        return modules[y * size + x]
    }
}

/**
 * Gerador QR Code em Kotlin puro (modo Byte, correção de erro nível L, versões 1 a 10).
 * Implementação autônoma sem dependências de rede ou bibliotecas externas.
 */
object KrillionQrEncoder {
    private data class VersionSpec(
        val version: Int,
        val totalDataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCodewords: Int,
        val group2Blocks: Int,
        val group2DataCodewords: Int,
        val alignmentCenters: IntArray,
    )

    private val VERSIONS = arrayOf(
        VersionSpec(1, 19, 7, 1, 19, 0, 0, intArrayOf()),
        VersionSpec(2, 34, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 55, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 80, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 108, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 136, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 156, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 194, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 232, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionSpec(10, 274, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50)),
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    /**
     * Codifica [text] em UTF-8 no menor QR Code compatível (nível L).
     */
    fun encode(text: String): QrMatrix {
        val payload = text.toByteArray(Charsets.UTF_8)
        val spec = VERSIONS.firstOrNull { candidate ->
            val countBits = if (candidate.version <= 9) 8 else 16
            val capacityBytes = (candidate.totalDataCodewords * 8 - 4 - countBits) / 8
            payload.size <= capacityBytes
        } ?: error("QR payload exceeds Version 10 capacity (${payload.size} bytes)")

        val dataCodewords = buildDataCodewords(payload, spec)
        val interleaved = interleaveBlocksAndEc(dataCodewords, spec)

        val size = 17 + 4 * spec.version
        val isFunction = BooleanArray(size * size)
        val baseModules = BooleanArray(size * size)

        drawFunctionPatterns(spec, size, baseModules, isFunction)

        var bestMask = 0
        var bestScore = Int.MAX_VALUE
        var bestGrid = BooleanArray(size * size)

        for (mask in 0..7) {
            val candidate = baseModules.copyOf()
            placeDataAndMask(interleaved, size, candidate, isFunction, mask)
            drawFormatInfo(size, candidate, mask)
            val score = penaltyScore(size, candidate)
            if (score < bestScore) {
                bestScore = score
                bestMask = mask
                bestGrid = candidate
            }
        }
        @Suppress("UNUSED_VARIABLE")
        val selectedMask = bestMask
        return QrMatrix(size = size, modules = bestGrid)
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): IntArray {
        val bits = ArrayList<Int>(spec.totalDataCodewords * 8)
        fun appendBits(value: Int, count: Int) {
            for (shift in (count - 1) downTo 0) {
                bits.add((value ushr shift) and 1)
            }
        }
        // Modo Byte (0100)
        appendBits(0b0100, 4)
        val countBits = if (spec.version <= 9) 8 else 16
        appendBits(payload.size, countBits)
        payload.forEach { b -> appendBits(b.toInt() and 0xFF, 8) }

        val targetBits = spec.totalDataCodewords * 8
        val terminator = minOf(4, targetBits - bits.size)
        repeat(terminator) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        var padToggle = true
        while (bits.size < targetBits) {
            appendBits(if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        return IntArray(spec.totalDataCodewords) { idx ->
            var byteVal = 0
            for (b in 0 until 8) {
                byteVal = (byteVal shl 1) or bits[idx * 8 + b]
            }
            byteVal
        }
    }

    private fun interleaveBlocksAndEc(data: IntArray, spec: VersionSpec): IntArray {
        val totalBlocks = spec.group1Blocks + spec.group2Blocks
        val dataBlocks = ArrayList<IntArray>(totalBlocks)
        val ecBlocks = ArrayList<IntArray>(totalBlocks)
        val generator = buildGeneratorPolynomial(spec.ecCodewordsPerBlock)

        var offset = 0
        repeat(spec.group1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group1DataCodewords)
            offset += spec.group1DataCodewords
            dataBlocks.add(block)
            ecBlocks.add(computeReedSolomon(block, spec.ecCodewordsPerBlock, generator))
        }
        repeat(spec.group2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group2DataCodewords)
            offset += spec.group2DataCodewords
            dataBlocks.add(block)
            ecBlocks.add(computeReedSolomon(block, spec.ecCodewordsPerBlock, generator))
        }

        val maxDataLen = maxOf(spec.group1DataCodewords, spec.group2DataCodewords)
        val out = ArrayList<Int>(data.size + totalBlocks * spec.ecCodewordsPerBlock)

        for (i in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (i < block.size) out.add(block[i])
            }
        }
        for (i in 0 until spec.ecCodewordsPerBlock) {
            for (ec in ecBlocks) {
                out.add(ec[i])
            }
        }
        return out.toIntArray()
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun buildGeneratorPolynomial(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val factor = intArrayOf(1, GF_EXP[i])
            val next = IntArray(poly.size + 1)
            for (p in poly.indices) {
                for (q in factor.indices) {
                    next[p + q] = next[p + q] xor gfMul(poly[p], factor[q])
                }
            }
            poly = next
        }
        return poly
    }

    private fun computeReedSolomon(data: IntArray, ecLen: Int, gen: IntArray): IntArray {
        val reg = IntArray(data.size + ecLen)
        data.copyInto(reg)
        for (i in data.indices) {
            val factor = reg[i]
            if (factor != 0) {
                for (j in 1 until gen.size) {
                    reg[i + j] = reg[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return reg.copyOfRange(data.size, reg.size)
    }

    private fun drawFunctionPatterns(
        spec: VersionSpec,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
    ) {
        fun setFn(x: Int, y: Int, dark: Boolean) {
            if (x in 0 until size && y in 0 until size) {
                val idx = y * size + x
                modules[idx] = dark
                isFunction[idx] = true
            }
        }

        fun drawFinder(topLeftX: Int, topLeftY: Int) {
            for (dy in -1..7) {
                for (dx in -1..7) {
                    val x = topLeftX + dx
                    val y = topLeftY + dy
                    if (x !in 0 until size || y !in 0 until size) continue
                    val dark = dx in 0..6 && dy in 0..6 && (
                        dx == 0 || dx == 6 || dy == 0 || dy == 6 ||
                            (dx in 2..4 && dy in 2..4)
                        )
                    setFn(x, y, dark)
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(size - 7, 0)
        drawFinder(0, size - 7)

        // Padrões de alinhamento
        val centers = spec.alignmentCenters
        for (cy in centers) {
            for (cx in centers) {
                val overlapsTopLeft = cx <= 8 && cy <= 8
                val overlapsTopRight = cx >= size - 8 && cy <= 8
                val overlapsBottomLeft = cx <= 8 && cy >= size - 8
                if (overlapsTopLeft || overlapsTopRight || overlapsBottomLeft) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setFn(cx + dx, cy + dy, dist != 1)
                    }
                }
            }
        }

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            if (!isFunction[6 * size + i]) setFn(i, 6, dark)
            if (!isFunction[i * size + 6]) setFn(6, i, dark)
        }

        // Dark module
        setFn(8, size - 8, true)

        // Reserve format info area
        for (i in 0..8) {
            if (i != 6) {
                isFunction[8 * size + i] = true
                isFunction[i * size + 8] = true
            }
        }
        for (i in 0..7) {
            isFunction[8 * size + (size - 1 - i)] = true
            isFunction[(size - 1 - i) * size + 8] = true
        }

        // Version info for v7+
        if (spec.version >= 7) {
            var rem = spec.version
            repeat(12) {
                rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
            }
            val bits = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val dark = ((bits ushr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFn(a, b, dark)
                setFn(b, a, dark)
            }
        }
    }

    private fun placeDataAndMask(
        codewords: IntArray,
        size: Int,
        modules: BooleanArray,
        isFunction: BooleanArray,
        mask: Int,
    ) {
        var bitIdx = 0
        val totalBits = codewords.size * 8
        var upward = true
        var right = size - 1

        while (right >= 1) {
            if (right == 6) right--
            for (vert in 0 until size) {
                val y = if (upward) size - 1 - vert else vert
                for (dx in 0..1) {
                    val x = right - dx
                    val idx = y * size + x
                    if (isFunction[idx]) continue
                    var bit = false
                    if (bitIdx < totalBits) {
                        val cw = codewords[bitIdx ushr 3]
                        bit = ((cw ushr (7 - (bitIdx and 7))) and 1) != 0
                        bitIdx++
                    }
                    val invert = when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> ((y / 2) + (x / 3)) % 2 == 0
                        5 -> ((x * y) % 2 + (x * y) % 3) == 0
                        6 -> (((x * y) % 2 + (x * y) % 3) % 2) == 0
                        7 -> (((x + y) % 2 + (x * y) % 3) % 2) == 0
                        else -> false
                    }
                    modules[idx] = bit xor invert
                }
            }
            upward = !upward
            right -= 2
        }
    }

    private fun drawFormatInfo(size: Int, modules: BooleanArray, mask: Int) {
        // EC Level L = 01
        val data = (0b01 shl 3) or mask
        var rem = data
        repeat(10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        for (i in 0..5) modules[8 * size + i] = ((bits ushr i) and 1) != 0
        modules[8 * size + 7] = ((bits ushr 6) and 1) != 0
        modules[8 * size + 8] = ((bits ushr 7) and 1) != 0
        modules[7 * size + 8] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) modules[(14 - i) * size + 8] = ((bits ushr i) and 1) != 0

        for (i in 0..7) modules[(size - 1 - i) * size + 8] = ((bits ushr i) and 1) != 0
        for (i in 8..14) modules[8 * size + (size - 15 + i)] = ((bits ushr i) and 1) != 0
    }

    private fun penaltyScore(size: Int, modules: BooleanArray): Int {
        var penalty = 0
        // Regra 1: corridas horizontais/verticais >= 5
        for (y in 0 until size) {
            var runColor = false
            var runLen = 0
            for (x in 0 until size) {
                val c = modules[y * size + x]
                if (x == 0 || c != runColor) {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = c
                    runLen = 1
                } else {
                    runLen++
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until size) {
            var runColor = false
            var runLen = 0
            for (y in 0 until size) {
                val c = modules[y * size + x]
                if (y == 0 || c != runColor) {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = c
                    runLen = 1
                } else {
                    runLen++
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // Regra 2: blocos 2x2
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y * size + x]
                if (modules[y * size + x + 1] == c &&
                    modules[(y + 1) * size + x] == c &&
                    modules[(y + 1) * size + x + 1] == c
                ) {
                    penalty += 3
                }
            }
        }
        return penalty
    }
}
