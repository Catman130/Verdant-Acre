package com.example.verdantacre

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ClipEntry
import java.awt.datatransfer.StringSelection
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.LocalDate

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()
actual fun getCurrentTimeMillis(): Long = System.currentTimeMillis()
actual fun getCurrentLocalDateKey(): String = LocalDate.now().toString()

private fun jvmStorageDir(): File {
    val home = System.getProperty("user.home").orEmpty()
    val dir = if (home.isNotBlank()) File(home, ".verdantacre") else File(".verdantacre")
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return dir
}

private fun jvmStorageFile(key: String): File = File(jvmStorageDir(), "$key.txt")

actual fun writeStorage(key: String, value: String) {
    try {
        val target = jvmStorageFile(key)
        val tmp = File(target.parentFile, "$key.txt.tmp")
        tmp.writeText(value)
        try {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            target.writeText(value)
            tmp.delete()
        }
    } catch (_: Exception) {}
}

actual fun readStorage(key: String): String? {
    return try {
        val primary = jvmStorageFile(key)
        if (primary.exists()) {
            primary.readText()
        } else {
            val legacy = File(".verdantacre_$key.txt")
            if (legacy.exists()) legacy.readText() else null
        }
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalComposeUiApi::class)
actual fun createPlainTextClipEntry(text: String): ClipEntry {
    return ClipEntry(StringSelection(text))
}
