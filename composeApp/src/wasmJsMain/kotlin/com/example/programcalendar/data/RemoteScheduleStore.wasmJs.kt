package com.example.programcalendar.data

import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.FirestoreConfig
import kotlinx.browser.window
import kotlinx.coroutines.suspendCancellableCoroutine
import org.w3c.fetch.Headers
import org.w3c.fetch.RequestInit
import org.w3c.fetch.Response
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.js.JsAny
import kotlin.js.Promise

@Suppress("UNCHECKED_CAST")
private suspend fun <T : JsAny?> Promise<T>.await(): T = suspendCancellableCoroutine { continuation ->
    this.then(
        onFulfilled = { result ->
            continuation.resume(result)
            null
        },
        onRejected = { error ->
            continuation.resumeWithException(Throwable(error.toString()))
            null
        }
    )
}

@JsFun("(method, headers) => ({ method: method, headers: headers })")
private external fun jsCreateRequestInit(method: String, headers: Headers): RequestInit

@JsFun("(method, headers, body) => ({ method: method, headers: headers, body: body })")
private external fun jsCreateRequestInitWithBody(method: String, headers: Headers, body: JsAny): RequestInit

private fun createFetchInit(method: String, headers: Headers, body: String? = null): RequestInit {
    return if (body != null) {
        jsCreateRequestInitWithBody(method, headers, body.toJsString())
    } else {
        jsCreateRequestInit(method, headers)
    }
}

private class WasmJsRemoteScheduleStore : RemoteScheduleStore {

    override suspend fun fetchLatest(config: FirestoreConfig): Result<RemoteScheduleDocument?> {
        return runCatching {
            if (config.projectId.isBlank()) return@runCatching null
            val urlString = FirestoreRestHelper.buildDocumentUrl(config)

            val headers = Headers()
            headers.append("Cache-Control", "no-cache")
            if (config.idToken.isNotBlank()) {
                headers.append("Authorization", "Bearer ${config.idToken}")
            }

            val init = createFetchInit("GET", headers)

            val response: Response = window.fetch(urlString, init).await()
            val status = response.status.toInt()
            if (status == 404) {
                return@runCatching null
            }

            val bodyText = response.text().await().toString()
            if (status !in 200..299) {
                error("Firestore fetch failed ($status): $bodyText")
            }

            FirestoreRestHelper.parseRemoteDocument(bodyText)
        }
    }

    override suspend fun pushSchedule(
        config: FirestoreConfig,
        configs: Map<String, List<Int>>,
        primaryEntries: List<CalendarEntry>,
        updatedAtIso: String
    ): Result<Unit> {
        return runCatching {
            if (config.projectId.isBlank()) error("Project ID is missing")
            val urlString = FirestoreRestHelper.buildPatchUrl(config)
            val patchBody = FirestoreRestHelper.buildPatchRequestBody(configs, primaryEntries, updatedAtIso)

            val headers = Headers()
            headers.append("Content-Type", "application/json")
            if (config.idToken.isNotBlank()) {
                headers.append("Authorization", "Bearer ${config.idToken}")
            }

            val init = createFetchInit("PATCH", headers, patchBody)

            val response: Response = window.fetch(urlString, init).await()
            val status = response.status.toInt()
            if (status !in 200..299) {
                val bodyText = response.text().await().toString()
                error("Firestore push failed ($status): $bodyText")
            }
            Unit
        }
    }

    override suspend fun signInWithPassword(
        config: FirestoreConfig,
        email: String,
        password: String
    ): Result<AuthResult> {
        return runCatching {
            if (config.apiKey.isBlank()) error("API Key is missing")
            val urlString = FirestoreRestHelper.buildSignInUrl(config.apiKey)
            val payload = "{\"email\":\"${email.trim()}\",\"password\":\"${password.trim()}\",\"returnSecureToken\":true}"

            val headers = Headers()
            headers.append("Content-Type", "application/json")

            val init = createFetchInit("POST", headers, payload)

            val response: Response = window.fetch(urlString, init).await()
            val status = response.status.toInt()
            val bodyText = response.text().await().toString()
            if (status !in 200..299) {
                error("Authentication failed ($status): $bodyText")
            }

            FirestoreRestHelper.parseAuthResponse(bodyText, email)
                ?: error("Failed to parse auth response")
        }
    }

    override suspend fun refreshToken(config: FirestoreConfig): Result<AuthResult> {
        return runCatching {
            if (config.apiKey.isBlank() || config.refreshToken.isBlank()) {
                error("API Key or refresh token is missing")
            }
            val urlString = FirestoreRestHelper.buildRefreshTokenUrl(config.apiKey)
            val payload = "{\"grant_type\":\"refresh_token\",\"refresh_token\":\"${config.refreshToken}\"}"

            val headers = Headers()
            headers.append("Content-Type", "application/json")

            val init = createFetchInit("POST", headers, payload)

            val response: Response = window.fetch(urlString, init).await()
            val status = response.status.toInt()
            val bodyText = response.text().await().toString()
            if (status !in 200..299) {
                error("Token refresh failed ($status): $bodyText")
            }

            FirestoreRestHelper.parseAuthResponse(bodyText, config.userEmail)
                ?: error("Failed to parse refresh token response")
        }
    }
}

actual fun createRemoteScheduleStore(): RemoteScheduleStore = WasmJsRemoteScheduleStore()
