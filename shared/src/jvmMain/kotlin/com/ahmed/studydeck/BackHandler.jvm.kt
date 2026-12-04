package com.ahmed.studydeck

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Desktop has no system Back action; screens use their own ← button.
}
