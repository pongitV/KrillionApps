package com.krillion.calculator.engine

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class BinaryOperator(val symbol: String, val precedence: Int) {
    ADD("+", 1),
    SUB("-", 1),
    MUL("*", 2),
    DIV("/", 2),
    POW("^", 3),
}

enum class MathFunction(val id: String) {
    SIN("sin"),
    COS("cos"),
    TAN("tan"),
    ASIN("asin"),
    ACOS("acos"),
    ATAN("atan"),
    SQRT("sqrt"),
    ABS("abs"),
    LN("ln"),
    LOG("log"),
    EXP("exp");

    companion object {
        fun fromName(name: String): MathFunction? =
            entries.firstOrNull { it.id.equals(name, ignoreCase = true) }
    }
}

enum class AngleMode {
    RAD,
    DEG,
}

sealed interface Expr {
    data class Num(val value: Double) : Expr
    data class Var(val name: String) : Expr
    data class Neg(val inner: Expr) : Expr
    data class BinOp(val op: BinaryOperator, val left: Expr, val right: Expr) : Expr
    data class FuncCall(val fn: MathFunction, val arg: Expr) : Expr
}

fun Expr.containsVariable(name: String): Boolean = when (this) {
    is Expr.Num -> false
    is Expr.Var -> this.name.equals(name, ignoreCase = true)
    is Expr.Neg -> inner.containsVariable(name)
    is Expr.BinOp -> left.containsVariable(name) || right.containsVariable(name)
    is Expr.FuncCall -> arg.containsVariable(name)
}

fun Expr.hasAnyVariable(): Boolean = containsVariable("x") || containsVariable("y")

fun Expr.evaluate(
    x: Double = 0.0,
    y: Double = 0.0,
    angleMode: AngleMode = AngleMode.RAD,
): Double = when (this) {
    is Expr.Num -> value
    is Expr.Var -> when (name.lowercase()) {
        "x" -> x
        "y" -> y
        "pi", "π" -> PI
        "e" -> Math.E
        else -> Double.NaN
    }

    is Expr.Neg -> -inner.evaluate(x, y, angleMode)
    is Expr.BinOp -> {
        val l = left.evaluate(x, y, angleMode)
        val r = right.evaluate(x, y, angleMode)
        when (op) {
            BinaryOperator.ADD -> l + r
            BinaryOperator.SUB -> l - r
            BinaryOperator.MUL -> l * r
            BinaryOperator.DIV -> if (r == 0.0) Double.NaN else l / r
            BinaryOperator.POW -> l.pow(r)
        }
    }

    is Expr.FuncCall -> {
        val v = arg.evaluate(x, y, angleMode)
        val rad = if (angleMode == AngleMode.DEG) Math.toRadians(v) else v
        when (fn) {
            MathFunction.SIN -> sin(rad)
            MathFunction.COS -> cos(rad)
            MathFunction.TAN -> tan(rad)
            MathFunction.ASIN -> {
                val res = asin(v)
                if (angleMode == AngleMode.DEG) Math.toDegrees(res) else res
            }
            MathFunction.ACOS -> {
                val res = acos(v)
                if (angleMode == AngleMode.DEG) Math.toDegrees(res) else res
            }
            MathFunction.ATAN -> {
                val res = atan(v)
                if (angleMode == AngleMode.DEG) Math.toDegrees(res) else res
            }
            MathFunction.SQRT -> if (v < 0.0) Double.NaN else sqrt(v)
            MathFunction.ABS -> abs(v)
            MathFunction.LN -> if (v <= 0.0) Double.NaN else ln(v)
            MathFunction.LOG -> if (v <= 0.0) Double.NaN else log10(v)
            MathFunction.EXP -> exp(v)
        }
    }
}

