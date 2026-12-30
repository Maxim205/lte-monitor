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
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val statusAdapter = moshi.adapter(ApiResponse::class.java)
    private val historyAdapter = moshi.adapter(HistoryResponse::class.java)
    private val mapAdapter = moshi.adapter(MapResponse::class.java)

    suspend fun loadStatus(): ApiResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$baseUrl/api/status").get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("API HTTP ${response.code}")
            statusAdapter.fromJson(response.body?.string().orEmpty()) ?: error("Empty API response")
        }
    }
    suspend fun loadHistory(hours: Int = 24): HistoryResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$baseUrl/api/history?hours=$hours").get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("API HTTP ${response.code}")
            historyAdapter.fromJson(response.body?.string().orEmpty()) ?: error("Empty history response")
        }
    }
    suspend fun loadMap(): MapResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("$baseUrl/api/map").get().build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("API HTTP ${response.code}")
            mapAdapter.fromJson(response.body?.string().orEmpty()) ?: error("Empty map response")
        }
    }
}
