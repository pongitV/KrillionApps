package com.krillion.calculator.engine

import kotlin.math.abs

enum class MatrixOp {
    ADD,
    SUB,
    MUL,
    DET_A,
    TRACE_A,
    TRANSPOSE_A,
    INVERSE_A,
}

// Matriz quadrada imutável (2x2 ou 3x3) armazenada em ordem por linha
data class MatrixData(
    val size: Int,
    val values: List<Double>,
) {
    init {
        require(size in 2..3) { "Matrix size must be 2 or 3" }
        require(values.size == size * size) { "Expected ${size * size} values, got ${values.size}" }
    }

    operator fun get(row: Int, col: Int): Double = values[row * size + col]
}

// Motor offline de álgebra linear para matrizes quadradas 2x2 e 3x3
object MatrixEngine {
    private const val EPSILON = 1e-10

    fun add(a: MatrixData, b: MatrixData): MatrixData {
        require(a.size == b.size) { "Matrix sizes must match" }
        return MatrixData(a.size, a.values.zip(b.values) { x, y -> x + y })
    }

    fun subtract(a: MatrixData, b: MatrixData): MatrixData {
        require(a.size == b.size) { "Matrix sizes must match" }
        return MatrixData(a.size, a.values.zip(b.values) { x, y -> x - y })
    }

    fun multiply(a: MatrixData, b: MatrixData): MatrixData {
        require(a.size == b.size) { "Matrix sizes must match" }
        val n = a.size
        val out = MutableList(n * n) { 0.0 }
        for (r in 0 until n) {
            for (c in 0 until n) {
                var sum = 0.0
                for (k in 0 until n) {
                    sum += a[r, k] * b[k, c]
                }
                out[r * n + c] = cleanZero(sum)
            }
        }
        return MatrixData(n, out)
    }

    fun transpose(a: MatrixData): MatrixData {
        val n = a.size
        val out = MutableList(n * n) { 0.0 }
        for (r in 0 until n) {
            for (c in 0 until n) {
                out[c * n + r] = a[r, c]
            }
        }
        return MatrixData(n, out)
    }

    fun trace(a: MatrixData): Double {
        var sum = 0.0
        for (i in 0 until a.size) {
            sum += a[i, i]
        }
        return cleanZero(sum)
    }

    fun determinant(a: MatrixData): Double = when (a.size) {
        2 -> cleanZero(a[0, 0] * a[1, 1] - a[0, 1] * a[1, 0])
        else -> {
            val d = a[0, 0] * (a[1, 1] * a[2, 2] - a[1, 2] * a[2, 1]) -
                a[0, 1] * (a[1, 0] * a[2, 2] - a[1, 2] * a[2, 0]) +
                a[0, 2] * (a[1, 0] * a[2, 1] - a[1, 1] * a[2, 0])
            cleanZero(d)
        }
    }

    // Calcula a inversa via cofatores; retorna null quando a matriz é singular
    fun inverse(a: MatrixData): MatrixData? {
        val det = determinant(a)
        if (abs(det) < EPSILON) return null
        return if (a.size == 2) {
            MatrixData(
                size = 2,
                values = listOf(
                    cleanZero(a[1, 1] / det),
                    cleanZero(-a[0, 1] / det),
                    cleanZero(-a[1, 0] / det),
                    cleanZero(a[0, 0] / det),
                ),
            )
        } else {
            val c00 = a[1, 1] * a[2, 2] - a[1, 2] * a[2, 1]
            val c01 = -(a[1, 0] * a[2, 2] - a[1, 2] * a[2, 0])
            val c02 = a[1, 0] * a[2, 1] - a[1, 1] * a[2, 0]
            val c10 = -(a[0, 1] * a[2, 2] - a[0, 2] * a[2, 1])
            val c11 = a[0, 0] * a[2, 2] - a[0, 2] * a[2, 0]
            val c12 = -(a[0, 0] * a[2, 1] - a[0, 1] * a[2, 0])
            val c20 = a[0, 1] * a[1, 2] - a[0, 2] * a[1, 1]
            val c21 = -(a[0, 0] * a[1, 2] - a[0, 2] * a[1, 0])
            val c22 = a[0, 0] * a[1, 1] - a[0, 1] * a[1, 0]
            // Adjunta é a transposta da matriz de cofatores dividida pelo determinante
            MatrixData(
                size = 3,
                values = listOf(
                    cleanZero(c00 / det), cleanZero(c10 / det), cleanZero(c20 / det),
                    cleanZero(c01 / det), cleanZero(c11 / det), cleanZero(c21 / det),
                    cleanZero(c02 / det), cleanZero(c12 / det), cleanZero(c22 / det),
                ),
            )
        }
    }

    fun formatMatrix(matrix: MatrixData): String = buildString {
        for (r in 0 until matrix.size) {
            if (r > 0) append('\n')
            append("[ ")
            for (c in 0 until matrix.size) {
                if (c > 0) append("  ")
                append(formatNumber(cleanZero(matrix[r, c])))
            }
            append(" ]")
        }
    }

    private fun cleanZero(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v
}
