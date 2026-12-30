package com.example.programcalendar.data

import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.FirestoreConfig
import com.example.programcalendar.model.ProgramType
import kotlinx.datetime.Clock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

data class RemoteScheduleDocument(
    val configs: Map<String, List<Int>>,
    val primaryEntries: List<CalendarEntry>,
    val updatedAtIso: String
)

data class AuthResult(
    val idToken: String,
    val refreshToken: String,
    val userEmail: String
)

interface RemoteScheduleStore {
    suspend fun fetchLatest(config: FirestoreConfig): Result<RemoteScheduleDocument?>
    suspend fun pushSchedule(
        config: FirestoreConfig,
        configs: Map<String, List<Int>>,
        primaryEntries: List<CalendarEntry>,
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
        return "$baseUrl?updateMask.fieldPaths=schemaVersion&updateMask.fieldPaths=configs&updateMask.fieldPaths=entries&updateMask.fieldPaths=updatedAt"
    }

    fun buildSignInUrl(apiKey: String): String {
        return "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=${apiKey.trim()}"
    }

    fun buildRefreshTokenUrl(apiKey: String): String {
        return "https://securetoken.googleapis.com/v1/token?key=${apiKey.trim()}"
    }

    fun buildPatchRequestBody(
        configs: Map<String, List<Int>>,
        primaryEntries: List<CalendarEntry>,
        updatedAtIso: String,
        schemaVersion: Int = 1
    ): String {
        val body = buildJsonObject {
            putJsonObject("fields") {
                putJsonObject("schemaVersion") {
                    put("integerValue", schemaVersion.toString())
                }
                putJsonObject("updatedAt") {
                    put("stringValue", updatedAtIso)
                }

                // 1. Program Configurations key-value map
                putJsonObject("configs") {
                    putJsonObject("mapValue") {
                        putJsonObject("fields") {
                            configs.forEach { (typeKey, daysList) ->
                                putJsonObject(typeKey) {
                                    putJsonObject("arrayValue") {
                                        putJsonArray("values") {
                                            daysList.forEach { day ->
                                                addJsonObject {
                                                    put("integerValue", day.toString())
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Primary Program Entries key-value map (grouped by program type)
                val entriesGroupedByType = primaryEntries
                    .filter { !it.isAutoEntry }
                    .groupBy { it.typeName }

                putJsonObject("entries") {
                    putJsonObject("mapValue") {
                        putJsonObject("fields") {
                            entriesGroupedByType.forEach { (typeKey, entryList) ->
                                putJsonObject(typeKey) {
                                    putJsonObject("arrayValue") {
                                        putJsonArray("values") {
                                            entryList.forEach { entry ->
                                                addJsonObject {
                                                    putJsonObject("mapValue") {
                                                        putJsonObject("fields") {
                                                            putJsonObject("id") {
                                                                put("stringValue", entry.id)
                                                            }
                                                            putJsonObject("date") {
                                                                put("stringValue", entry.dateIso)
                                                            }
                                                            putJsonObject("title") {
                                                                put("stringValue", entry.title)
                                                            }
                                                            if (!entry.endDateIso.isNullOrBlank()) {
                                                                putJsonObject("endDate") {
                                                                    put("stringValue", entry.endDateIso)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return body.toString()
    }

    fun parseRemoteDocument(responseJson: String): RemoteScheduleDocument? {
        return runCatching {
            val root = Json.parseToJsonElement(responseJson).jsonObject
            val fields = root["fields"]?.jsonObject ?: return null
            val updatedAtIso = fields["updatedAt"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content ?: ""

            // 1. Parse `configs` map
            val configsMapObj = fields["configs"]?.jsonObject?.get("mapValue")?.jsonObject?.get("fields")?.jsonObject
            val parsedConfigs = mutableMapOf<String, List<Int>>()

            configsMapObj?.forEach { (typeKey, typeVal) ->
                val arrayValues = typeVal.jsonObject["arrayValue"]?.jsonObject?.get("values")?.jsonArray
                val days = arrayValues?.mapNotNull { el ->
                    el.jsonObject["integerValue"]?.jsonPrimitive?.content?.toIntOrNull()
                }.orEmpty()
                parsedConfigs[typeKey] = days
            }

            val finalConfigs = ProgramType.entries.associate { type ->
                type.displayName to (parsedConfigs[type.displayName] ?: type.defaultDaysBefore)
            }

            // 2. Parse `entries` map (key: programType, value: list of entries)
            val entriesMapObj = fields["entries"]?.jsonObject?.get("mapValue")?.jsonObject?.get("fields")?.jsonObject
            val parsedEntries = mutableListOf<CalendarEntry>()

            entriesMapObj?.forEach { (typeKey, typeVal) ->
                val arrayValues = typeVal.jsonObject["arrayValue"]?.jsonObject?.get("values")?.jsonArray
                arrayValues?.forEach { entryElement ->
                    val entryFields = entryElement.jsonObject["mapValue"]?.jsonObject?.get("fields")?.jsonObject
                    if (entryFields != null) {
                        val id = entryFields["id"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content
                            ?: "entry_${Clock.System.now().toEpochMilliseconds()}_${parsedEntries.size}"
                        val dateIso = entryFields["date"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content
                        val endDateIso = entryFields["endDate"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content
                        val title = entryFields["title"]?.jsonObject?.get("stringValue")?.jsonPrimitive?.content ?: typeKey

                        if (!dateIso.isNullOrBlank()) {
                            parsedEntries.add(
                                CalendarEntry(
                                    id = id,
                                    dateIso = dateIso,
                                    title = title,
                                    typeName = typeKey,
                                    isAutoEntry = false,
                                    parentEntryId = null,
                                    daysBefore = null,
                                    endDateIso = endDateIso
                                )
                            )
                        }
                    }
                }
            }

            RemoteScheduleDocument(
                configs = finalConfigs,
                primaryEntries = parsedEntries,
                updatedAtIso = updatedAtIso
            )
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
