
package com.example.jayalakshmi.data

/**
 * Calculation expressions are stored as text only.
 * No BODMAS evaluation or automatic total calculation.
 */
object CalcExpression {

    /**
     * Formats the entered calculation for display.
     * Example: 670*270 becomes 670 × 270
     */
    fun pretty(raw: String): String {
        return raw
            .replace(",", "")
            .replace("*", " × ")
            .replace("x", " × ")
            .replace("X", " × ")
            .replace("/", " ÷ ")
            .replace("-", " − ")
            .replace("+", " + ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
