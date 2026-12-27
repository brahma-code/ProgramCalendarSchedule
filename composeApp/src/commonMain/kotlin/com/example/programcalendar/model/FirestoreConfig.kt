package com.example.programcalendar.model

import kotlinx.serialization.Serializable

@Serializable
data class FirestoreConfig(
    val enabled: Boolean = true,
    val projectId: String = "programcalendarschedule",
    val apiKey: String = "",
    val collection: String = "schedules",
    val documentId: String = "program_schedule",
    val idToken: String = "",
    val refreshToken: String = "",
    val userEmail: String = ""
)

sealed interface SyncStatus {
    data object LocalOnly : SyncStatus
    data object Syncing : SyncStatus
    data class Synced(val timestampIso: String) : SyncStatus
    data class Error(val message: String) : SyncStatus
}
