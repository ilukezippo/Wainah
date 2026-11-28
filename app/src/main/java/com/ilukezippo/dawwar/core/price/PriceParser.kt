package com.ilukezippo.dawwar.core.price

import java.math.BigDecimal

object PriceParser {
    private val number = Regex("""\d[\d.,]*""")
    private val thousandsComma = Regex("""^\d{1,3}(,\d{3})+$""")

    /** Parses the first (lowest, for ranges) amount in a price text. Null if none. */
    fun parse(text: String?): BigDecimal? {
        if (text.isNullOrBlank()) return null
        val ascii = buildString {
            for (ch in text) append(
                when (ch) {
                    in '٠'..'٩' -> '0' + (ch - '٠')
                    in '۰'..'۹' -> '0' + (ch - '۰')
                    '٫' -> '.'
                    '٬' -> ','
                    else -> ch
                }
            )
        }
        val token = number.find(ascii)?.value?.trimEnd('.', ',') ?: return null
        val normalized = when {
            '.' in token && ',' in token ->
                if (token.lastIndexOf(',') > token.lastIndexOf('.')) token.replace(".", "").replace(',', '.')
                else token.replace(",", "")
            ',' in token ->
                if (thousandsComma.matches(token)) token.replace(",", "") else token.replace(',', '.')
            token.count { it == '.' } > 1 -> token.replace(".", "")
            else -> token
        }
        return normalized.toBigDecimalOrNull()
    }
}
