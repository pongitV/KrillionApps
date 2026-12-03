package com.krillion.calculator.engine

import kotlin.math.abs

enum class SolverMode {
    DERIVATIVE,
    INTEGRAL,
    DIFFERENTIAL,
    SERIES,
    ROOTS_LIMITS,
}

data class OdeStepPoint(
    val x: Double,
    val y: Double,
)

data class OdeSolution(
    val finalY: Double,
    val points: List<OdeStepPoint>,
)

data class SeriesResult(
    val polynomialExpr: Expr,
    val polynomialText: String,
    val evaluatedAtX: Double?,
)

data class LimitResult(
    val leftValue: Double,
    val rightValue: Double,
    val estimatedValue: Double,
)

object CalculusEngine {

    /**
     * Computes exact symbolic derivative d/dx [expr] and simplifies the result.
     */
    fun differentiate(expr: Expr, variable: String = "x"): Expr {
        return differentiateRaw(expr, variable).simplify()
    }

    private fun differentiateRaw(expr: Expr, variable: String): Expr = when (expr) {
        is Expr.Num -> Expr.Num(0.0)
        is Expr.Var -> if (expr.name.equals(variable, ignoreCase = true)) {
            Expr.Num(1.0)
        } else {
            Expr.Num(0.0)
        }

        is Expr.Neg -> Expr.Neg(differentiateRaw(expr.inner, variable))
        is Expr.BinOp -> when (expr.op) {
            BinaryOperator.ADD -> Expr.BinOp(
                BinaryOperator.ADD,
                differentiateRaw(expr.left, variable),
                differentiateRaw(expr.right, variable),
            )

            BinaryOperator.SUB -> Expr.BinOp(
                BinaryOperator.SUB,
                differentiateRaw(expr.left, variable),
                differentiateRaw(expr.right, variable),
            )

            BinaryOperator.MUL -> Expr.BinOp(
                BinaryOperator.ADD,
                Expr.BinOp(BinaryOperator.MUL, differentiateRaw(expr.left, variable), expr.right),
                Expr.BinOp(BinaryOperator.MUL, expr.left, differentiateRaw(expr.right, variable)),
            )

            BinaryOperator.DIV -> Expr.BinOp(
                BinaryOperator.DIV,
                Expr.BinOp(
                    BinaryOperator.SUB,
                    Expr.BinOp(BinaryOperator.MUL, differentiateRaw(expr.left, variable), expr.right),
                    Expr.BinOp(BinaryOperator.MUL, expr.left, differentiateRaw(expr.right, variable)),
                ),
                Expr.BinOp(BinaryOperator.POW, expr.right, Expr.Num(2.0)),
            )

            BinaryOperator.POW -> {
                val u = expr.left
                val v = expr.right
                val du = differentiateRaw(u, variable)
                if (!v.containsVariable(variable)) {
                    // Power rule: v * u^(v-1) * u'
                    Expr.BinOp(
                        BinaryOperator.MUL,
                        Expr.BinOp(
                            BinaryOperator.MUL,
                            v,
                            Expr.BinOp(
                                BinaryOperator.POW,
                                u,
                                Expr.BinOp(BinaryOperator.SUB, v, Expr.Num(1.0)),
                            ),
                        ),
                        du,
                    )
                } else if (!u.containsVariable(variable)) {
                    // Exponential rule: u^v * ln(u) * v'
                    val dv = differentiateRaw(v, variable)
                    Expr.BinOp(
                        BinaryOperator.MUL,
                        Expr.BinOp(BinaryOperator.MUL, expr, Expr.FuncCall(MathFunction.LN, u)),
                        dv,
                    )
                } else {
                    // General u(x)^v(x) = u^v * (v'*ln(u) + v*u'/u)
                    val dv = differentiateRaw(v, variable)
                    val term1 = Expr.BinOp(BinaryOperator.MUL, dv, Expr.FuncCall(MathFunction.LN, u))
                    val term2 = Expr.BinOp(
                        BinaryOperator.DIV,
                        Expr.BinOp(BinaryOperator.MUL, v, du),
                        u,
                    )
                    Expr.BinOp(
                        BinaryOperator.MUL,
                        expr,
                        Expr.BinOp(BinaryOperator.ADD, term1, term2),
                    )
                }
            }
        }

        is Expr.FuncCall -> {
            val u = expr.arg
            val du = differentiateRaw(u, variable)
            val outerDerivative: Expr = when (expr.fn) {
                MathFunction.SIN -> Expr.FuncCall(MathFunction.COS, u)
                MathFunction.COS -> Expr.Neg(Expr.FuncCall(MathFunction.SIN, u))
                MathFunction.TAN -> Expr.BinOp(
                    BinaryOperator.DIV,
                    Expr.Num(1.0),
                    Expr.BinOp(BinaryOperator.POW, Expr.FuncCall(MathFunction.COS, u), Expr.Num(2.0)),
                )

                MathFunction.ASIN -> Expr.BinOp(
                    BinaryOperator.DIV,
                    Expr.Num(1.0),
                    Expr.FuncCall(
                        MathFunction.SQRT,
                        Expr.BinOp(BinaryOperator.SUB, Expr.Num(1.0), Expr.BinOp(BinaryOperator.POW, u, Expr.Num(2.0))),
                    ),
                )

                MathFunction.ACOS -> Expr.Neg(
                    Expr.BinOp(
                        BinaryOperator.DIV,
                        Expr.Num(1.0),
                        Expr.FuncCall(
                            MathFunction.SQRT,
                            Expr.BinOp(BinaryOperator.SUB, Expr.Num(1.0), Expr.BinOp(BinaryOperator.POW, u, Expr.Num(2.0))),
                        ),
                    ),
                )

                MathFunction.ATAN -> Expr.BinOp(
                    BinaryOperator.DIV,
                    Expr.Num(1.0),
                    Expr.BinOp(BinaryOperator.ADD, Expr.Num(1.0), Expr.BinOp(BinaryOperator.POW, u, Expr.Num(2.0))),
                )

                MathFunction.SQRT -> Expr.BinOp(
                    BinaryOperator.DIV,
                    Expr.Num(1.0),
                    Expr.BinOp(BinaryOperator.MUL, Expr.Num(2.0), Expr.FuncCall(MathFunction.SQRT, u)),
                )

                MathFunction.ABS -> Expr.BinOp(
                    BinaryOperator.DIV,
                    u,
                    Expr.FuncCall(MathFunction.ABS, u),
                )

                MathFunction.LN -> Expr.BinOp(BinaryOperator.DIV, Expr.Num(1.0), u)
                MathFunction.LOG -> Expr.BinOp(
                    BinaryOperator.DIV,
                    Expr.Num(1.0),
                    Expr.BinOp(BinaryOperator.MUL, u, Expr.FuncCall(MathFunction.LN, Expr.Num(10.0))),
                )

                MathFunction.EXP -> Expr.FuncCall(MathFunction.EXP, u)
            }
            Expr.BinOp(BinaryOperator.MUL, outerDerivative, du)
        }
    }

