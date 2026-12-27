package com.example.programcalendar.data

import android.content.Context
import android.os.Environment
import java.io.File

object AndroidStorageContext {
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun filesDir(): File {
        return checkNotNull(appContext) {
            "AndroidStorageContext.init(context) must be called in MainActivity.onCreate()"
        }.filesDir
    }
}

private class AndroidScheduleStorage : ScheduleStorage {
    private val jsonFile: File
        get() = File(AndroidStorageContext.filesDir(), "program_schedule.json")

    private val configFile: File
        get() = File(AndroidStorageContext.filesDir(), "firestore_config.json")

    override val storageLabel: String
        get() = "Saved automatically to device app storage: files/program_schedule.json"

    override fun readJson(): String? {
        return runCatching {
            if (jsonFile.exists()) jsonFile.readText() else null
        }.getOrNull()
    }

    override fun writeJson(json: String) {
        runCatching {
            jsonFile.parentFile?.mkdirs()
            jsonFile.writeText(json)
        }
    }

    override fun exportJsonFile(json: String, fileName: String): Boolean {
        writeJson(json)
        return runCatching {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (downloadsDir != null && (downloadsDir.exists() || downloadsDir.mkdirs())) {
                File(downloadsDir, fileName).writeText(json)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    override fun readConfigJson(): String? {
        return runCatching {
            if (configFile.exists()) configFile.readText() else null
        }.getOrNull()
    }

    override fun writeConfigJson(json: String) {
        runCatching {
            configFile.parentFile?.mkdirs()
            configFile.writeText(json)
        }
    }
}

actual fun createScheduleStorage(): ScheduleStorage = AndroidScheduleStorage()
