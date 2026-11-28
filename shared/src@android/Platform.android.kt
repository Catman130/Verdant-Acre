package com.example.verdantacre

import android.content.ClipData
import android.content.Context
import android.os.Build
import androidx.compose.ui.platform.ClipEntry
import java.util.Calendar

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()
actual fun getCurrentTimeMillis(): Long = System.currentTimeMillis()
actual fun getCurrentLocalDateKey(): String {
    val cal = Calendar.getInstance()
    val year = cal.get(Calendar.YEAR)
    val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
    val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    return "$year-$month-$day"
}

private const val PREFS_NAME = "verdant_acre_storage"
private var appContext: Context? = null
private val androidStorageMap = mutableMapOf<String, String>()

fun initAndroidStorage(context: Context) {
    appContext = context.applicationContext
}

actual fun writeStorage(key: String, value: String) {
    androidStorageMap[key] = value
    try {
        appContext
            ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(key, value)
            ?.apply()
    } catch (_: Exception) {}
}

actual fun readStorage(key: String): String? {
    val context = appContext
    if (context != null) {
        try {
            return context
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(key, null)
        } catch (_: Exception) {}
    }
    return androidStorageMap[key]
}

actual fun createPlainTextClipEntry(text: String): ClipEntry {
    return ClipEntry(ClipData.newPlainText("Verdant Acre Backup", text))
}
