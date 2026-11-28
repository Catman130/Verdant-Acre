package com.example.verdantacre

import androidx.compose.ui.platform.ClipEntry

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
expect fun getCurrentTimeMillis(): Long
expect fun getCurrentLocalDateKey(): String

expect fun writeStorage(key: String, value: String)
expect fun readStorage(key: String): String?

expect fun createPlainTextClipEntry(text: String): ClipEntry
