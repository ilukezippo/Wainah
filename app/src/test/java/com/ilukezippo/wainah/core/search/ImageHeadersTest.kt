package com.ilukezippo.wainah.core.search

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageHeadersTest {
    /** Tbark (checked in Chrome, 7 Dec): offered AVIF, its CDN sends AVIF, which the phone fails to show; without it, WebP. */
    @Test fun picturesAreNotAskedForAsAvif() {
        val req = okhttp3.Request.Builder().url("https://tbarkstore.com/cdn/shop/files/a.png").build().withBrowserHeaders()
        val accept = req.header("Accept")!!
        assertFalse(accept, "avif" in accept)
        assertTrue(accept, "image/webp" in accept)
    }
}
