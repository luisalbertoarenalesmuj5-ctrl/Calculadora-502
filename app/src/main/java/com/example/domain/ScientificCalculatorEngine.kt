package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

sealed class CalcEvalResult {
    data class Success(val formatted: String) : CalcEvalResult()
    data class Error(val message: String) : CalcEvalResult()
}

object ScientificCalculatorEngine {

    fun evaluate(rawExpression: String, isDegreeMode: Boolean): CalcEvalResult {
        val cleaned = rawExpression.trim()
        if (cleaned.isEmpty()) return CalcEvalResult.Success("0")

        return try {
            val balanced = autoCloseParentheses(cleaned)
            val parser = ExpressionParser(balanced, isDegreeMode)
            val value = parser.parse()
            if (value.isNaN() || value.isInfinite()) {
                CalcEvalResult.Error("Error matemático")
            } else {
                CalcEvalResult.Success(formatResult(value))
            }
        } catch (e: ArithmeticException) {
            CalcEvalResult.Error(e.message ?: "Error aritmético")
        } catch (_: Exception) {
            CalcEvalResult.Error("Expresión inválida")
        }
    }

    private fun autoCloseParentheses(expr: String): String {
        val opens = expr.count { it == '(' }
        val closes = expr.count { it == ')' }
        return if (opens > closes) expr + ")".repeat(opens - closes) else expr
    }

    fun formatResult(value: Double): String {
        if (abs(value) < 1e-12) return "0"
        if (abs(value) >= 1e12 || (abs(value) < 1e-8 && value != 0.0)) {
            return String.format(java.util.Locale.US, "%.6E", value)
                .replace(Regex("(\\.\\d*?[1-9])0+E"), "$1E")
                .replace(".000000E", "E")
        }
        val bd = BigDecimal(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain = bd.toPlainString()
        return if (plain == "-0") "0" else plain
    }

    private class ExpressionParser(
        private val input: String,
        private val isDegreeMode: Boolean
    ) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            pos++
            ch = if (pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            while (ch == ' '.code) nextChar()
            if (pos < input.length) throw IllegalArgumentException("Unexpected char: ${ch.toChar()}")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> {
                        val right = parseTermWithPercent(x)
                        x += right
                    }
                    eat('-'.code) || eat('−'.code) -> {
                        val right = parseTermWithPercent(x)
                        x -= right
                    }
                    else -> return x
                }
            }
        }

        private fun parseTermWithPercent(leftBase: Double): Double {
            // Check if the term ends with a standalone percentage relative to leftBase
            val savedPos = pos
            val savedCh = ch
            val value = parseTerm()
            // Note: parsePostfix already divides by 100 for `%`; if user wrote A + B%,
            // in standard calculators A + B% means A + (A * B / 100).
            // Let's detect if a simple `number%` token was just parsed without * or /:
            val slice = input.substring(savedPos.coerceAtLeast(0), pos.coerceAtMost(input.length)).trim()
            val isSimplePercent = slice.endsWith("%") &&
                !slice.contains("*") && !slice.contains("×") &&
                !slice.contains("/") && !slice.contains("÷") &&
                !slice.contains("(")
            return if (isSimplePercent) {
                leftBase * value
            } else {
                value
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) || eat('×'.code) -> x *= parseFactor()
                    eat('/'.code) || eat('÷'.code) -> {
                        val divisor = parseFactor()
                        if (abs(divisor) < 1e-15) throw ArithmeticException("No se puede dividir entre 0")
                        x /= divisor
                    }
                    // Implicit multiplication when followed by '(' or function or constant
                    isImplicitMultiplicationStart() -> x *= parseFactor()
                    else -> return x
                }
            }
        }

        private fun isImplicitMultiplicationStart(): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == -1) return false
            val c = ch.toChar()
            return c == '(' || c == 'π' || c == '√' || (c in 'a'..'z' && c != 'e' || c == 'e')
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code) || eat('−'.code)) return -parseFactor()

            var x: Double
            val startPos = pos

            when {
                eat('('.code) -> {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Falta paréntesis")
                }
                eat('√'.code) -> {
                    val inner = parseFactor()
                    if (inner < 0) throw ArithmeticException("Raíz negativa")
                    x = sqrt(inner)
                }
                eat('∛'.code) -> {
                    x = cbrt(parseFactor())
                }
                eat('π'.code) -> {
                    x = PI
                }
                ch in '0'.code..'9'.code || ch == '.'.code -> {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    // Scientific notation e.g. 1.5E-3
                    if (ch == 'E'.code) {
                        nextChar()
                        if (ch == '+'.code || ch == '-'.code) nextChar()
                        while (ch in '0'.code..'9'.code) nextChar()
                    }
                    x = input.substring(startPos, pos).toDouble()
                }
                ch in 'a'.code..'z'.code -> {
                    while (ch in 'a'.code..'z'.code) nextChar()
                    val func = input.substring(startPos, pos)
                    x = when (func) {
                        "e" -> kotlin.math.E
                        "pi" -> PI
                        else -> {
                            val arg = parseFactor()
                            when (func) {
                                "sqrt" -> {
                                    if (arg < 0) throw ArithmeticException("Raíz negativa")
                                    sqrt(arg)
                                }
                                "cbrt" -> cbrt(arg)
                                "sin" -> sin(toRadiansIfNeeded(arg))
                                "cos" -> cos(toRadiansIfNeeded(arg))
                                "tan" -> {
                                    val rad = toRadiansIfNeeded(arg)
                                    if (abs(cos(rad)) < 1e-12) throw ArithmeticException("Indefinido")
                                    tan(rad)
                                }
                                "asin" -> {
                                    if (arg < -1.0 || arg > 1.0) throw ArithmeticException("Fuera de dominio")
                                    fromRadiansIfNeeded(asin(arg))
                                }
                                "acos" -> {
                                    if (arg < -1.0 || arg > 1.0) throw ArithmeticException("Fuera de dominio")
                                    fromRadiansIfNeeded(acos(arg))
                                }
                                "atan" -> fromRadiansIfNeeded(atan(arg))
                                "ln" -> {
                                    if (arg <= 0) throw ArithmeticException("Logaritmo no válido")
                                    ln(arg)
                                }
                                "log" -> {
                                    if (arg <= 0) throw ArithmeticException("Logaritmo no válido")
                                    log10(arg)
                                }
                                "abs" -> abs(arg)
                                "exp" -> exp(arg)
                                else -> throw IllegalArgumentException("Función desconocida: $func")
                            }
                        }
                    }
                }
                else -> throw IllegalArgumentException("Carácter inesperado: ${if (ch == -1) "EOF" else ch.toChar()}")
            }

            // Postfix operators: %, !, ^, ²
            while (true) {
                when {
                    eat('%'.code) -> x /= 100.0
                    eat('!'.code) -> x = factorial(x)
                    eat('²'.code) -> x *= x
                    eat('³'.code) -> x = x * x * x
                    eat('^'.code) -> x = x.pow(parseFactor())
                    else -> break
                }
            }
            return x
        }

        private fun toRadiansIfNeeded(v: Double): Double = if (isDegreeMode) Math.toRadians(v) else v
        private fun fromRadiansIfNeeded(rad: Double): Double = if (isDegreeMode) Math.toDegrees(rad) else rad

        private fun factorial(n: Double): Double {
            if (n < 0 || n > 170 || n != kotlin.math.floor(n)) {
                throw ArithmeticException("Factorial inválido")
            }
            var res = 1.0
            for (i in 2..n.toInt()) {
                res *= i
            }
            return res
        }
    }
}
