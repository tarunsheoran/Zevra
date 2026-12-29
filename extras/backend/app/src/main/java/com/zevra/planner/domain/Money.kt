package com.zevra.planner.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Currency

/** Money is kept as a whole number of the smallest unit (paise, cents) so totals never drift. */
object Money {
    const val MAX_MINOR = 100_000_000_000_000L
    val currencies = listOf("INR", "USD", "EUR", "GBP", "AED", "SGD", "AUD", "CAD", "JPY")

    private fun digits(currency: String) = Currency.getInstance(currency).defaultFractionDigits.coerceAtLeast(0)

    /** Reads "1,50,000.50" as 15000050. Returns null when the text is not a valid amount. */
    fun parse(text: String, currency: String): Long? {
        val clean = text.trim().replace(",", "").replace(" ", "")
        if (clean.isEmpty()) return 0
        if (!clean.matches(Regex("""\d{1,15}(\.\d*)?"""))) return null
        val value = BigDecimal(clean.trimEnd('.'))
        if (value.stripTrailingZeros().scale() > digits(currency)) return null
        val minor = value.movePointRight(digits(currency)).setScale(0, RoundingMode.UNNECESSARY)
        return if (minor > BigDecimal(MAX_MINOR)) null else minor.toLong()
    }

    /** Text for an input box: no symbol, no grouping. */
    fun toInput(minor: Long, currency: String): String =
        if (minor == 0L) "" else BigDecimal.valueOf(minor, digits(currency)).stripTrailingZeros().toPlainString()

    /** Rupees use Indian grouping (₹1,50,000). Decimals show only when they matter. */
    fun format(minor: Long, currency: String): String {
        val value = BigDecimal.valueOf(minor, digits(currency))
        val isWhole = value.stripTrailingZeros().scale() <= 0
        val text = value.abs().setScale(if (isWhole) 0 else digits(currency)).toPlainString()
        val whole = text.substringBefore('.')
        val grouped = if (currency == "INR" && whole.length > 3) {
            group(whole.dropLast(3), 2) + "," + whole.takeLast(3)
        } else {
            group(whole, 3)
        }
        val symbol = symbols[currency] ?: "$currency "
        return (if (minor < 0) "-" else "") + symbol + grouped + if (isWhole) "" else "." + text.substringAfter('.')
    }

    private fun group(digits: String, size: Int) =
        digits.reversed().chunked(size).joinToString(",").reversed()

    private val symbols = mapOf(
        "INR" to "₹", "USD" to "\$", "EUR" to "€", "GBP" to "£", "SGD" to "S\$", "AUD" to "A\$", "CAD" to "C\$", "JPY" to "¥",
    )
}
