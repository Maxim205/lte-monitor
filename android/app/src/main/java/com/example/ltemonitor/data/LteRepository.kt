package com.example.ltemonitor.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class LteRepository(
    private val baseUrl: String = "http://192.168.9.21:8787"
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()
    private val adapter = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        .adapter(ApiResponse::class.java)

    suspend fun loadStatus(): ApiResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$baseUrl/api/status").get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("API HTTP ${response.code}")
            adapter.fromJson(response.body?.string().orEmpty()) ?: error("Empty API response")
        }
    }
}
