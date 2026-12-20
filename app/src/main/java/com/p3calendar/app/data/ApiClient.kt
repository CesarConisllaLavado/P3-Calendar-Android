// Creado: 2026-12-19 00:27
package com.p3calendar.app.data

import com.p3calendar.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ApiClient(
    private val baseUrl: String = BuildConfig.API_BASE_URL.trimEnd('/'),
) {
    companion object {
        const val MOBILE_REDIRECT_URI = "p3calendar://auth/callback"
        const val GITHUB_LATEST_RELEASE_URL = "https://api.github.com/repos/CesarConisllaLavado/P3-Calendar-Android/releases/latest"
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    fun googleAuthUrl(): String {
        val encoded = URLEncoder.encode(MOBILE_REDIRECT_URI, "UTF-8")
        return "$baseUrl/api/auth/google?redirect=$encoded"
    }

    suspend fun requestMagicLink(email: String): AuthResponse = withContext(Dispatchers.IO) {
        val body = """{"email":${json.encodeToString(email)},"redirectUrl":${json.encodeToString(MOBILE_REDIRECT_URI)}}"""
            .toRequestBody(jsonMedia)
        val req = Request.Builder()
            .url("$baseUrl/api/auth/magic-link")
            .post(body)
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                json.decodeFromString<AuthResponse>(text)
            }
        }.getOrElse { AuthResponse(ok = false, error = "Sin conexión con el servidor") }
    }

    suspend fun verifyMagicLink(token: String): AuthResponse = withContext(Dispatchers.IO) {
        val body = """{"token":${json.encodeToString(token)}}""".toRequestBody(jsonMedia)
        val req = Request.Builder()
            .url("$baseUrl/api/auth/magic-link/verify")
            .post(body)
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                json.decodeFromString<AuthResponse>(text)
            }
        }.getOrElse { AuthResponse(ok = false, error = "Sin conexión con el servidor") }
    }

    suspend fun fetchMe(jwt: String): AuthResponse = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$baseUrl/api/auth/me")
            .header("Authorization", "Bearer $jwt")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                val text = res.body?.string().orEmpty()
                json.decodeFromString<AuthResponse>(text)
            }
        }.getOrElse { AuthResponse(ok = false, error = "No se pudo validar tu sesión") }
    }

    suspend fun pullState(jwt: String): Pair<Int, RemoteStateResponse?> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$baseUrl/api/state")
            .header("Authorization", "Bearer $jwt")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use res.code to null
                val text = res.body?.string().orEmpty()
                res.code to json.decodeFromString<RemoteStateResponse>(text)
            }
        }.getOrElse { -1 to null }
    }

    suspend fun pushState(jwt: String, payload: CalendarStatePayload): Int = withContext(Dispatchers.IO) {
        val body = json.encodeToString(payload).toRequestBody(jsonMedia)
        val req = Request.Builder()
            .url("$baseUrl/api/state")
            .header("Authorization", "Bearer $jwt")
            .put(body)
            .build()
        runCatching {
            client.newCall(req).execute().use { res -> res.code }
        }.getOrDefault(-1)
    }

    suspend fun fetchLatestRelease(): GitHubRelease? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(GITHUB_LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "P3-Calendar-Android")
            .get()
            .build()
        runCatching {
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) return@use null
                val text = res.body?.string().orEmpty()
                json.decodeFromString<GitHubRelease>(text)
            }
        }.getOrNull()
    }
}
