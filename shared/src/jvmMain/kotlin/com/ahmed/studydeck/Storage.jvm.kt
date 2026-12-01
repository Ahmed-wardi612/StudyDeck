package com.ahmed.studydeck

import java.io.File

/** Desktop data is stored in a ".studydeck" folder in the user's home directory. */
private val dataDir: File by lazy {
    File(System.getProperty("user.home"), ".studydeck").apply { mkdirs() }
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun readAppFile(name: String): String? =
    File(dataDir, name).takeIf { it.exists() }?.readText()

actual fun writeAppFile(name: String, content: String) {
    File(dataDir, name).writeText(content)
}