    /**
     * Symbolic antiderivative for common elementary forms (polynomials, sums, sin, cos, exp, 1/x).
     * Returns null when the expression requires numerical integration.
     */
    fun indefiniteIntegral(expr: Expr, variable: String = "x"): Expr? {
        return indefiniteIntegralRaw(expr.simplify(), variable)?.simplify()
    }

    private fun indefiniteIntegralRaw(expr: Expr, variable: String): Expr? = when (expr) {
        is Expr.Num -> Expr.BinOp(BinaryOperator.MUL, expr, Expr.Var(variable))
        is Expr.Var -> if (expr.name.equals(variable, ignoreCase = true)) {
            Expr.BinOp(
                BinaryOperator.DIV,
                Expr.BinOp(BinaryOperator.POW, Expr.Var(variable), Expr.Num(2.0)),
                Expr.Num(2.0),
            )
        } else {
            Expr.BinOp(BinaryOperator.MUL, expr, Expr.Var(variable))
        }

        is Expr.Neg -> indefiniteIntegralRaw(expr.inner, variable)?.let { Expr.Neg(it) }
        is Expr.BinOp -> when (expr.op) {
            BinaryOperator.ADD -> {
                val l = indefiniteIntegralRaw(expr.left, variable)
                val r = indefiniteIntegralRaw(expr.right, variable)
                if (l != null && r != null) Expr.BinOp(BinaryOperator.ADD, l, r) else null
            }

            BinaryOperator.SUB -> {
                val l = indefiniteIntegralRaw(expr.left, variable)
                val r = indefiniteIntegralRaw(expr.right, variable)
                if (l != null && r != null) Expr.BinOp(BinaryOperator.SUB, l, r) else null
            }

            BinaryOperator.MUL -> when {
                !expr.left.containsVariable(variable) -> {
                    indefiniteIntegralRaw(expr.right, variable)?.let {
                        Expr.BinOp(BinaryOperator.MUL, expr.left, it)
                    }
                }

                !expr.right.containsVariable(variable) -> {
                    indefiniteIntegralRaw(expr.left, variable)?.let {
                        Expr.BinOp(BinaryOperator.MUL, expr.right, it)
                    }
                }

                else -> null
            }

            BinaryOperator.DIV -> when {
                !expr.right.containsVariable(variable) -> {
                    indefiniteIntegralRaw(expr.left, variable)?.let {
                        Expr.BinOp(BinaryOperator.DIV, it, expr.right)
                    }
                }

                !expr.left.containsVariable(variable) &&
                    expr.right is Expr.Var &&
                    expr.right.name.equals(variable, ignoreCase = true) -> {
                    Expr.BinOp(
                        BinaryOperator.MUL,
                        expr.left,
                        Expr.FuncCall(MathFunction.LN, Expr.FuncCall(MathFunction.ABS, expr.right)),
                    )
                }

                else -> null
            }

            BinaryOperator.POW -> {
                if (expr.left is Expr.Var &&
                    expr.left.name.equals(variable, ignoreCase = true) &&
                    expr.right is Expr.Num
                ) {
                    val n = expr.right.value
                    if (abs(n + 1.0) < 1e-12) {
                        Expr.FuncCall(MathFunction.LN, Expr.FuncCall(MathFunction.ABS, expr.left))
                    } else {
                        val nextPow = n + 1.0
                        Expr.BinOp(
                            BinaryOperator.DIV,
                            Expr.BinOp(BinaryOperator.POW, expr.left, Expr.Num(nextPow)),
                            Expr.Num(nextPow),
                        )
                    }
                } else {
                    null
                }
            }
        }

        is Expr.FuncCall -> {
            val arg = expr.arg
            if (arg is Expr.Var && arg.name.equals(variable, ignoreCase = true)) {
                when (expr.fn) {
                    MathFunction.SIN -> Expr.Neg(Expr.FuncCall(MathFunction.COS, arg))
                    MathFunction.COS -> Expr.FuncCall(MathFunction.SIN, arg)
                    MathFunction.EXP -> Expr.FuncCall(MathFunction.EXP, arg)
                    else -> null
                }
            } else {
                null
            }
        }
    }