fun Expr.simplify(): Expr {
    return when (this) {
        is Expr.Num, is Expr.Var -> this
        is Expr.Neg -> {
            val s = inner.simplify()
            when (s) {
                is Expr.Num -> if (s.value == 0.0) Expr.Num(0.0) else Expr.Num(-s.value)
                is Expr.Neg -> s.inner
                else -> Expr.Neg(s)
            }
        }

        is Expr.FuncCall -> {
            val s = arg.simplify()
            if (s is Expr.Num) {
                val evaluated = Expr.FuncCall(fn, s).evaluate()
                if (evaluated.isFinite() && abs(evaluated - evaluated.toLong()) < 1e-12) {
                    Expr.Num(evaluated)
                } else {
                    Expr.FuncCall(fn, s)
                }
            } else {
                Expr.FuncCall(fn, s)
            }
        }

        is Expr.BinOp -> {
            val l = left.simplify()
            val r = right.simplify()
            when (op) {
                BinaryOperator.ADD -> when {
                    l is Expr.Num && r is Expr.Num -> Expr.Num(l.value + r.value)
                    l is Expr.Num && l.value == 0.0 -> r
                    r is Expr.Num && r.value == 0.0 -> l
                    r is Expr.Neg -> Expr.BinOp(BinaryOperator.SUB, l, r.inner).simplify()
                    r is Expr.Num && r.value < 0.0 -> Expr.BinOp(BinaryOperator.SUB, l, Expr.Num(-r.value)).simplify()
                    else -> Expr.BinOp(BinaryOperator.ADD, l, r)
                }

                BinaryOperator.SUB -> when {
                    l is Expr.Num && r is Expr.Num -> Expr.Num(l.value - r.value)
                    r is Expr.Num && r.value == 0.0 -> l
                    l is Expr.Num && l.value == 0.0 -> Expr.Neg(r).simplify()
                    r is Expr.Neg -> Expr.BinOp(BinaryOperator.ADD, l, r.inner).simplify()
                    r is Expr.Num && r.value < 0.0 -> Expr.BinOp(BinaryOperator.ADD, l, Expr.Num(-r.value)).simplify()
                    else -> Expr.BinOp(BinaryOperator.SUB, l, r)
                }

                BinaryOperator.MUL -> when {
                    l is Expr.Num && r is Expr.Num -> Expr.Num(l.value * r.value)
                    l is Expr.Num && l.value == 0.0 -> Expr.Num(0.0)
                    r is Expr.Num && r.value == 0.0 -> Expr.Num(0.0)
                    l is Expr.Num && l.value == 1.0 -> r
                    r is Expr.Num && r.value == 1.0 -> l
                    l is Expr.Num && l.value == -1.0 -> Expr.Neg(r).simplify()
                    r is Expr.Num && r.value == -1.0 -> Expr.Neg(l).simplify()
                    // Normalize constant to left when multiplying constant * (constant * expr)
                    l is Expr.Num && r is Expr.BinOp && r.op == BinaryOperator.MUL && r.left is Expr.Num -> {
                        Expr.BinOp(BinaryOperator.MUL, Expr.Num(l.value * r.left.value), r.right).simplify()
                    }
                    r is Expr.Num && l !is Expr.Num -> Expr.BinOp(BinaryOperator.MUL, r, l).simplify()
                    else -> Expr.BinOp(BinaryOperator.MUL, l, r)
                }

                BinaryOperator.DIV -> when {
                    l is Expr.Num && l.value == 0.0 -> Expr.Num(0.0)
                    r is Expr.Num && r.value == 1.0 -> l
                    r is Expr.Num && r.value == -1.0 -> Expr.Neg(l).simplify()
                    l is Expr.Num && r is Expr.Num && r.value != 0.0 -> Expr.Num(l.value / r.value)
                    else -> Expr.BinOp(BinaryOperator.DIV, l, r)
                }

                BinaryOperator.POW -> when {
                    r is Expr.Num && r.value == 0.0 -> Expr.Num(1.0)
                    r is Expr.Num && r.value == 1.0 -> l
                    l is Expr.Num && l.value == 0.0 -> Expr.Num(0.0)
                    l is Expr.Num && l.value == 1.0 -> Expr.Num(1.0)
                    l is Expr.Num && r is Expr.Num -> Expr.Num(l.value.pow(r.value))
                    else -> Expr.BinOp(BinaryOperator.POW, l, r)
                }
            }
        }
    }
}

