package com.ilukezippo.wainah.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebBlockTest {
    @Test fun skipsTrackersAdsFontsAndVideo() {
        listOf(
            "https://www.google-analytics.com/g/collect?v=2",
            "https://connect.facebook.net/en_US/fbevents.js",
            "https://analytics.tiktok.com/i18n/pixel/events.js",
            "https://static.hotjar.com/c/hotjar-1.js",
            "https://www.clarity.ms/tag/abc",
            "https://securepubads.g.doubleclick.net/tag/js/gpt.js",
            "https://sc-static.net/scevent.min.js",
            "https://fonts.gstatic.com/s/roboto/v30/x.woff2",
            "https://www.jarir.com/static/fonts/Cairo.ttf",
            "https://cdn.example.com/hero.mp4",
        ).forEach { assertTrue(it, WebBlock.shouldBlock(it)) }
    }

    @Test fun keepsTheStoresOwnPageScriptsAndStyles() {
        listOf(
            "https://www.jarir.com/static/js/app.js",
            "https://cdn.shopify.com/s/files/theme.css",
            "https://www.googletagmanager.com/gtm.js?id=GTM-X",   // some stores load their own code through it
            "https://kwt.snoonu.com/api/search?q=ps5",
            "https://www.xcite.com/fonts-page/search?q=ps5",     // "font" in a page path, not a font file
        ).forEach { assertFalse(it, WebBlock.shouldBlock(it)) }
    }
}