    /**
     * Numerical definite integral via composite Simpson's rule on [a, b].
     */
    fun definiteIntegral(expr: Expr, a: Double, b: Double, intervals: Int = 1000): Double {
        if (a == b) return 0.0
        val n = if (intervals % 2 == 0) intervals else intervals + 1
        val h = (b - a) / n
        var sum = expr.evaluate(x = a) + expr.evaluate(x = b)
        for (i in 1 until n) {
            val x = a + i * h
            val weight = if (i % 2 == 0) 2.0 else 4.0
            sum += weight * expr.evaluate(x = x)
        }
        return sum * h / 3.0
    }

    /**
     * Solves first-order ODE dy/dx = f(x, y) from (x0, y0) to targetX using 4th-order Runge-Kutta.
     */
    fun solveOdeRk4(
        expr: Expr,
        x0: Double,
        y0: Double,
        targetX: Double,
        steps: Int = 100,
    ): OdeSolution {
        val safeSteps = steps.coerceIn(10, 2000)
        if (x0 == targetX) {
            return OdeSolution(y0, listOf(OdeStepPoint(x0, y0)))
        }
        val h = (targetX - x0) / safeSteps
        var x = x0
        var y = y0
        val sampleInterval = (safeSteps / 8).coerceAtLeast(1)
        val points = mutableListOf(OdeStepPoint(x, y))

        for (step in 1..safeSteps) {
            val k1 = expr.evaluate(x = x, y = y)
            val k2 = expr.evaluate(x = x + h / 2.0, y = y + h * k1 / 2.0)
            val k3 = expr.evaluate(x = x + h / 2.0, y = y + h * k2 / 2.0)
            val k4 = expr.evaluate(x = x + h, y = y + h * k3)
            y += (h / 6.0) * (k1 + 2.0 * k2 + 2.0 * k3 + k4)
            x = x0 + step * h
            if (step % sampleInterval == 0 || step == safeSteps) {
                points.add(OdeStepPoint(x, y))
            }
        }
        return OdeSolution(finalY = y, points = points)
    }

