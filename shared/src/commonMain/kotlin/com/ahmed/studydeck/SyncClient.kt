package com.ahmed.studydeck

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json

/** Port the desktop app listens on for sync requests. */
const val SYNC_PORT = 8765

/** HTTP header carrying the PIN shown on the desktop app. */
const val SYNC_PIN_HEADER = "X-StudyDeck-Pin"

/** JSON format shared by the sync client (phone) and server (desktop). */
val SyncJson = Json { ignoreUnknownKeys = true }

class SyncException(message: String) : Exception(message)

/** Sends this device's data to the desktop app and gets the merged result back. */
class SyncClient : AutoCloseable {
    private val http = HttpClient(CIO) {
        install(HttpTimeout) {
            connectTimeoutMillis = 5_000
            requestTimeoutMillis = 15_000
        }
    }

    suspend fun sync(address: String, pin: String, local: AppData): AppData {
        val host = address.trim().removePrefix("http://").trimEnd('/')
        val url = if (":" in host) "http://$host/sync" else "http://$host:$SYNC_PORT/sync"

        val response = http.post(url) {
            header(SYNC_PIN_HEADER, pin.trim())
            contentType(ContentType.Application.Json)
            setBody(SyncJson.encodeToString(AppData.serializer(), local))
        }

        if (response.status == HttpStatusCode.Unauthorized) {
            throw SyncException("Wrong PIN. Check the PIN shown on the desktop app.")
        }
        if (!response.status.isSuccess()) {
            throw SyncException("The desktop app answered with an error (${response.status.value}).")
        }
        return SyncJson.decodeFromString(AppData.serializer(), response.bodyAsText())
    }

    override fun close() = http.close()
}
