package com.example.core

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

enum class CurrencyOption(val code: String, val symbol: String, val label: String) {
    BDT("BDT", "৳", "BDT (৳)"),
    USD("USD", "$", "USD ($)"),
    EUR("EUR", "€", "EUR (€)"),
    GBP("GBP", "£", "GBP (£)"),
    INR("INR", "₹", "INR (₹)")
}

object MoneyUtils {
    fun parseOrNull(raw: String): BigDecimal? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return null
        return try {
            BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP)
        } catch (_: Exception) {
            null
        }
    }

    fun parseZero(raw: String): BigDecimal = parseOrNull(raw) ?: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)

    fun sum(values: Iterable<String>): BigDecimal {
        var total = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        for (v in values) {
            total = total.add(parseZero(v))
        }
        return total
    }

    fun format(amount: BigDecimal, currencyCode: String): String {
        val currency = CurrencyOption.entries.find { it.code == currencyCode } ?: CurrencyOption.BDT
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
        val sign = if (amount < BigDecimal.ZERO) "-" else ""
        return "$sign${currency.symbol}${nf.format(amount.abs())}"
    }

    fun format(raw: String, currencyCode: String): String = format(parseZero(raw), currencyCode)

    fun percentage(part: BigDecimal, whole: BigDecimal): Float {
        if (whole <= BigDecimal.ZERO) return 0f
        return part.divide(whole, 4, RoundingMode.HALF_UP)
            .toFloat()
            .coerceIn(0f, 1.5f)
    }
}
