package com.ilukezippo.wainah.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

const val RELEASES_URL = "https://api.github.com/repos/ilukezippo/Wainah/releases/latest"

data class UpdateInfo(val version: String, val notes: String, val downloadUrl: String)

class UpdateChecker(private val client: OkHttpClient, private val url: String = RELEASES_URL) {
    /** Returns info if the latest GitHub release is newer than [current]; null otherwise or on any error. */
    suspend fun check(current: String): UpdateInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val body = client.newCall(Request.Builder().url(url).header("Accept", "application/vnd.github+json").build())
                .execute().use { if (it.isSuccessful) it.body?.string() else null } ?: return@runCatching null
            val o = Json.parseToJsonElement(body).jsonObject
            val tag = o["tag_name"]!!.jsonPrimitive.content.trimStart('v', 'V')
            if (compareVersions(tag, current) <= 0) return@runCatching null
            val apk = o["assets"]?.jsonArray?.map { it.jsonObject }
                ?.firstOrNull { it.str("name")?.endsWith(".apk", true) == true }?.str("browser_download_url")
            UpdateInfo(tag, o.str("body").orEmpty(), apk ?: o.str("html_url").orEmpty())
        }.getOrNull()
    }

    private fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.contentOrNull
}

fun compareVersions(a: String, b: String): Int {
    val x = a.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    val y = b.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(x.size, y.size)) {
        val c = (x.getOrElse(i) { 0 }).compareTo(y.getOrElse(i) { 0 })
        if (c != 0) return c
    }
    return 0
}
