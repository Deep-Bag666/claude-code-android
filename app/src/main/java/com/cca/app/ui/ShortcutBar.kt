package com.cca.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Collapsible mobile shortcut bar above the soft keyboard providing
 * one-tap modifiers and navigation keys for desktop apps.
 */
@Composable
fun ShortcutBar(
    ctrlActive: Boolean,
    altActive: Boolean,
    onToggleCtrl: () -> Unit,
    onToggleAlt: () -> Unit,
    onSendKey: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xEE1E1E1E))
            .horizontalScroll(scrollState)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilterChip(
            selected = ctrlActive,
            onClick = onToggleCtrl,
            label = { Text("Ctrl", fontSize = 12.sp) }
        )
        FilterChip(
            selected = altActive,
            onClick = onToggleAlt,
            label = { Text("Alt", fontSize = 12.sp) }
        )
        listOf("Esc", "Tab", "↑", "↓", "←", "→", "Ctrl+C", "Ctrl+V").forEach { key ->
            FilterChip(
                selected = false,
                onClick = { onSendKey(key) },
                label = { Text(key, fontSize = 12.sp) }
            )
        }
    }
}
