package com.ilukezippo.wainah.core.price

import java.math.BigDecimal

object PriceParser {
    private val number = Regex("""\d[\d.,]*""")
    private val spacedDecimal = Regex("""(?<![\d.,])(\d{1,4})[ \u00A0\u202F](\d{3})(?![\d.,])""")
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
        // "35 000 KWD": a space where the decimal point goes (Snoonu).
        val spaced = spacedDecimal.find(ascii)
        val token = (if (spaced != null && (number.find(ascii)?.range?.first ?: Int.MAX_VALUE) >= spaced.range.first)
            spaced.groupValues[1] + "." + spaced.groupValues[2] else number.find(ascii)?.value)?.trimEnd('.', ',') ?: return null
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
