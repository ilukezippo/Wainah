package com.ilukezippo.dawwar.core.price

import java.math.BigDecimal
import java.math.RoundingMode

data class Converted(val kwd: BigDecimal, val approximate: Boolean)

/** [rates] = units of each currency per 1 KWD (as returned by open.er-api.com/v6/latest/KWD). */
class CurrencyConverter(rates: Map<String, BigDecimal>) {
    private val rates = rates.mapKeys { it.key.uppercase() }

    fun toKwd(amount: BigDecimal, currency: String): Converted? {
        val cur = currency.uppercase()
        if (cur == "KWD") return Converted(amount.setScale(3, RoundingMode.HALF_UP), false)
        val rate = rates[cur]?.takeIf { it.signum() > 0 } ?: return null
        return Converted(amount.divide(rate, 3, RoundingMode.HALF_UP), true)
    }

    companion object { val KWD_ONLY = CurrencyConverter(emptyMap()) }
}
