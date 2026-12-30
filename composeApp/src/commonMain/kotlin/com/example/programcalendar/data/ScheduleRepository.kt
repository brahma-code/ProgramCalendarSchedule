package com.example.programcalendar.data

import com.example.programcalendar.model.CalendarEntry
import com.example.programcalendar.model.FirestoreConfig
import com.example.programcalendar.model.ProgramScheduleData
import com.example.programcalendar.model.ProgramType
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

class ScheduleRepository(
    private val storage: ScheduleStorage
) {
    private val json = DefaultScheduleData.jsonFormatter

    val storageDescription: String
        get() = storage.storageLabel

    /**
     * In-memory initial template data.
     * Persistence is handled exclusively via Cloud Firestore.
     */
    fun loadSchedule(): ProgramScheduleData {
        return DefaultScheduleData.defaultData()
    }

    fun saveSchedule(data: ProgramScheduleData) {
        // No local disk/browser caching. Firestore is the sole source of truth.
    }

    fun loadFirestoreConfig(): FirestoreConfig {
        return FirestoreConfig(
            enabled = true,
            projectId = "programcalendarschedule",
            collection = "schedules",
            documentId = "program_schedule"
        )
    }

    fun saveFirestoreConfig(config: FirestoreConfig) {
        // Configuration is fixed for Cloud Firestore integration.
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
            parsed.copy(programConfigs = mergedConfigs)
        }
    }

    fun toPrettyJson(data: ProgramScheduleData): String =
        json.encodeToString(ProgramScheduleData.serializer(), data)

    fun createFromPrimaryEntries(
        configs: Map<String, List<Int>>,
        primaryEntries: List<CalendarEntry>
    ): ProgramScheduleData {
        val mergedConfigs = ProgramType.entries.associate { type ->
            type.displayName to (configs[type.displayName] ?: type.defaultDaysBefore)
        }
        val baseData = ProgramScheduleData(
            programConfigs = mergedConfigs,
            entries = primaryEntries.filter { !it.isAutoEntry }
        )
        return updateProgramConfigsAndRecalculateAutoEntries(baseData, mergedConfigs)
    }

    /**
     * Generates all program calendar entries for a primary program entry:
     * 1. Multi-day span entries from Start Date to End Date:
     *    - Day 1: "<title> starts" (if multi-day) or "<title>" (if single-day)
     *    - Day 2..N-1: "<title> Day 2", etc.
     *    - Day N: "<title> Last day"
     * 2. Countdown auto-entries before Start Date based on [configuredOffsets].
     */
    private fun generateEntriesForPrimaryProgram(
        primary: CalendarEntry,
        configuredOffsets: List<Int>
    ): List<CalendarEntry> {
        val result = mutableListOf<CalendarEntry>()
        val startDate = primary.date
        val parsedEndDate = primary.endDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val effectiveEndDate = if (parsedEndDate != null && parsedEndDate >= startDate) parsedEndDate else startDate

        val rawTitle = primary.title.removeSuffix(" starts").trim()

        var totalDays = 0
        var d = startDate
        while (d <= effectiveEndDate) {
            totalDays++
            d = d.plus(1, DateTimeUnit.DAY)
        }

        // 1. Program span entries (Start Date to End Date)
        var currentDate = startDate
        var dayNumber = 1
        while (currentDate <= effectiveEndDate) {
            val displayTitle = if (totalDays <= 1) {
                rawTitle
            } else if (dayNumber == 1) {
                "$rawTitle starts"
            } else if (dayNumber == totalDays) {
                "$rawTitle Last day"
            } else {
                "$rawTitle Day $dayNumber"
            }

            if (dayNumber == 1) {
                result.add(
                    primary.copy(
                        dateIso = currentDate.toString(),
                        title = displayTitle,
                        isAutoEntry = false,
                        endDateIso = if (totalDays > 1) effectiveEndDate.toString() else null
                    )
                )
            } else {
                result.add(
                    CalendarEntry(
                        id = "${primary.id}_span_$dayNumber",
                        dateIso = currentDate.toString(),
                        title = displayTitle,
                        typeName = primary.typeName,
                        isAutoEntry = true,
                        parentEntryId = primary.id,
                        daysBefore = null
                    )
                )
            }

            currentDate = currentDate.plus(1, DateTimeUnit.DAY)
            dayNumber++
        }

        // 2. Countdown auto-entries before Start Date
        configuredOffsets.forEach { daysBefore ->
            val targetDate = startDate.minus(daysBefore, DateTimeUnit.DAY)
            val labelText = if (daysBefore == 1) {
                "1 day for ${primary.typeName}"
            } else {
                "$daysBefore days for ${primary.typeName}"
            }
            result.add(
                CalendarEntry(
                    id = "${primary.id}_auto_$daysBefore",
                    dateIso = targetDate.toString(),
                    title = labelText,
                    typeName = primary.typeName,
                    isAutoEntry = true,
                    parentEntryId = primary.id,
                    daysBefore = daysBefore
                )
            )
        }

        return result
    }

    /**
     * Adds a primary program entry from [programDate] to [endDate] and automatically populates
     * multi-day span entries and countdown entries on `(programDate - n days)`.
     */
    fun addEntryWithAutoEntries(
        current: ProgramScheduleData,
        programDate: LocalDate,
        endDate: LocalDate = programDate,
        title: String,
        type: ProgramType
    ): ProgramScheduleData {
        val parentId = "entry_${Clock.System.now().toEpochMilliseconds()}_${current.entries.size}"
        val effectiveEndDate = if (endDate >= programDate) endDate else programDate
        val primaryEntry = CalendarEntry(
            id = parentId,
            dateIso = programDate.toString(),
            title = title.trim(),
            typeName = type.displayName,
            isAutoEntry = false,
            parentEntryId = null,
            daysBefore = null,
            endDateIso = if (effectiveEndDate > programDate) effectiveEndDate.toString() else null
        )

        val configuredOffsets = current.programConfigs[type.displayName]
            ?.filter { it in 1..21 }
            ?.distinct()
            ?.sortedDescending()
            ?: type.defaultDaysBefore

        val generatedEntries = generateEntriesForPrimaryProgram(primaryEntry, configuredOffsets)

        return current.copy(entries = current.entries + generatedEntries)
    }

    /**
     * Deletes an entry. Deletes the primary program entry, all of its multi-day span entries,
     * and all of its linked auto-entries.
     */
    fun deleteEntry(
        current: ProgramScheduleData,
        entryId: String
    ): ProgramScheduleData {
        val targetEntry = current.entries.firstOrNull { it.id == entryId }
        val mainId = targetEntry?.parentEntryId ?: entryId
        val updatedEntries = current.entries.filterNot {
            it.id == mainId || it.parentEntryId == mainId
        }
        return current.copy(entries = updatedEntries)
    }

    /**
     * Updates program configurations and recalculates auto-entries and span entries
     * for all existing primary program entries.
     */
    fun updateProgramConfigsAndRecalculateAutoEntries(
        current: ProgramScheduleData,
        newConfigs: Map<String, List<Int>>
    ): ProgramScheduleData {
        val primaryEntries = current.entries.filter { !it.isAutoEntry }
        val newGeneratedEntries = primaryEntries.flatMap { primary ->
            val pType = primary.programType
            val configuredOffsets = (newConfigs[pType.displayName] ?: pType.defaultDaysBefore)
                .filter { it in 1..21 }
                .distinct()
                .sortedDescending()

            generateEntriesForPrimaryProgram(primary, configuredOffsets)
        }

        return current.copy(
            programConfigs = newConfigs,
            entries = newGeneratedEntries
        )
    }

    /**
     * Toggles a specific day offset (`1..14`, corresponding to `Day-1..Day-14`)
     * for a given [type].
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
        return current.copy(programConfigs = updatedConfigs)
    }

    fun resetConfigsToDefaults(current: ProgramScheduleData): ProgramScheduleData {
        return current.copy(
            programConfigs = ProgramType.entries.associate { it.displayName to it.defaultDaysBefore }
        )
    }
}
