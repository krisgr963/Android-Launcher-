package com.example.util

import com.example.model.MathEvalResult
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

/**
 * Lightweight, safe recursive-descent arithmetic evaluator for inline search results
 * (e.g. `240 * 1.25`, `(12 + 8) / 4`, `15%`, `2 ^ 8`). Requires at least one operator
 * so plain numeric inputs like phone numbers don't trigger calculation cards.
 */
object MathExpressionEvaluator {

    private val ALLOWED_CHARS = Regex("^[0-9+\\-*/×÷%^().,\\s]+$")
    private val HAS_OPERATOR = Regex("[+\\-*/×÷%^]")

    fun evaluate(rawInput: String): MathEvalResult? {
        val cleaned = rawInput.trim()
        if (cleaned.length < 3 || cleaned.length > 64) return null
        if (!ALLOWED_CHARS.matches(cleaned)) return null
        if (!HAS_OPERATOR.containsMatchIn(cleaned)) return null

        val normalized = cleaned
            .replace("×", "*")
            .replace("÷", "/")
            .replace(",", "")
            .replace(" ", "")

        if (normalized.isEmpty()) return null
        val value = runCatching { Parser(normalized).parse() }.getOrNull() ?: return null
        if (!value.isFinite()) return null

        val formatted = formatNumber(value) ?: return null
        return MathEvalResult(
            expression = cleaned,
            formattedResult = formatted
        )
    }

    private fun formatNumber(value: Double): String? {
        return runCatching {
            val bd = BigDecimal.valueOf(value)
                .setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros()
            if (bd.compareTo(BigDecimal.ZERO) == 0) "0" else bd.toPlainString()
        }.getOrNull()
    }

    private class Parser(private val expr: String) {
        private var pos = 0

        fun parse(): Double {
            val result = parseExpression()
            if (pos != expr.length) throw IllegalArgumentException("Unexpected trailing char")
            return result
        }

        private fun parseExpression(): Double {
            var left = parseTerm()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '+' -> {
                        pos++
                        left += parseTerm()
                    }
                    '-' -> {
                        pos++
                        left -= parseTerm()
                    }
                    else -> return left
                }
            }
            return left
        }

        private fun parseTerm(): Double {
            var left = parsePower()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '*' -> {
                        pos++
                        left *= parsePower()
                    }
                    '/' -> {
                        pos++
                        val right = parsePower()
                        if (right == 0.0) throw ArithmeticException("Division by zero")
                        left /= right
                    }
                    else -> return left
                }
            }
            return left
        }

        private fun parsePower(): Double {
            var left = parseUnary()
            while (pos < expr.length && expr[pos] == '^') {
                pos++
                val right = parseUnary()
                left = left.pow(right)
            }
            return left
        }

        private fun parseUnary(): Double {
            if (pos < expr.length && expr[pos] == '+') {
                pos++
                return parseUnary()
            }
            if (pos < expr.length && expr[pos] == '-') {
                pos++
                return -parseUnary()
            }
            return parsePostfix()
        }

        private fun parsePostfix(): Double {
            var value = parsePrimary()
            while (pos < expr.length && expr[pos] == '%') {
                pos++
                value /= 100.0
            }
            return value
        }

        private fun parsePrimary(): Double {
            if (pos >= expr.length) throw IllegalArgumentException("Unexpected end")
            if (expr[pos] == '(') {
                pos++
                val inside = parseExpression()
                if (pos >= expr.length || expr[pos] != ')') {
                    throw IllegalArgumentException("Missing closing paren")
                }
                pos++
                return inside
            }
            val start = pos
            var hasDot = false
            while (pos < expr.length) {
                val c = expr[pos]
                if (c in '0'..'9') {
                    pos++
                } else if (c == '.' && !hasDot) {
                    hasDot = true
                    pos++
                } else {
                    break
                }
            }
            if (start == pos) throw IllegalArgumentException("Expected number")
            return expr.substring(start, pos).toDouble()
        }
    }
}
