package com.ahmed.studydeck

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private const val LAST_ADDRESS_FILE = "sync-address.txt"

/** Android side: connects to the desktop app using its address and PIN. */
@Composable
actual fun SyncScreen(store: DeckStore, onBack: () -> Unit) {
    val client = remember { SyncClient() }
    DisposableEffect(client) { onDispose { client.close() } }
    val scope = rememberCoroutineScope()

    var address by remember { mutableStateOf(readAppFile(LAST_ADDRESS_FILE).orEmpty()) }
    var pin by remember { mutableStateOf("") }
    var syncing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    fun startSync() {
        syncing = true
        status = null
        writeAppFile(LAST_ADDRESS_FILE, address.trim())
        scope.launch {
            status = try {
                val merged = client.sync(address, pin, store.snapshot())
                store.mergeAndSave(merged)
                val cardCount = merged.decks.sumOf { it.cards.size }
                "Synced! ${merged.decks.size} decks and $cardCount cards are now on both devices."
            } catch (e: CancellationException) {
                throw e
            } catch (e: SyncException) {
                e.message
            } catch (_: Exception) {
                "Couldn't reach the desktop app. Check the address, that both devices are on the " +
                    "same Wi-Fi, and that the Sync screen is open on the computer."
            }
            syncing = false
        }
    }

    SyncScaffold(onBack = onBack) {
        Text("Sync with your computer", style = MaterialTheme.typography.titleLarge)
        Text(
            "Open StudyDeck on your computer and go to Sync. Enter the address and PIN it shows. " +
                "Both devices must be on the same Wi-Fi.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Desktop address") },
            placeholder = { Text("192.168.1.20") },
            supportingText = { Text("Use the address shown on your computer") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = pin,
            onValueChange = { input -> if (input.length <= 6 && input.all(Char::isDigit)) pin = input },
            label = { Text("PIN") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = ::startSync,
            enabled = !syncing && address.isNotBlank() && pin.length == 6,
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) {
            if (syncing) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Text("Sync now")
            }
        }
        status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}
