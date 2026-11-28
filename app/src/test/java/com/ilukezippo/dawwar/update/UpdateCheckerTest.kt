package com.ilukezippo.dawwar.update

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {
    private fun release(tag: String) = """{"tag_name":"$tag","html_url":"https://github.com/ilukezippo/Dawwar/releases/tag/$tag","body":"Notes",
        "assets":[{"name":"Dawwar-$tag.apk","browser_download_url":"https://github.com/x/Dawwar-$tag.apk"}]}"""

    private suspend fun check(body: String?, current: String = "1.0", code: Int = 200): UpdateInfo? {
        val s = MockWebServer()
        s.enqueue(MockResponse().setResponseCode(code).setBody(body ?: ""))
        return try { UpdateChecker(OkHttpClient(), s.url("/latest").toString()).check(current) } finally { s.shutdown() }
    }

    @Test fun newerMinor() = runTest {
        val u = check(release("v1.1"))!!
        assertEquals("1.1", u.version)
        assertEquals("https://github.com/x/Dawwar-v1.1.apk", u.downloadUrl)
        assertEquals("Notes", u.notes)
    }
    @Test fun sameVersionNone() = runTest { assertNull(check(release("v1.0"))) }
    @Test fun patchIsNewer() = runTest { assertTrue(check(release("1.0.1")) != null) }
    @Test fun olderNone() = runTest { assertNull(check(release("v0.9"), current = "1.0")) }
    @Test fun tenIsNewerThanNine() = runTest { assertTrue(check(release("v1.10"), current = "1.9") != null) }
    @Test fun malformedNull() = runTest { assertNull(check("{nope")) }
    @Test fun httpErrorNull() = runTest { assertNull(check(null, code = 404)) }
    @Test fun offlineNull() = runTest { assertNull(UpdateChecker(OkHttpClient(), "http://127.0.0.1:1/").check("1.0")) }
    @Test fun noApkFallsBackToReleasePage() = runTest {
        val u = check("""{"tag_name":"v2.0","html_url":"https://github.com/r","assets":[]}""")!!
        assertEquals("https://github.com/r", u.downloadUrl)
    }
}
