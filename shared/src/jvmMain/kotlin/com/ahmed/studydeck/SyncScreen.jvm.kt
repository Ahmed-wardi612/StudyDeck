package com.ahmed.studydeck

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Desktop side: hosts the sync while this screen is open and shows the address and PIN. */
@Composable
actual fun SyncScreen(store: DeckStore, onBack: () -> Unit) {
    var lastSync by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val server = remember {
        SyncServer(store) { decks, cards -> lastSync = "Synced with your phone: $decks decks, $cards cards." }
    }
    DisposableEffect(server) {
        try {
            server.start()
        } catch (e: Exception) {
            error = "Couldn't start sync on port $SYNC_PORT. Is another copy of StudyDeck open? (${e.message})"
        }
        onDispose { server.stop() }
    }
    val addresses = remember { localIpAddresses() }

    SyncScaffold(onBack = onBack) {
        Text("Your computer is ready to sync", style = MaterialTheme.typography.titleLarge)
        Text(
            "On your phone, open StudyDeck, tap Sync, and enter:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Address", style = MaterialTheme.typography.labelLarge)
                if (addresses.isEmpty()) {
                    Text("No network found. Connect this computer to Wi-Fi.")
                } else {
                    addresses.forEach { address ->
                        Text(address, style = MaterialTheme.typography.headlineSmall, fontFamily = FontFamily.Monospace)
                    }
                }
                Text("PIN", style = MaterialTheme.typography.labelLarge)
                Text(
                    server.pin,
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 6.sp,
                )
            }
        }

        lastSync?.let {
            Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
        }

        Text(
            "Keep this screen open while syncing. Testing with the Android emulator? Use the address 10.0.2.2. " +
                "If Windows asks about network access, allow it for private networks.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