fun Expr.toPrettyString(parentPrecedence: Int = 0): String = when (this) {
    is Expr.Num -> formatNumber(value)
    is Expr.Var -> name
    is Expr.Neg -> {
        val innerStr = when (inner) {
            is Expr.BinOp -> "(${inner.toPrettyString(0)})"
            else -> inner.toPrettyString(4)
        }
        "-$innerStr"
    }

    is Expr.FuncCall -> "${fn.id}(${arg.toPrettyString(0)})"
    is Expr.BinOp -> {
        val prec = op.precedence
        val leftStr = left.toPrettyString(prec)
        val rightPrec = if (op == BinaryOperator.SUB || op == BinaryOperator.DIV || op == BinaryOperator.POW) {
            prec + 1
        } else {
            prec
        }
        val rightStr = right.toPrettyString(rightPrec)
        val raw = when (op) {
            BinaryOperator.ADD -> "$leftStr + $rightStr"
            BinaryOperator.SUB -> "$leftStr - $rightStr"
            BinaryOperator.MUL -> {
                if (left is Expr.Num && (right is Expr.Var || right is Expr.FuncCall)) {
                    "$leftStr$rightStr"
                } else {
                    "$leftStr * $rightStr"
                }
            }

            BinaryOperator.DIV -> "$leftStr / $rightStr"
            BinaryOperator.POW -> "$leftStr^$rightStr"
        }
        if (prec < parentPrecedence) "($raw)" else raw
    }
}

fun formatNumber(value: Double): String {
    if (value.isNaN()) return "NaN"
    if (value.isInfinite()) return if (value > 0) "∞" else "-∞"
    val cleanZero = if (abs(value) < 1e-12) 0.0 else value
    val roundedLong = cleanZero.toLong()
    if (abs(cleanZero - roundedLong) < 1e-10 && abs(cleanZero) < 1e14) {
        return roundedLong.toString()
    }
    if (abs(cleanZero) >= 1e12 || (abs(cleanZero) > 0 && abs(cleanZero) < 1e-7)) {
        return "%.6e".format(java.util.Locale.US, cleanZero)
    }
    val bd = BigDecimal.valueOf(cleanZero).setScale(8, RoundingMode.HALF_UP).stripTrailingZeros()
    return bd.toPlainString()
}

private enum class TokenType {
    NUMBER,
    IDENT,
    PLUS,
    MINUS,
    MUL,
    DIV,
    POW,
    PERCENT,
    LPAREN,
    RPAREN,
}

private data class Token(
    val type: TokenType,
    val text: String,
    val number: Double = 0.0,
)

object MathParser {

    fun parse(rawInput: String): Expr {
        val tokens = insertImplicitMultiplication(tokenize(rawInput))
        if (tokens.isEmpty()) {
            throw IllegalArgumentException("Empty expression")
        }
        val parser = RecursiveDescentParser(tokens)
        val expr = parser.parseExpression()
        if (parser.hasMore()) {
            throw IllegalArgumentException("Unexpected token: ${parser.peek().text}")
        }
        return expr
    }

