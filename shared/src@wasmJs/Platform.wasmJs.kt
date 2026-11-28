package com.example.verdantacre

import androidx.compose.ui.platform.ClipEntry
import kotlin.js.ExperimentalWasmJsInterop

class WasmPlatform : Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()

@OptIn(ExperimentalWasmJsInterop::class)
private fun nowDouble(): Double = js("Date.now()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun localDateKeyJs(): String = js(
    """{
        const d = new Date();
        const y = d.getFullYear();
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return y + '-' + m + '-' + day;
    }"""
)

@OptIn(ExperimentalWasmJsInterop::class)
actual fun getCurrentTimeMillis(): Long = nowDouble().toLong()

@OptIn(ExperimentalWasmJsInterop::class)
actual fun getCurrentLocalDateKey(): String = localDateKeyJs()

@OptIn(ExperimentalWasmJsInterop::class)
private fun browserWriteStorage(key: String, value: String): Boolean = js(
    """{
        try {
            if (typeof localStorage !== 'undefined') {
                localStorage.setItem(key, value);
                return true;
            }
        } catch (e) {}
        return false;
    }"""
)

@OptIn(ExperimentalWasmJsInterop::class)
private fun browserReadStorage(key: String): String? = js(
    """{
        try {
            if (typeof localStorage !== 'undefined') {
                return localStorage.getItem(key);
            }
        } catch (e) {}
        return null;
    }"""
)

private val wasmStorageMap = mutableMapOf<String, String>()

actual fun writeStorage(key: String, value: String) {
    wasmStorageMap[key] = value
    browserWriteStorage("verdantacre_$key", value)
}

actual fun readStorage(key: String): String? {
    return browserReadStorage("verdantacre_$key") ?: wasmStorageMap[key]
}

actual fun createPlainTextClipEntry(text: String): ClipEntry {
    return ClipEntry.withPlainText(text)
}
