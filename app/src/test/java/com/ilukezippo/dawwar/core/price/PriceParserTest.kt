package com.ilukezippo.dawwar.core.price

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PriceParserTest {
    private fun p(s: String?) = PriceParser.parse(s)
    private fun bd(s: String) = BigDecimal(s)
    private fun eq(expected: String, actual: BigDecimal?) =
        assertEquals(0, bd(expected).compareTo(actual ?: error("null for $expected")))

    @Test fun kdPrefix() = eq("289.900", p("KD 289.900"))
    @Test fun thousandsSeparatorKwd() = eq("1299.000", p("1,299.000 KWD"))
    @Test fun arabicCurrency() = eq("289.900", p("289.900 د.ك"))
    @Test fun arabicIndicDigits() = eq("289.900", p("٢٨٩٫٩٠٠ د.ك"))
    @Test fun fromPrefix() = eq("10", p("From 10 KWD"))
    @Test fun rangeTakesLowest() = eq("10.500", p("10.500 - 12.000 KWD"))
    @Test fun emptyIsNull() = assertNull(p(""))
    @Test fun nullIsNull() = assertNull(p(null))
    @Test fun wordsIsNull() = assertNull(p("Out of stock"))
    @Test fun europeanFormat() = eq("1299.00", p("1.299,00 €"))
    @Test fun plainNumber() = eq("45", p("45"))
    @Test fun numericJsonString() = eq("12.5", p("12.5"))
    @Test fun thousandsOnlyComma() = eq("1299", p("1,299 KWD"))
    @Test fun kwdThreeDecimalsWithComma() = eq("2499.900", p("KWD 2,499.900"))
}

class CurrencyConverterTest {
    private val c = CurrencyConverter(mapOf("USD" to BigDecimal("3.26"), "AED" to BigDecimal("11.97")))

    @Test fun kwdUnchanged() {
        val r = c.toKwd(BigDecimal("10.5"), "KWD")!!
        assertEquals(0, BigDecimal("10.500").compareTo(r.kwd)); assertFalse(r.approximate)
    }
    @Test fun usdConverted() {
        // rates are "units per 1 KWD": 100 USD / 3.26 = 30.675
        val r = c.toKwd(BigDecimal("100"), "USD")!!
        assertEquals(BigDecimal("30.675"), r.kwd); assertTrue(r.approximate)
    }
    @Test fun unknownCurrencyNull() = assertNull(c.toKwd(BigDecimal("1"), "XYZ"))
    @Test fun caseInsensitive() = assertTrue(c.toKwd(BigDecimal("1"), "usd") != null)
}
