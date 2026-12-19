package com.rokartur.rscode.mobile.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val symbolKeys = listOf(
    "{", "}", "(", ")", "[", "]", "<", ">", "\"", "'", "=", ";", ":", "_", "/", "*", "#", "-", "->", "=>", "&", "|", "!", "?"
)

@Composable
fun EditorSymbolBar(
    onInsert: (String) -> Unit,
    onTab: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SymbolKey(label = "Tab", onClick = onTab, minWidth = 52.dp)
            symbolKeys.forEach { key ->
                SymbolKey(label = key, onClick = { onInsert(key) })
            }
            SymbolAction(icon = Icons.Rounded.Undo, description = "Undo", enabled = canUndo, onClick = onUndo)
            SymbolAction(icon = Icons.Rounded.Redo, description = "Redo", enabled = canRedo, onClick = onRedo)
        }
    }
}

@Composable
private fun SymbolKey(label: String, onClick: () -> Unit, minWidth: androidx.compose.ui.unit.Dp = 38.dp) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier
                .height(40.dp)
                .defaultMinSize(minWidth = minWidth)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun SymbolAction(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp)) {
        Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(21.dp))
    }
}
