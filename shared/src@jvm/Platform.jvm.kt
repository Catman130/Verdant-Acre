package com.example.verdantacre

class JVMPlatform: Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()
actual fun getCurrentTimeMillis(): Long = System.currentTimeMillis()
