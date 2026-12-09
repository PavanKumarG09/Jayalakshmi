package com.example.jayalakshmi.data

import java.math.BigDecimal
import java.math.RoundingMode

/** kg / g are weight units. Anything else (bundle, beam, piece) is priced per that unit. */
fun unitToKg(unit: String): BigDecimal? = when (unit.trim().lowercase()) {
    "kg", "kgs", "kilo", "kilogram" -> BigDecimal.ONE
    "g", "gm", "gms", "gram", "grams" -> BigDecimal("0.001")
    else -> null
}

fun isWeightUnit(unit: String) = unitToKg(unit) != null

fun priceLabel(unit: String): String =
    if (isWeightUnit(unit)) "Price per 1 kg" else "Price per 1 ${unit.trim().ifBlank { "unit" }}"

/** Saved-price document id. One price per material (weight units share it). */
fun priceKey(material: String, unit: String): String =
    if (isWeightUnit(unit)) material
    else "${material}__${unit.trim().lowercase()}".replace("/", "-")

/** quantity × price, exact decimal maths, rounded to whole rupees. */
fun calcTotal(qty: String, unit: String, price: String): Long {
    val q = qty.toBigDecimalOrNull() ?: return 0L
    val p = price.toBigDecimalOrNull() ?: return 0L
    val factor = unitToKg(unit) ?: BigDecimal.ONE
    return q.multiply(factor).multiply(p).setScale(0, RoundingMode.HALF_UP).toLong()
}

/** For old records that have no saved price: total ÷ quantity. */
fun derivePrice(total: Long, qty: Double, unit: String): String {
    val base = BigDecimal.valueOf(qty).multiply(unitToKg(unit) ?: BigDecimal.ONE)
    if (base.signum() <= 0 || total <= 0L) return ""
    return BigDecimal.valueOf(total).divide(base, 2, RoundingMode.HALF_UP)
        .stripTrailingZeros().toPlainString()
}

fun fmtPrice(d: Double): String =
    BigDecimal.valueOf(d).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()