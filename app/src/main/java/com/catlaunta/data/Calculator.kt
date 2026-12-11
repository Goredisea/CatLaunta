package com.catlaunta.data

import java.math.BigDecimal
import kotlin.math.floor
import kotlin.math.pow

/**
 * Tiny arithmetic evaluator for the search bar ("2+2" -> "4"), written as a
 * plain recursive-descent parser. Supports + - * / % ^, parentheses,
 * decimals and postfix % (percent). Anything that is not a complete valid
 * expression evaluates to null so normal searches are untouched.
 */
object Calculator {

    fun evaluate(expression: String): String? {
        val input = expression.trim().replace('×', '*').replace('÷', '/')
        if (input.isEmpty() || input.length > MAX_LENGTH) return null
        if (input.any { it !in ALLOWED_CHARS }) return null
        if (input.none { it.isDigit() }) return null
        if (input.none { it in OPERATOR_CHARS }) return null
        return runCatching {
            val parser = Parser(input)
            val value = parser.parseExpression()
            parser.expectEnd()
            if (!value.isFinite()) null else format(value)
        }.getOrNull()
    }

    private const val MAX_LENGTH = 64
    private const val ALLOWED_CHARS = "0123456789.+-*/%^() "
    private const val OPERATOR_CHARS = "+-*/%^"

    private fun format(value: Double): String {
        if (value == floor(value) && kotlin.math.abs(value) < 1e15) {
            return value.toLong().toString()
        }
        return BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString()
    }

    private class ParseException : Exception()

    private class Parser(private val input: String) {
        private var pos = 0

        fun expectEnd() {
            skipSpaces()
            if (pos != input.length) throw ParseException()
        }

        fun parseExpression(): Double {
            var value = parseTerm()
            while (true) {
                skipSpaces()
                when (peek()) {
                    '+' -> { pos++; value += parseTerm() }
                    '-' -> { pos++; value -= parseTerm() }
                    else -> return value
                }
            }
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (true) {
                skipSpaces()
                when (peek()) {
                    '*' -> { pos++; value *= parseFactor() }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        if (divisor == 0.0) throw ParseException()
                        value /= divisor
                    }
                    '%' -> {
                        // Binary modulo only when a factor follows; a trailing
                        // % is handled as postfix percent in parseFactor.
                        val saved = pos
                        pos++
                        skipSpaces()
                        if (pos >= input.length || peek() !in "+-*/%^0123456789.(") {
                            pos = saved
                            return value
                        }
                        val rhs = parseFactor()
                        if (rhs == 0.0) throw ParseException()
                        value %= rhs
                    }
                    else -> return value
                }
            }
        }

        private fun parseFactor(): Double {
            var value = parsePower()
            while (true) {
                skipSpaces()
                if (peek() == '%') {
                    // Postfix percent, but not when it starts a modulo with a
                    // following factor (handled in parseTerm).
                    val saved = pos
                    pos++
                    skipSpaces()
                    val followedByFactor = pos < input.length &&
                        peek() in "+-*/%^0123456789.(" && peek() != '%' &&
                        (peek() in "0123456789.(" || isBinaryFollow())
                    if (followedByFactor) {
                        pos = saved
                        return value
                    }
                    value /= 100.0
                } else {
                    return value
                }
            }
        }

        private fun isBinaryFollow(): Boolean {
            // After %, an operator means the % was binary modulo.
            return peek() in "*/^"
        }

        private fun parsePower(): Double {
            val base = parseUnary()
            skipSpaces()
            return if (peek() == '^') {
                pos++
                val exponent = parsePower()
                val result = base.pow(exponent)
                if (!result.isFinite()) throw ParseException()
                result
            } else {
                base
            }
        }

        private fun parseUnary(): Double {
            skipSpaces()
            return when (peek()) {
                '-' -> { pos++; -parseUnary() }
                '+' -> { pos++; parseUnary() }
                else -> parsePrimary()
            }
        }

        private fun parsePrimary(): Double {
            skipSpaces()
            if (peek() == '(') {
                pos++
                val value = parseExpression()
                skipSpaces()
                if (peek() != ')') throw ParseException()
                pos++
                return value
            }
            return parseNumber()
        }

        private fun parseNumber(): Double {
            skipSpaces()
            val start = pos
            var seenDot = false
            var seenDigit = false
            while (pos < input.length) {
                val char = input[pos]
                if (char == '.') {
                    if (seenDot) throw ParseException()
                    seenDot = true
                    pos++
                } else if (char.isDigit()) {
                    seenDigit = true
                    pos++
                } else {
                    break
                }
            }
            if (!seenDigit) throw ParseException()
            return input.substring(start, pos).toDoubleOrNull() ?: throw ParseException()
        }

        private fun peek(): Char = if (pos < input.length) input[pos] else ' '

        private fun skipSpaces() {
            while (pos < input.length && input[pos] == ' ') pos++
        }
    }
}
