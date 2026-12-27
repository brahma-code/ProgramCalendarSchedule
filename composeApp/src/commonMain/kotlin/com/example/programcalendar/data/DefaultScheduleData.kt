package com.example.programcalendar.data

import com.example.programcalendar.model.ProgramScheduleData
import com.example.programcalendar.model.ProgramType
import kotlinx.serialization.json.Json

object DefaultScheduleData {
    val jsonFormatter: Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun defaultData(): ProgramScheduleData = ProgramScheduleData(
        schemaVersion = 1,
        programConfigs = ProgramType.entries.associate { it.displayName to it.defaultDaysBefore },
        entries = emptyList()
    )

    fun defaultJsonString(): String =
        jsonFormatter.encodeToString(ProgramScheduleData.serializer(), defaultData())
}
