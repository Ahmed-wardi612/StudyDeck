package com.ahmed.studydeck

import java.io.File

/** Set this once in MainActivity: AndroidStorage.filesDir = filesDir */
object AndroidStorage {
    lateinit var filesDir: File
}

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun readAppFile(name: String): String? =
    File(AndroidStorage.filesDir, name).takeIf { it.exists() }?.readText()

actual fun writeAppFile(name: String, content: String) {
    File(AndroidStorage.filesDir, name).writeText(content)
}
