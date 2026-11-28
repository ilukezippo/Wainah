package com.ilukezippo.dawwar.core.price

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class RatesFetcherTest {
    @Test fun parsesRates() = runTest {
        val s = MockWebServer()
        s.enqueue(MockResponse().setBody("""{"result":"success","base_code":"KWD","rates":{"KWD":1,"USD":3.26,"AED":11.97}}"""))
        val r = fetchRates(OkHttpClient(), s.url("/").toString())!!
        assertEquals(0, BigDecimal("3.26").compareTo(r["USD"]))
        s.shutdown()
    }
    @Test fun errorBodyGivesNull() = runTest {
        val s = MockWebServer()
        s.enqueue(MockResponse().setResponseCode(500))
        assertNull(fetchRates(OkHttpClient(), s.url("/").toString()))
        s.shutdown()
    }
    @Test fun unreachableGivesNull() = runTest {
        assertNull(fetchRates(OkHttpClient(), "http://127.0.0.1:1/"))
    }
}