    /**
     * Generates a Taylor polynomial expansion of [expr] around [center] up to [order].
     */
    fun taylorSeries(
        expr: Expr,
        center: Double,
        order: Int,
        evalX: Double? = null,
    ): SeriesResult {
        val safeOrder = order.coerceIn(0, 8)
        var currentDerivative = expr.simplify()
        var factorial = 1.0
        var poly: Expr? = null

        for (n in 0..safeOrder) {
            if (n > 0) {
                factorial *= n
                currentDerivative = differentiate(currentDerivative, "x")
            }
            val derivAtCenter = currentDerivative.evaluate(x = center)
            val coeff = derivAtCenter / factorial
            if (coeff.isFinite() && abs(coeff) > 1e-10) {
                val baseFactor = if (abs(center) < 1e-12) {
                    Expr.Var("x")
                } else {
                    Expr.BinOp(BinaryOperator.SUB, Expr.Var("x"), Expr.Num(center))
                }
                val term = when (n) {
                    0 -> Expr.Num(coeff)
                    1 -> Expr.BinOp(BinaryOperator.MUL, Expr.Num(coeff), baseFactor)
                    else -> Expr.BinOp(
                        BinaryOperator.MUL,
                        Expr.Num(coeff),
                        Expr.BinOp(BinaryOperator.POW, baseFactor, Expr.Num(n.toDouble())),
                    )
                }.simplify()
                poly = if (poly == null) {
                    term
                } else {
                    Expr.BinOp(BinaryOperator.ADD, poly, term).simplify()
                }
            }
        }

        val finalPoly = poly ?: Expr.Num(0.0)
        val evaluated = evalX?.let { finalPoly.evaluate(x = it) }
        return SeriesResult(
            polynomialExpr = finalPoly,
            polynomialText = finalPoly.toPrettyString(),
            evaluatedAtX = evaluated,
        )
    }

    /**
     * Evaluates finite summation ∑ f(k) for integer k from [startK] to [endK].
     */
    fun finiteSum(expr: Expr, startK: Int, endK: Int): Double {
        if (startK > endK) return 0.0
        var total = 0.0
        for (k in startK..endK) {
            total += expr.evaluate(x = k.toDouble())
        }
        return total
    }

    /**
     * Scans [minX, maxX] and refines real roots via bisection.
     */
    fun findRoots(
        expr: Expr,
        minX: Double,
        maxX: Double,
        samples: Int = 400,
    ): List<Double> {
        if (minX >= maxX) return emptyList()
        val roots = mutableListOf<Double>()
        val step = (maxX - minX) / samples
        var prevX = minX
        var prevY = expr.evaluate(x = prevX)

        for (i in 1..samples) {
            val curX = minX + i * step
            val curY = expr.evaluate(x = curX)
            if (prevY.isFinite() && abs(prevY) < 1e-9) {
                addDistinctRoot(roots, prevX)
            } else if (prevY.isFinite() && curY.isFinite() && prevY * curY < 0.0) {
                var a = prevX
                var b = curX
                var fa = prevY
                repeat(48) {
                    val mid = 0.5 * (a + b)
                    val fmid = expr.evaluate(x = mid)
                    if (!fmid.isFinite()) return@repeat
                    if (abs(fmid) < 1e-12) {
                        a = mid
                        b = mid
                        return@repeat
                    }
                    if (fa * fmid <= 0.0) {
                        b = mid
                    } else {
                        a = mid
                        fa = fmid
                    }
                }
                addDistinctRoot(roots, 0.5 * (a + b))
            }
            prevX = curX
            prevY = curY
        }
        return roots
    }

    private fun addDistinctRoot(roots: MutableList<Double>, candidate: Double) {
        val clean = if (abs(candidate) < 1e-9) 0.0 else candidate
        if (roots.none { abs(it - clean) < 1e-4 }) {
            roots.add(clean)
        }
    }

    /**
     * Estimates two-sided limit as x -> approachA.
     */
    fun estimateLimit(expr: Expr, approachA: Double): LimitResult {
        val delta = 1e-6
        val left = expr.evaluate(x = approachA - delta)
        val right = expr.evaluate(x = approachA + delta)
        val estimated = if (left.isFinite() && right.isFinite() && abs(left - right) < 1e-3) {
            0.5 * (left + right)
        } else {
            Double.NaN
        }
        return LimitResult(leftValue = left, rightValue = right, estimatedValue = estimated)
    }
}
