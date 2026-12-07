package com.ilukezippo.wainah.web

/**
 * When an off-screen page is ready to read. Many stores (Jarir) fetch their results after the page has loaded,
 * so instead of a fixed wait the page is checked every [STEP_MS]: read once enough prices show and their count
 * stopped changing, and never later than [MAX_MS].
 */
object PageSettle {
    const val MIN_MS = 1_500L
    const val MAX_MS = 5_000L
    const val STEP_MS = 500L
    private const val MIN_PRICES = 3

    /** [counts]: number of prices on the page, looked at every [STEP_MS] since it loaded. */
    fun ready(elapsedMs: Long, counts: List<Int>): Boolean {
        if (elapsedMs >= MAX_MS) return true
        if (elapsedMs < MIN_MS || counts.size < 2) return false
        val last = counts.last()
        return last >= MIN_PRICES && last == counts[counts.size - 2]
    }

    /**
     * Read before the page has finished loading (it may still be fetching pictures or trackers) once enough prices
     * show and stopped changing. No time limit here: pages with no prices still wait for [ready].
     */
    fun readyEarly(elapsedMs: Long, counts: List<Int>): Boolean =
        elapsedMs >= MIN_MS && counts.size >= 2 && counts.last() >= MIN_PRICES && counts.last() == counts[counts.size - 2]

    /** Counts price-looking text on the page: "KD 6.300", "6.300 KWD", "د.ك 5". */
    const val COUNT_PRICES_JS = "(function(){var t=document.body?document.body.innerText:'';" +
        "var m=t.match(/(KWD|K\\.?D\\.?|د\\s*\\.?\\s*ك)\\s*[0-9٠-٩]|[0-9٠-٩]\\s*(KWD|K\\.?D\\.?|د\\s*\\.?\\s*ك)/gi);" +
        "return m?m.length:0;})()"
}
