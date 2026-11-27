package com.example.verdantacre

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import java.awt.datatransfer.StringSelection
import java.io.File

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()
actual fun getCurrentTimeMillis(): Long = System.currentTimeMillis()

actual fun writeStorage(key: String, value: String) {
    try {
        File(".verdantacre_$key.txt").writeText(value)
    } catch (_: Exception) {}
}

actual fun readStorage(key: String): String? {
    return try {
        val file = File(".verdantacre_$key.txt")
        if (file.exists()) file.readText() else null
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalComposeUiApi::class)
actual fun createPlainTextClipEntry(text: String): ClipEntry {
    return ClipEntry(StringSelection(text))
}
