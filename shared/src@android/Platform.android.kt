package com.example.verdantacre

import android.content.ClipData
import android.os.Build
import androidx.compose.ui.platform.ClipEntry

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()
actual fun getCurrentTimeMillis(): Long = System.currentTimeMillis()

private val androidStorageMap = mutableMapOf<String, String>()

actual fun writeStorage(key: String, value: String) {
    androidStorageMap[key] = value
}

actual fun readStorage(key: String): String? {
    return androidStorageMap[key]
}

actual fun createPlainTextClipEntry(text: String): ClipEntry {
    return ClipEntry(ClipData.newPlainText("Verdant Acre Backup", text))
}