    private fun tokenize(input: String): List<Token> {
        val normalized = input
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('√', '√')
            .replace(',', '.')
        val out = mutableListOf<Token>()
        var i = 0
        while (i < normalized.length) {
            val ch = normalized[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var seenDot = ch == '.'
                    i++
                    while (i < normalized.length) {
                        val c = normalized[i]
                        if (c.isDigit()) {
                            i++
                        } else if (c == '.' && !seenDot) {
                            seenDot = true
                            i++
                        } else {
                            break
                        }
                    }
                    val text = normalized.substring(start, i)
                    val num = text.toDoubleOrNull()
                        ?: throw IllegalArgumentException("Invalid number: $text")
                    out.add(Token(TokenType.NUMBER, text, num))
                }

                ch == 'π' -> {
                    out.add(Token(TokenType.IDENT, "pi"))
                    i++
                }

                ch == '√' -> {
                    out.add(Token(TokenType.IDENT, "sqrt"))
                    i++
                }

                ch.isLetter() -> {
                    val start = i
                    i++
                    while (i < normalized.length && normalized[i].isLetterOrDigit()) {
                        i++
                    }
                    val word = normalized.substring(start, i)
                    out.add(Token(TokenType.IDENT, word))
                }

                ch == '+' -> {
                    out.add(Token(TokenType.PLUS, "+"))
                    i++
                }

                ch == '-' -> {
                    out.add(Token(TokenType.MINUS, "-"))
                    i++
                }

                ch == '*' -> {
                    out.add(Token(TokenType.MUL, "*"))
                    i++
                }

                ch == '/' -> {
                    out.add(Token(TokenType.DIV, "/"))
                    i++
                }

                ch == '^' -> {
                    out.add(Token(TokenType.POW, "^"))
                    i++
                }

                ch == '%' -> {
                    out.add(Token(TokenType.PERCENT, "%"))
                    i++
                }

                ch == '(' -> {
                    out.add(Token(TokenType.LPAREN, "("))
                    i++
                }

                ch == ')' -> {
                    out.add(Token(TokenType.RPAREN, ")"))
                    i++
                }

                else -> throw IllegalArgumentException("Invalid character: $ch")
            }
        }
        return out
    }

    private fun isValueEnd(token: Token): Boolean = when (token.type) {
        TokenType.NUMBER, TokenType.RPAREN, TokenType.PERCENT -> true
        TokenType.IDENT -> MathFunction.fromName(token.text) == null
        else -> false
    }

    private fun isValueStart(token: Token): Boolean = when (token.type) {
        TokenType.NUMBER, TokenType.LPAREN, TokenType.IDENT -> true
        else -> false
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.size < 2) return tokens
        val result = ArrayList<Token>(tokens.size + 4)
        for (i in tokens.indices) {
            val current = tokens[i]
            result.add(current)
            if (i + 1 < tokens.size) {
                val next = tokens[i + 1]
                if (isValueEnd(current) && isValueStart(next)) {
                    result.add(Token(TokenType.MUL, "*"))
                }
            }
        }
        return result
    }

    private class RecursiveDescentParser(private val tokens: List<Token>) {
        private var pos = 0

        fun hasMore(): Boolean = pos < tokens.size
        fun peek(): Token = tokens[pos]

        fun parseExpression(): Expr {
            var left = parseTerm()
            while (hasMore()) {
                when (peek().type) {
                    TokenType.PLUS -> {
                        pos++
                        left = Expr.BinOp(BinaryOperator.ADD, left, parseTerm())
                    }

                    TokenType.MINUS -> {
                        pos++
                        left = Expr.BinOp(BinaryOperator.SUB, left, parseTerm())
                    }

                    else -> break
                }
            }
            return left
        }

        private fun parseTerm(): Expr {
            var left = parsePower()
            while (hasMore()) {
                when (peek().type) {
                    TokenType.MUL -> {
                        pos++
                        left = Expr.BinOp(BinaryOperator.MUL, left, parsePower())
                    }

                    TokenType.DIV -> {
                        pos++
                        left = Expr.BinOp(BinaryOperator.DIV, left, parsePower())
                    }

                    else -> break
                }
            }
            return left
        }

        private fun parsePower(): Expr {
            val base = parseUnary()
            if (hasMore() && peek().type == TokenType.POW) {
                pos++
                val exponent = parsePower()
                return Expr.BinOp(BinaryOperator.POW, base, exponent)
            }
            return base
        }

        private fun parseUnary(): Expr {
            if (hasMore()) {
                if (peek().type == TokenType.MINUS) {
                    pos++
                    return Expr.Neg(parseUnary())
                }
                if (peek().type == TokenType.PLUS) {
                    pos++
                    return parseUnary()
                }
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Expr {
            var expr = parsePrimary()
            while (hasMore() && peek().type == TokenType.PERCENT) {
                pos++
                expr = Expr.BinOp(BinaryOperator.DIV, expr, Expr.Num(100.0))
            }
            return expr
        }

        private fun parsePrimary(): Expr {
            if (!hasMore()) {
                throw IllegalArgumentException("Unexpected end of expression")
            }
            val token = tokens[pos++]
            return when (token.type) {
                TokenType.NUMBER -> Expr.Num(token.number)
                TokenType.LPAREN -> {
                    val inner = parseExpression()
                    if (!hasMore() || peek().type != TokenType.RPAREN) {
                        throw IllegalArgumentException("Missing closing parenthesis")
                    }
                    pos++
                    inner
                }

                TokenType.IDENT -> {
                    val fn = MathFunction.fromName(token.text)
                    if (fn != null) {
                        val arg = if (hasMore() && peek().type == TokenType.LPAREN) {
                            pos++
                            val inner = parseExpression()
                            if (!hasMore() || peek().type != TokenType.RPAREN) {
                                throw IllegalArgumentException("Missing closing parenthesis")
                            }
                            pos++
                            inner
                        } else {
                            parseUnary()
                        }
                        Expr.FuncCall(fn, arg)
                    } else {
                        when (token.text.lowercase()) {
                            "pi" -> Expr.Num(PI)
                            "e" -> Expr.Num(Math.E)
                            "x" -> Expr.Var("x")
                            "y" -> Expr.Var("y")
                            else -> throw IllegalArgumentException("Unknown symbol: ${token.text}")
                        }
                    }
                }

                else -> throw IllegalArgumentException("Unexpected token: ${token.text}")
            }
        }
    }
}
