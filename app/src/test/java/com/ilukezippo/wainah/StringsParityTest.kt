package com.ilukezippo.wainah

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class StringsParityTest {
    private fun res(p: String) = File("src/main/res/$p").takeIf { it.exists() } ?: File("app/src/main/res/$p")
    private fun names(f: File) = Regex("""<(?:string|plurals) name="([^"]+)"""").findAll(f.readText()).map { it.groupValues[1] }
        .filterNot { it == "app_name" }.toSet()

    @Test fun arabicHasEveryEnglishString() {
        val en = names(res("values/strings.xml")); val ar = names(res("values-ar/strings.xml"))
        assertTrue("too few strings", en.size > 30)
        assertEquals(emptySet<String>(), en - ar)
        assertEquals(emptySet<String>(), ar - en)
    }
}
