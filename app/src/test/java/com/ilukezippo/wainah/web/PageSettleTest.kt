package com.ilukezippo.wainah.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageSettleTest {
    @Test fun waitsForLateResultsLikeJarir() {
        // Measured in Chrome 2026-12-05: Jarir's 20 products appear 2.7-3.6 s after the page finishes loading.
        val counts = listOf(0, 0, 0, 0, 0, 0)            // every 500 ms, 3 s in: nothing yet
        assertFalse(PageSettle.ready(3_000, counts))
        assertFalse(PageSettle.ready(3_500, counts + 20)) // prices just appeared: wait one more look
        assertTrue(PageSettle.ready(4_000, counts + 20 + 20))
    }

    @Test fun fastPagesStillReadAfterTheMinimum() {
        assertFalse(PageSettle.ready(1_000, listOf(12, 12)))
        assertTrue(PageSettle.ready(1_500, listOf(12, 12, 12)))
    }

    @Test fun pagesWithNoResultsStopAtTheMaximum() {
        assertFalse(PageSettle.ready(4_500, List(9) { 1 }))    // a lone price in the header is not results
        assertTrue(PageSettle.ready(5_000, List(10) { 1 }))
    }
}
