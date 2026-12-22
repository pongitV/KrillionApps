package com.krillion.calculator

import com.krillion.calculator.engine.MatrixData
import com.krillion.calculator.engine.MatrixEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MatrixEngineTest {
    @Test
    fun operations2x2_matchExpectedValues() {
        val a = MatrixData(2, listOf(1.0, 2.0, 3.0, 4.0))
        val b = MatrixData(2, listOf(5.0, 6.0, 7.0, 8.0))

        assertEquals(listOf(6.0, 8.0, 10.0, 12.0), MatrixEngine.add(a, b).values)
        assertEquals(listOf(-4.0, -4.0, -4.0, -4.0), MatrixEngine.subtract(a, b).values)
        assertEquals(listOf(19.0, 22.0, 43.0, 50.0), MatrixEngine.multiply(a, b).values)
        assertEquals(listOf(1.0, 3.0, 2.0, 4.0), MatrixEngine.transpose(a).values)
        assertEquals(5.0, MatrixEngine.trace(a), 1e-9)
        assertEquals(-2.0, MatrixEngine.determinant(a), 1e-9)

        val inv = MatrixEngine.inverse(a)
        assertNotNull(inv)
        val prod = MatrixEngine.multiply(a, inv!!)
        assertEquals(1.0, prod[0, 0], 1e-9)
        assertEquals(0.0, prod[0, 1], 1e-9)
        assertEquals(0.0, prod[1, 0], 1e-9)
        assertEquals(1.0, prod[1, 1], 1e-9)
    }

    @Test
    fun operations3x3_inverseAndSingularCheck() {
        val a = MatrixData(
            size = 3,
            values = listOf(
                2.0, 1.0, 1.0,
                1.0, 3.0, 2.0,
                1.0, 0.0, 0.0,
            ),
        )
        assertEquals(-1.0, MatrixEngine.determinant(a), 1e-9)
        assertEquals(5.0, MatrixEngine.trace(a), 1e-9)

        val inv = MatrixEngine.inverse(a)
        assertNotNull(inv)
        val id = MatrixEngine.multiply(a, inv!!)
        for (r in 0 until 3) {
            for (c in 0 until 3) {
                assertEquals(if (r == c) 1.0 else 0.0, id[r, c], 1e-9)
            }
        }

        val singular = MatrixData(
            size = 3,
            values = listOf(
                1.0, 2.0, 3.0,
                4.0, 5.0, 6.0,
                7.0, 8.0, 9.0,
            ),
        )
        assertEquals(0.0, MatrixEngine.determinant(singular), 1e-9)
        assertNull(MatrixEngine.inverse(singular))
        assertTrue(MatrixEngine.formatMatrix(a).contains("[ 2  1  1 ]"))
    }
}
