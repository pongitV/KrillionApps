package com.krillion.calculator.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class MathEngineTest {

    @Test
    fun parsesAndEvaluatesImplicitMultiplication() {
        val expr = MathParser.parse("2x + 3(x + 1)")
        assertEquals(13.0, expr.evaluate(x = 2.0), 1e-9)

        val trig = MathParser.parse("2sin(pi / 2) + e^0")
        assertEquals(3.0, trig.evaluate(), 1e-9)

        assertEquals(1.0, MathParser.parse("sin(90)").evaluate(angleMode = AngleMode.DEG), 1e-9)
        assertEquals(90.0, MathParser.parse("asin(1)").evaluate(angleMode = AngleMode.DEG), 1e-9)
    }

    @Test
    fun computesSymbolicDerivativeAccurately() {
        val expr = MathParser.parse("x^3 + 2x^2 - 5x + 7")
        val deriv = CalculusEngine.differentiate(expr)
        // f'(2) = 3(4) + 4(2) - 5 = 15
        assertEquals(15.0, deriv.evaluate(x = 2.0), 1e-9)

        val sinDeriv = CalculusEngine.differentiate(MathParser.parse("sin(2x)"))
        // d/dx sin(2x) = 2*cos(2x), at x=0 -> 2.0
        assertEquals(2.0, sinDeriv.evaluate(x = 0.0), 1e-9)
    }

    @Test
    fun computesSymbolicAndDefiniteIntegrals() {
        val expr = MathParser.parse("3x^2")
        val antideriv = CalculusEngine.indefiniteIntegral(expr)
        assertNotNull(antideriv)
        // ∫[0, 2] 3x^2 dx = x^3 |_0^2 = 8
        assertEquals(8.0, CalculusEngine.definiteIntegral(expr, 0.0, 2.0), 1e-6)
    }

    @Test
    fun solvesFirstOrderOdeWithRk4() {
        // dy/dx = y, y(0) = 1 -> y(1) = e
        val ode = MathParser.parse("y")
        val solution = CalculusEngine.solveOdeRk4(ode, x0 = 0.0, y0 = 1.0, targetX = 1.0, steps = 100)
        assertEquals(Math.E, solution.finalY, 1e-6)
    }

    @Test
    fun expandsTaylorSeriesAndFindsRoots() {
        // Taylor series of exp(x) around 0 order 5 at x = 1 ≈ 2.716667
        val expSeries = CalculusEngine.taylorSeries(MathParser.parse("exp(x)"), center = 0.0, order = 5, evalX = 1.0)
        assertEquals(2.71666667, expSeries.evaluatedAtX!!, 1e-5)

        // Roots of x^2 - 4 on [-5, 5] -> -2 and 2
        val roots = CalculusEngine.findRoots(MathParser.parse("x^2 - 4"), minX = -5.0, maxX = 5.0)
        assertEquals(2, roots.size)
        assertEquals(-2.0, roots[0], 1e-4)
        assertEquals(2.0, roots[1], 1e-4)
        assertTrue(PI > 3.0)
    }
}
