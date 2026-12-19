package com.rokartur.rscode.mobile.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rokartur.rscode.mobile.data.ConsoleLine
import com.rokartur.rscode.mobile.data.ConsoleLineKind
import com.rokartur.rscode.mobile.ui.AppViewModel

private val quickConsoleCommands = listOf("ls", "tree", "stats", "help")

@Composable
fun ConsoleContent(
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    onClose: (() -> Unit)? = null
) {
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    fun submit(command: String = input) {
        if (command.isBlank()) return
        vm.runConsoleCommand(command)
        input = ""
    }

    LaunchedEffect(vm.consoleLines.size) {
        if (vm.consoleLines.isNotEmpty()) {
            listState.animateScrollToItem(vm.consoleLines.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (showHeader) 18.dp else 8.dp,
                    top = if (showHeader) 12.dp else 4.dp,
                    end = 4.dp,
                    bottom = 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showHeader) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Console", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Built-in project commands · no shell process",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            IconButton(onClick = { vm.clearConsole() }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Clear console")
            }
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close console")
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(vm.consoleLines, key = { it.id }) { line ->
                    ConsoleLineRow(line)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            quickConsoleCommands.forEach { command ->
                Surface(
                    onClick = { submit(command) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    Text(
                        text = command,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text("Type a command, for example: cat README.md") },
            prefix = { Text("$ ", fontFamily = FontFamily.Monospace) },
            trailingIcon = {
                IconButton(onClick = { submit() }, enabled = input.isNotBlank()) {
                    Icon(Icons.Rounded.Send, contentDescription = "Run command")
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Send
            ),
            keyboardActions = KeyboardActions(onSend = { submit() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
        )
    }
}

@Composable
private fun ConsoleLineRow(line: ConsoleLine) {
    val color = when (line.kind) {
        ConsoleLineKind.INPUT -> MaterialTheme.colorScheme.onSurface
        ConsoleLineKind.OUTPUT -> MaterialTheme.colorScheme.onSurfaceVariant
        ConsoleLineKind.ERROR -> MaterialTheme.colorScheme.error
        ConsoleLineKind.MUTED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
        ConsoleLineKind.SUCCESS -> MaterialTheme.colorScheme.primary
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = line.text,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            fontWeight = if (line.kind == ConsoleLineKind.INPUT) FontWeight.SemiBold else FontWeight.Normal,
            color = color,
            modifier = Modifier.weight(1f)
        )
    }
}
