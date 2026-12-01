package com.ahmed.studydeck

/**
 * Platform-specific functions.
 * Declared here in common code and implemented separately for Android (androidMain)
 * and Desktop (jvmMain) using expect/actual.
 */
expect fun currentTimeMillis(): Long

/** Reads a file from the app's private data folder, or returns null if it doesn't exist. */
expect fun readAppFile(name: String): String?

/** Writes a file to the app's private data folder. */
expect fun writeAppFile(name: String, content: String)
