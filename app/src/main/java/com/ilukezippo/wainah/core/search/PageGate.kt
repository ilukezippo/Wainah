package com.ilukezippo.wainah.core.search

import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeout

/**
 * Lets [permits] in-app-browser pages load at once. Each page's time limit starts when it gets its turn,
 * so stores far down the line (47 browser stores, 5 at a time) are not timed out while still waiting.
 */
class PageGate(permits: Int, private val pageTimeoutMs: Long) {
    private val gate = Semaphore(permits)
    suspend fun <T> run(block: suspend () -> T): T = gate.withPermit { withTimeout(pageTimeoutMs) { block() } }
}
