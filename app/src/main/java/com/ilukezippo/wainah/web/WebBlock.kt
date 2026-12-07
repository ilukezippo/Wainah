package com.ilukezippo.wainah.web

/**
 * Requests a hidden store page never needs to show its prices: trackers, ad networks, font files and video.
 * Skipping them lets the page finish loading sooner. The store's own scripts and styles are always loaded.
 */
object WebBlock {
    private val hosts = listOf(
        "google-analytics.com", "analytics.google.com", "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "connect.facebook.net", "facebook.com/tr", "analytics.tiktok.com", "hotjar.com", "clarity.ms",
        "sc-static.net", "snapchat.com", "criteo.", "taboola.com", "outbrain.com", "branch.io", "mixpanel.com",
        "segment.io", "segment.com", "fullstory.com", "newrelic.com", "nr-data.net", "bing.com/bat",
    )
    private val fileTypes = Regex("""\.(woff2?|ttf|otf|eot|mp4|webm|m3u8|mp3)(\?|#|$)""", RegexOption.IGNORE_CASE)

    fun shouldBlock(url: String): Boolean {
        val u = url.lowercase()
        return hosts.any { it in u } || fileTypes.containsMatchIn(u)
    }
}
