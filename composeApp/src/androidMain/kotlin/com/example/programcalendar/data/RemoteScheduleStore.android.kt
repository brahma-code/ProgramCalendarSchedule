package com.example.programcalendar.data

import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.FirestoreConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private class AndroidRemoteScheduleStore : RemoteScheduleStore {

    override suspend fun fetchLatest(config: FirestoreConfig): Result<RemoteScheduleDocument?> = withContext(Dispatchers.IO) {
        runCatching {
            if (config.projectId.isBlank()) return@runCatching null
            val urlString = FirestoreRestHelper.buildDocumentUrl(config)
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = 10000
                readTimeout = 10000
                setRequestProperty("Cache-Control", "no-cache")
                if (config.idToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${config.idToken}")
                }
            }

            val responseCode = connection.responseCode
            if (responseCode == 404) {
                return@runCatching null
            }
            if (responseCode !in 200..299) {
                val errorMsg = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $responseCode"
                error("Firestore fetch failed ($responseCode): $errorMsg")
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            FirestoreRestHelper.parseRemoteDocument(bodyText)
        }
    }

    override suspend fun pushSchedule(
        config: FirestoreConfig,
        configs: Map<String, List<Int>>,
        primaryEntries: List<CalendarEntry>,
        updatedAtIso: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (config.projectId.isBlank()) error("Project ID is missing")
            val urlString = FirestoreRestHelper.buildPatchUrl(config)
            val patchBody = FirestoreRestHelper.buildPatchRequestBody(configs, primaryEntries, updatedAtIso)
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("X-HTTP-Method-Override", "PATCH")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 10000
                readTimeout = 10000
                doOutput = true
                if (config.idToken.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${config.idToken}")
                }
            }

            connection.outputStream.use { os ->
                os.write(patchBody.toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                val errorMsg = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $responseCode"
                error("Firestore push failed ($responseCode): $errorMsg")
            }
            Unit
        }
    }

    override suspend fun signInWithPassword(
        config: FirestoreConfig,
        email: String,
        password: String
    ): Result<AuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (config.apiKey.isBlank()) error("API Key is missing")
            val urlString = FirestoreRestHelper.buildSignInUrl(config.apiKey)
            val payload = "{\"email\":\"${email.trim()}\",\"password\":\"${password.trim()}\",\"returnSecureToken\":true}"
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 10000
                readTimeout = 10000
                doOutput = true
            }

            connection.outputStream.use { os ->
                os.write(payload.toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                val errorMsg = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $responseCode"
                error("Authentication failed ($responseCode): $errorMsg")
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            FirestoreRestHelper.parseAuthResponse(bodyText, email)
                ?: error("Failed to parse auth response")
        }
    }

    override suspend fun refreshToken(config: FirestoreConfig): Result<AuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (config.apiKey.isBlank() || config.refreshToken.isBlank()) {
                error("API Key or refresh token is missing")
            }
            val urlString = FirestoreRestHelper.buildRefreshTokenUrl(config.apiKey)
            val payload = "{\"grant_type\":\"refresh_token\",\"refresh_token\":\"${config.refreshToken}\"}"
            val url = URL(urlString)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connectTimeout = 10000
                readTimeout = 10000
                doOutput = true
            }

            connection.outputStream.use { os ->
                os.write(payload.toByteArray(Charsets.UTF_8))
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                val errorMsg = connection.errorStream?.bufferedReader()?.use { it.readText() } ?: "HTTP $responseCode"
                error("Token refresh failed ($responseCode): $errorMsg")
            }

            val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
            FirestoreRestHelper.parseAuthResponse(bodyText, config.userEmail)
                ?: error("Failed to parse refresh token response")
        }
    }
}

actual fun createRemoteScheduleStore(): RemoteScheduleStore = AndroidRemoteScheduleStore()
