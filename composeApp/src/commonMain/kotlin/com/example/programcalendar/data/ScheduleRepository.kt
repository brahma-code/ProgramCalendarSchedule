package com.example.programcalendar.data

import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.FirestoreConfig
import com.example.programcalendar.model.ProgramScheduleData
import com.example.programcalendar.model.ProgramType
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

class ScheduleRepository(
    private val storage: ScheduleStorage
) {
    private val json = DefaultScheduleData.jsonFormatter

    val storageDescription: String
        get() = storage.storageLabel

    fun loadSchedule(): ProgramScheduleData {
        val raw = storage.readJson() ?: return DefaultScheduleData.defaultData().also { saveSchedule(it) }
        return runCatching {
            val parsed = json.decodeFromString(ProgramScheduleData.serializer(), raw)
            // Ensure all 7 program types exist in programConfigs even if loaded from an older JSON
            val mergedConfigs = ProgramType.entries.associate { type ->
                type.displayName to (parsed.programConfigs[type.displayName] ?: type.defaultDaysBefore)
            }
            parsed.copy(programConfigs = mergedConfigs)
        }.getOrElse {
            DefaultScheduleData.defaultData()
        }
    }

    fun saveSchedule(data: ProgramScheduleData) {
        val encoded = json.encodeToString(ProgramScheduleData.serializer(), data)
        storage.writeJson(encoded)
    }

    fun loadFirestoreConfig(): FirestoreConfig {
        val raw = storage.readConfigJson() ?: return FirestoreConfig()
        return runCatching {
            val parsed = json.decodeFromString(FirestoreConfig.serializer(), raw)
            parsed.copy(
                enabled = true,
                projectId = parsed.projectId.ifBlank { "programcalendarschedule" },
                collection = parsed.collection.ifBlank { "schedules" },
                documentId = parsed.documentId.ifBlank { "program_schedule" }
            )
        }.getOrDefault(FirestoreConfig())
    }

    fun saveFirestoreConfig(config: FirestoreConfig) {
        val encoded = json.encodeToString(FirestoreConfig.serializer(), config)
        storage.writeConfigJson(encoded)
    }

    fun exportToJsonFile(data: ProgramScheduleData): Boolean {
        val encoded = json.encodeToString(ProgramScheduleData.serializer(), data)
        return storage.exportJsonFile(encoded, "program_schedule.json")
    }

    fun importFromJson(rawJson: String): Result<ProgramScheduleData> {
        return runCatching {
            val parsed = json.decodeFromString(ProgramScheduleData.serializer(), rawJson)
            val mergedConfigs = ProgramType.entries.associate { type ->
                type.displayName to (parsed.programConfigs[type.displayName] ?: type.defaultDaysBefore)
            }
            val normalized = parsed.copy(programConfigs = mergedConfigs)
            saveSchedule(normalized)
            normalized
        }
    }

    fun toPrettyJson(data: ProgramScheduleData): String =
        json.encodeToString(ProgramScheduleData.serializer(), data)

    /**
     * Adds a primary program entry on [programDate] and automatically populates countdown
     * entries on `(programDate - n days)` for each configured day offset `n`.
     */
    fun addEntryWithAutoEntries(
        current: ProgramScheduleData,
        programDate: LocalDate,
        title: String,
        type: ProgramType
    ): ProgramScheduleData {
        val parentId = "entry_${Clock.System.now().toEpochMilliseconds()}_${current.entries.size}"
        val mainEntry = CalendarEntry(
            id = parentId,
            dateIso = programDate.toString(),
            title = title.trim(),
            typeName = type.displayName,
            isAutoEntry = false,
            parentEntryId = null,
            daysBefore = null
        )

        val configuredOffsets = current.programConfigs[type.displayName]
            ?.filter { it in 1..21 }
            ?.distinct()
            ?.sortedDescending()
            ?: type.defaultDaysBefore

        val autoEntries = configuredOffsets.map { daysBefore ->
            val targetDate = programDate.minus(daysBefore, DateTimeUnit.DAY)
            val labelText = if (daysBefore == 1) {
                "1 day for ${type.displayName}"
            } else {
                "$daysBefore days for ${type.displayName}"
            }
            CalendarEntry(
                id = "${parentId}_auto_$daysBefore",
                dateIso = targetDate.toString(),
                title = labelText,
                typeName = type.displayName,
                isAutoEntry = true,
                parentEntryId = parentId,
                daysBefore = daysBefore
            )
        }

        val updated = current.copy(entries = current.entries + mainEntry + autoEntries)
        saveSchedule(updated)
        return updated
    }

    /**
     * Deletes an entry. If it is a main program entry, all of its linked auto-entries
     * are deleted as well.
     */
    fun deleteEntry(
        current: ProgramScheduleData,
        entryId: String
    ): ProgramScheduleData {
        val updatedEntries = current.entries.filterNot {
            it.id == entryId || it.parentEntryId == entryId
        }
        val updated = current.copy(entries = updatedEntries)
        saveSchedule(updated)
        return updated
    }

    /**
     * Toggles a specific day offset (`1..14`, corresponding to `Day-1..Day-14`)
     * for a given [type] and saves to `program_schedule.json`.
     */
    fun toggleDayOffset(
        current: ProgramScheduleData,
        type: ProgramType,
        dayOffset: Int
    ): ProgramScheduleData {
        val existing = current.programConfigs[type.displayName] ?: type.defaultDaysBefore
        val updatedSet = if (existing.contains(dayOffset)) {
            existing - dayOffset
        } else {
            (existing + dayOffset).distinct().sortedDescending()
        }
        val updatedConfigs = current.programConfigs.toMutableMap().apply {
            put(type.displayName, updatedSet)
        }
        val updated = current.copy(programConfigs = updatedConfigs)
        saveSchedule(updated)
        return updated
    }

    fun resetConfigsToDefaults(current: ProgramScheduleData): ProgramScheduleData {
        val updated = current.copy(
            programConfigs = ProgramType.entries.associate { it.displayName to it.defaultDaysBefore }
        )
        saveSchedule(updated)
        return updated
    }
}
