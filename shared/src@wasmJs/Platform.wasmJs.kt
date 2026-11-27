package com.example.verdantacre

import androidx.compose.ui.platform.ClipEntry
import kotlin.js.ExperimentalWasmJsInterop

class WasmPlatform: Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()

@OptIn(ExperimentalWasmJsInterop::class)
private fun nowDouble(): Double = js("Date.now()")

@OptIn(ExperimentalWasmJsInterop::class)
actual fun getCurrentTimeMillis(): Long = nowDouble().toLong()

private val wasmStorageMap = mutableMapOf<String, String>()

actual fun writeStorage(key: String, value: String) {
    wasmStorageMap[key] = value
}

actual fun readStorage(key: String): String? {
    return wasmStorageMap[key]
}

actual fun createPlainTextClipEntry(text: String): ClipEntry {
    return ClipEntry.withPlainText(text)
}
