package com.example.programcalendar.data

import com.example.programcalendar.model.FirestoreConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

data class RemoteDocument(
    val jsonPayload: String,
    val updatedAtIso: String
)

data class AuthResult(
    val idToken: String,
    val refreshToken: String,
    val userEmail: String
)

interface RemoteScheduleStore {
    suspend fun fetchLatest(config: FirestoreConfig): Result<RemoteDocument?>
    suspend fun pushSchedule(
        config: FirestoreConfig,
        jsonPayload: String,
        updatedAtIso: String
    ): Result<Unit>
    suspend fun signInWithPassword(
        config: FirestoreConfig,
        email: String,
        password: String
    ): Result<AuthResult>
    suspend fun refreshToken(config: FirestoreConfig): Result<AuthResult>
}

expect fun createRemoteScheduleStore(): RemoteScheduleStore

object FirestoreRestHelper {
    fun buildDocumentUrl(config: FirestoreConfig): String {
        val proj = config.projectId.trim()
        val col = config.collection.trim().ifEmpty { "schedules" }
        val doc = config.documentId.trim().ifEmpty { "program_schedule" }
        return "https://firestore.googleapis.com/v1/projects/$proj/databases/(default)/documents/$col/$doc"
    }

    fun buildPatchUrl(config: FirestoreConfig): String {
        val baseUrl = buildDocumentUrl(config)
        return "$baseUrl?updateMask.fieldPaths=schemaVersion&updateMask.fieldPaths=jsonPayload&updateMask.fieldPaths=updatedAt"
    }

    fun buildSignInUrl(apiKey: String): String {
        return "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${apiKey.trim()}"
    }

    fun buildRefreshTokenUrl(apiKey: String): String {
        return "https://securetoken.googleapis.com/v1/token?key=${apiKey.trim()}"
    }

    fun buildPatchRequestBody(jsonPayload: String, updatedAtIso: String, schemaVersion: Int = 1): String {
        val body = buildJsonObject {
            putJsonObject("fields") {
                putJsonObject("schemaVersion") {
                    put("integerValue", schemaVersion.toString())
                }
                putJsonObject("jsonPayload") {
                    put("stringValue", jsonPayload)
                }
                putJsonObject("updatedAt") {
                    put("stringValue", updatedAtIso)
                }
            }
        }
        return body.toString()
    }

    fun parseRemoteDocument(responseJson: String): RemoteDocument? {
        return runCatching {
            val root = Json.parseToJsonElement(responseJson).jsonObject
            val fields = root["fields"]?.jsonObject ?: return null
            val jsonPayload = fields["jsonPayload"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content ?: return null
            val updatedAtIso = fields["updatedAt"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content ?: ""
            RemoteDocument(jsonPayload = jsonPayload, updatedAtIso = updatedAtIso)
        }.getOrNull()
    }

    fun parseAuthResponse(responseJson: String, defaultEmail: String = ""): AuthResult? {
        return runCatching {
            val root = Json.parseToJsonElement(responseJson).jsonObject
            val idToken = root["idToken"]?.jsonPrimitive?.content
                ?: root["id_token"]?.jsonPrimitive?.content
                ?: return null
            val refreshToken = root["refreshToken"]?.jsonPrimitive?.content
                ?: root["refresh_token"]?.jsonPrimitive?.content
                ?: ""
            val email = root["email"]?.jsonPrimitive?.content ?: defaultEmail
            AuthResult(idToken = idToken, refreshToken = refreshToken, userEmail = email)
        }.getOrNull()
    }
}
