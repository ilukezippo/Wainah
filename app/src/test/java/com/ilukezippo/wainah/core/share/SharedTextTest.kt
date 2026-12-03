package com.ilukezippo.wainah.core.share

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SharedTextTest {
    @Test fun textAroundTheLinkIsTheQuery() {
        assertEquals("Apple iPhone 17 Pro 256GB", textQuery("Apple iPhone 17 Pro 256GB https://www.xcite.com/apple-iphone-17-pro/p"))
        assertEquals("سماعة سوني WH-1000XM6", textQuery("شوف هذا: سماعة سوني WH-1000XM6\nhttps://blink.com.kw/products/x"))
        assertNull(textQuery("https://www.noon.com/kuwait-en/x/N123/p/"))
        assertEquals("https://a.com/x", firstUrl("look https://a.com/x now"))
    }

    @Test fun linkWordsWhenThereIsNothingElse() {
        assertEquals("Apple iPhone 17 Pro 256GB", slugQuery("https://www.amazon.com/Apple-iPhone-17-Pro-256GB/dp/B0DHJH2ZNQ?ref=x"))
        assertEquals("iphone 17 pro max 256gb", slugQuery("https://www.noon.com/kuwait-en/iphone-17-pro-max-256gb/N70103112V/p/"))
        assertEquals("sony playstation 5 slim", slugQuery("https://blink.com.kw/products/sony-playstation-5-slim"))
    }

    @Test fun pageTitlesLoseStoreNamesAndShopWords() {
        assertEquals("Apple iPhone 17 Pro 256GB", cleanTitle("Buy Apple iPhone 17 Pro 256GB Online | Xcite Kuwait"))
        assertEquals("PlayStation 5 Slim", cleanTitle("PlayStation 5 Slim – Blink"))
        assertEquals("Samsung Galaxy S25", cleanTitle("Samsung Galaxy S25 : Buy Online at Best Price in Kuwait | noon"))
    }

    @Test fun resolveFetchesTheTitleForABareLink() = runTest {
        val s = MockWebServer()
        s.enqueue(MockResponse().setBody("""<html><head><meta property="og:title" content="Nintendo Switch 2 Console | GameStore"><title>x</title></head></html>"""))
        assertEquals("Nintendo Switch 2 Console", resolveSharedQuery(s.url("/products/nsw2").toString(), OkHttpClient()))
        s.shutdown()
    }

    @Test fun resolveFallsBackToLinkWordsWhenThePageFails() = runTest {
        val s = MockWebServer(); s.enqueue(MockResponse().setResponseCode(403))
        assertEquals("nintendo switch 2 console", resolveSharedQuery(s.url("/products/nintendo-switch-2-console").toString(), OkHttpClient()))
        s.shutdown()
    }
}
