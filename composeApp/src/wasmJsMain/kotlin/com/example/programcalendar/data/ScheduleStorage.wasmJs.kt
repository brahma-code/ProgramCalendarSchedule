package com.example.programcalendar.data

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

private const val STORAGE_KEY = "program_schedule.json"
private const val CONFIG_STORAGE_KEY = "firestore_config.json"

private class WasmJsScheduleStorage : ScheduleStorage {
    override val storageLabel: String
        get() = "Auto-saved in browser localStorage key \"program_schedule.json\". Use Export JSON to download the updated file to your project folder."

    override fun readJson(): String? {
        return runCatching {
            window.localStorage.getItem(STORAGE_KEY)
        }.getOrNull()
    }

    override fun writeJson(json: String) {
        runCatching {
            window.localStorage.setItem(STORAGE_KEY, json)
        }
    }

    override fun exportJsonFile(json: String, fileName: String): Boolean {
        return runCatching {
            val parts = JsArray<JsAny?>()
            parts[0] = json.toJsString()
            val blob = Blob(parts, BlobPropertyBag(type = "application/json"))
            val url = URL.createObjectURL(blob)
            val link = document.createElement("a") as HTMLAnchorElement
            link.href = url
            link.download = fileName
            document.body?.appendChild(link)
            link.click()
            document.body?.removeChild(link)
            URL.revokeObjectURL(url)
            true
        }.getOrDefault(false)
    }

    override fun readConfigJson(): String? {
        return runCatching {
            window.localStorage.getItem(CONFIG_STORAGE_KEY)
        }.getOrNull()
    }

    override fun writeConfigJson(json: String) {
        runCatching {
            window.localStorage.setItem(CONFIG_STORAGE_KEY, json)
        }
    }
}

actual fun createScheduleStorage(): ScheduleStorage = WasmJsScheduleStorage()
