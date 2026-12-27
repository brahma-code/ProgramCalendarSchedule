package com.example.programcalendar.data

/**
 * Multiplatform storage abstraction for reading and writing `program_schedule.json`
 * and local Firestore sync configuration `firestore_config.json`.
 */
interface ScheduleStorage {
    val storageLabel: String
    fun readJson(): String?
    fun writeJson(json: String)
    fun exportJsonFile(json: String, fileName: String = "program_schedule.json"): Boolean
    fun readConfigJson(): String?
    fun writeConfigJson(json: String)
}

expect fun createScheduleStorage(): ScheduleStorage
