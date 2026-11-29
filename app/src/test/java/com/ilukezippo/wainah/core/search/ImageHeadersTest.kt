package com.ilukezippo.wainah.core.search

import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageHeadersTest {
    @Test fun addsBrowserHeadersAndOriginReferer() {
        val r = Request.Builder().url("https://www.geekay.com/media/catalog/product/a.jpg").build().withBrowserHeaders()
        assertEquals(MOBILE_UA, r.header("User-Agent"))
        assertTrue(r.header("Accept")!!.startsWith("image/"))
        assertEquals("https://www.geekay.com/", r.header("Referer"))
    }

    @Test fun keepsExplicitReferer() {
        val r = Request.Builder().url("https://cdn.x.com/a.jpg").header("Referer", "https://shop.com/").build().withBrowserHeaders()
        assertEquals("https://shop.com/", r.header("Referer"))
    }
}
