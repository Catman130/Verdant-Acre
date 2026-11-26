package com.example.verdantacre

import kotlin.js.ExperimentalWasmJsInterop

class WasmPlatform: Platform {
    override val name: String = "Web with Kotlin/Wasm"
}

actual fun getPlatform(): Platform = WasmPlatform()

@OptIn(ExperimentalWasmJsInterop::class)
private fun nowDouble(): Double = js("Date.now()")

@OptIn(ExperimentalWasmJsInterop::class)
actual fun getCurrentTimeMillis(): Long = nowDouble().toLong()
