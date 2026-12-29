package com.example.programcalendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.example.programcalendar.data.ScheduleRepository
import com.example.programcalendar.data.createRemoteScheduleStore
import com.example.programcalendar.data.createScheduleStorage
import com.example.programcalendar.model.FirestoreConfig
import com.example.programcalendar.model.ProgramScheduleData
import com.example.programcalendar.model.SyncStatus
import com.example.programcalendar.theme.AutumnCalendarTheme
import com.example.programcalendar.ui.CalendarScreen
import com.example.programcalendar.ui.SettingsScreen
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private enum class AppRoute {
    CALENDAR,
    SETTINGS
}

@Composable
fun App() {
    AutumnCalendarTheme {
        val repository = remember { ScheduleRepository(createScheduleStorage()) }
        val remoteStore = remember { createRemoteScheduleStore() }
        val coroutineScope = rememberCoroutineScope()

        var scheduleData by remember { mutableStateOf(repository.loadSchedule()) }
        var firestoreConfig by remember { mutableStateOf(repository.loadFirestoreConfig()) }
        var syncStatus by remember {
            mutableStateOf<SyncStatus>(
                if (firestoreConfig.enabled && firestoreConfig.projectId.isNotBlank()) {
                    SyncStatus.Syncing
                } else {
                    SyncStatus.LocalOnly
                }
            )
        }
        var currentRoute by remember { mutableStateOf(AppRoute.CALENDAR) }
        var pendingPushJob by remember { mutableStateOf<Job?>(null) }

        val today = remember {
            Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        }

        fun performPull(config: FirestoreConfig) {
            val activeConfig = config.copy(
                enabled = true,
                projectId = config.projectId.ifBlank { "programcalendarschedule" },
                collection = config.collection.ifBlank { "schedules" },
                documentId = config.documentId.ifBlank { "program_schedule" }
            )
            coroutineScope.launch {
                val result = remoteStore.fetchLatest(activeConfig)
                result.onSuccess { remoteDoc ->
                    if (remoteDoc != null) {
                        val currentLocalJson = repository.toPrettyJson(scheduleData)
                        if (remoteDoc.jsonPayload != currentLocalJson) {
                            val parsed = repository.importFromJson(remoteDoc.jsonPayload)
                            parsed.onSuccess { updated ->
                                scheduleData = updated
                                syncStatus = SyncStatus.Synced(remoteDoc.updatedAtIso.ifEmpty { "just now" })
                            }.onFailure { err ->
                                syncStatus = SyncStatus.Error("Parse error: ${err.message}")
                            }
                        } else {
                            syncStatus = SyncStatus.Synced(remoteDoc.updatedAtIso.ifEmpty { "just now" })
                        }
                    } else {
                        // First run - push local schedule to initialize Firestore document
                        val jsonPayload = repository.toPrettyJson(scheduleData)
                        val nowIso = Clock.System.now().toString()
                        remoteStore.pushSchedule(activeConfig, jsonPayload, nowIso).onSuccess {
                            syncStatus = SyncStatus.Synced("just now")
                        }.onFailure { err ->
                            syncStatus = SyncStatus.Error(err.message ?: "Push error")
                        }
                    }
                }.onFailure { err ->
                    syncStatus = SyncStatus.Error(err.message ?: "Fetch error")
                }
            }
        }

        fun performPushNow(currentData: ProgramScheduleData, config: FirestoreConfig) {
            val activeConfig = config.copy(
                enabled = true,
                projectId = config.projectId.ifBlank { "programcalendarschedule" },
                collection = config.collection.ifBlank { "schedules" },
                documentId = config.documentId.ifBlank { "program_schedule" }
            )
            pendingPushJob?.cancel()
            coroutineScope.launch {
                syncStatus = SyncStatus.Syncing
                val jsonPayload = repository.toPrettyJson(currentData)
                val nowIso = Clock.System.now().toString()
                val pushResult = remoteStore.pushSchedule(activeConfig, jsonPayload, nowIso)
                pushResult.onSuccess {
                    syncStatus = SyncStatus.Synced("just now")
                }.onFailure { err ->
                    syncStatus = SyncStatus.Error(err.message ?: "Push error")
                }
            }
        }

        // Sync once on page load / refresh
        LaunchedEffect(firestoreConfig.enabled, firestoreConfig.projectId) {
            performPull(firestoreConfig)
        }

        when (currentRoute) {
            AppRoute.CALENDAR -> {
                CalendarScreen(
                    today = today,
                    scheduleData = scheduleData,
                    onAddEntry = { date, title, type ->
                        val updated = repository.addEntryWithAutoEntries(
                            current = scheduleData,
                            programDate = date,
                            title = title,
                            type = type
                        )
                        scheduleData = updated
                        performPushNow(updated, firestoreConfig)
                    },
                    onDeleteEntry = { entryId ->
                        val updated = repository.deleteEntry(
                            current = scheduleData,
                            entryId = entryId
                        )
                        scheduleData = updated
                        performPushNow(updated, firestoreConfig)
                    },
                    onOpenSettings = { currentRoute = AppRoute.SETTINGS }
                )
            }

            AppRoute.SETTINGS -> {
                SettingsScreen(
                    programConfigs = scheduleData.programConfigs,
                    onSaveConfigs = { updatedConfigs ->
                        val updated = scheduleData.copy(programConfigs = updatedConfigs)
                        scheduleData = updated
                        repository.saveSchedule(updated)
                        performPushNow(updated, firestoreConfig)
                    },
                    onBack = { currentRoute = AppRoute.CALENDAR }
                )
            }
        }
    }
}
