package com.ilukezippo.dawwar.core.price

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.math.BigDecimal

const val RATES_URL = "https://open.er-api.com/v6/latest/KWD"

/** Units of each currency per 1 KWD, or null if unavailable. */
@Suppress("unused") suspend fun fetchRates(client: OkHttpClient, url: String = RATES_URL): Map<String, BigDecimal>? =
    withContext(Dispatchers.IO) {
        runCatching {
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                parseRates(resp.body!!.string())
            }
        }.getOrNull()
    }

fun parseRates(body: String): Map<String, BigDecimal>? = runCatching {
    Json.parseToJsonElement(body).jsonObject["rates"]!!.jsonObject
        .mapValues { BigDecimal(it.value.jsonPrimitive.content) }
}.getOrNull()
