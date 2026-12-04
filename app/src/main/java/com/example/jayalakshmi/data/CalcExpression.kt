package com.example.jayalakshmi.data

import java.math.BigDecimal
import java.math.RoundingMode

/** Safe BODMAS calculator: + - × ÷ ( ) and decimals. No scripting engine involved. */
object CalcExpression {
    private val LIMIT = BigDecimal("1000000000000")

    private fun normalize(raw: String): String = raw
        .replace(",", "").replace(" ", "")
        .replace('×', '*').replace('x', '*').replace('X', '*')
        .replace('÷', '/').replace('−', '-').replace('–', '-')

    /** Returns the result, or null if the expression is invalid. */
    fun evaluate(raw: String): BigDecimal? {
        val s = normalize(raw)
        if (s.isEmpty() || s.length > 100) return null
        return try {
            val p = Parser(s)
            val v = p.parseExpression()
            if (p.pos != s.length || v.abs() >= LIMIT) null else v
        } catch (e: Exception) {
            null
        }
    }

    fun toPaise(v: BigDecimal): Long =
        v.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).longValueExact()

    /** Tidy display form, e.g. "670*270" becomes "670 × 270". */
    fun pretty(raw: String): String {
        val s = normalize(raw)
        val sb = StringBuilder()
        s.forEachIndexed { i, c ->
            val isOp = c == '+' || c == '-' || c == '*' || c == '/'
            val binary = isOp && i > 0 && s[i - 1] !in "+-*/("
            val shown = when (c) { '*' -> '×'; '/' -> '÷'; else -> c }
            if (binary) sb.append(' ').append(shown).append(' ') else sb.append(shown)
        }
        return sb.toString()
    }

    private class Parser(val s: String) {
        var pos = 0

        fun parseExpression(): BigDecimal {
            var v = parseTerm()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val r = parseTerm()
                v = if (op == '+') v.add(r) else v.subtract(r)
            }
            return v
        }

        private fun parseTerm(): BigDecimal {
            var v = parseFactor()
            while (pos < s.length) {
                val c = s[pos]
                if (c == '*' || c == '/') {
                    pos++
                    val r = parseFactor()
                    v = if (c == '*') v.multiply(r) else {
                        if (r.signum() == 0) throw ArithmeticException("div0")
                        v.divide(r, 10, RoundingMode.HALF_UP)
                    }
                } else if (c == '(') {
                    v = v.multiply(parseFactor()) // 2(3+4) means 2 × (3+4)
                } else break
            }
            return v
        }

        private fun parseFactor(): BigDecimal {
            if (pos >= s.length) throw IllegalArgumentException("end")
            val c = s[pos]
            return when {
                c == '-' -> { pos++; parseFactor().negate() }
                c == '+' -> { pos++; parseFactor() }
                c == '(' -> {
                    pos++
                    val v = parseExpression()
                    if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("bracket")
                    pos++
                    v
                }
                c.isDigit() || c == '.' -> {
                    val start = pos
                    var dots = 0
                    while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                        if (s[pos] == '.') dots++
                        pos++
                    }
                    if (dots > 1) throw IllegalArgumentException("number")
                    BigDecimal(s.substring(start, pos))
                }
                else -> throw IllegalArgumentException("char")
            }
        }
    }
}