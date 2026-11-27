package com.calmlauncher.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Safe recursive-descent arithmetic evaluator for quick answers in Search (e.g. `24*7`).
 * Returns null if the query is not a valid arithmetic expression containing at least one operator.
 */
object MathEvaluator {

    private val allowedChars = Regex("""^[\d\s+\-*/().%]+$""")
    private val hasOperator = Regex("""[+\-*/%]""")

    fun evaluate(rawQuery: String): String? {
        val expr = rawQuery.trim()
        if (expr.isEmpty()) return null
        if (!allowedChars.matches(expr) || !hasOperator.containsMatchIn(expr)) return null

        return runCatching {
            val parser = Parser(expr.replace(" ", ""))
            val value = parser.parseExpression()
            if (!parser.isAtEnd()) return null
            if (value.isNaN() || value.isInfinite()) return null

            val bd = BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros()
            bd.toPlainString()
        }.getOrNull()
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= s.length

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < s.length) {
                when (s[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> break
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < s.length) {
                when (s[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x /= d
                    }
                    '%' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Modulo by zero")
                        x %= d
                    }
                    else -> break
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -parseFactor()
            }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val x = parseExpression()
                if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("Missing ')'")
                pos++
                return x
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                pos++
            }
            if (start == pos) throw IllegalArgumentException("Unexpected char")
            return s.substring(start, pos).toDouble()
        }
    }
}
