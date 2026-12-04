package com.ahmed.studydeck

import androidx.compose.runtime.Composable

/**
 * Handles the system Back action. On Android this is the back gesture/button;
 * on Desktop there is no system Back, so it does nothing.
 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
