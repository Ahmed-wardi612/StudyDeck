package com.ahmed.studydeck

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.request.receiveText
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.NetworkInterface

/**
 * Small HTTP server that runs on the desktop while the Sync screen is open.
 * The phone sends its data with the PIN; the desktop merges it and sends the result back.
 */
class SyncServer(
    private val store: DeckStore,
    private val onSynced: (decks: Int, cards: Int) -> Unit,
) {
    val pin: String = (100_000..999_999).random().toString()

    private var server: EmbeddedServer<*, *>? = null

    fun start() {
        if (server != null) return
        server = embeddedServer(CIO, port = SYNC_PORT, host = "0.0.0.0") {
            routing {
                get("/ping") { call.respondText("StudyDeck") }

                post("/sync") {
                    if (call.request.headers[SYNC_PIN_HEADER] != pin) {
                        call.respond(HttpStatusCode.Unauthorized)
                        return@post
                    }
                    val remote = try {
                        SyncJson.decodeFromString(AppData.serializer(), call.receiveText())
                    } catch (_: Exception) {
                        call.respond(HttpStatusCode.BadRequest)
                        return@post
                    }
                    // Compose state must be changed on the UI thread
                    val merged = withContext(Dispatchers.Main) {
                        store.mergeAndSave(remote).also { result ->
                            onSynced(result.decks.size, result.decks.sumOf { it.cards.size })
                        }
                    }
                    call.respondText(
                        SyncJson.encodeToString(AppData.serializer(), merged),
                        ContentType.Application.Json,
                    )
                }
            }
        }.start(wait = false)
    }

    fun stop() {
        server?.stop(gracePeriodMillis = 500, timeoutMillis = 1_000)
        server = null
    }
}

/** Name fragments of virtual network adapters (VMs, WSL, Docker…) that a phone can't reach. */
private val VIRTUAL_ADAPTER_KEYWORDS = listOf(
    "VirtualBox", "VMware", "Hyper-V", "vEthernet", "WSL", "Docker", "Virtual",
)

private fun NetworkInterface.isVirtualAdapter(): Boolean {
    val names = listOfNotNull(displayName, name)
    return VIRTUAL_ADAPTER_KEYWORDS.any { keyword ->
        names.any { it.contains(keyword, ignoreCase = true) }
    }
}

/** This computer's local network (Wi-Fi / Ethernet) IPv4 addresses. */
fun localIpAddresses(): List<String> =
    NetworkInterface.getNetworkInterfaces().toList()
        .filter { it.isUp && !it.isLoopback && !it.isVirtual && !it.isVirtualAdapter() }
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .filter { it.isSiteLocalAddress }
        .mapNotNull { it.hostAddress }
        // VirtualBox's default host-only network
        .filterNot { it.startsWith("192.168.56.") }
