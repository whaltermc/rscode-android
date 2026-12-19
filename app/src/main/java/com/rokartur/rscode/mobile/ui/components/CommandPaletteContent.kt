package com.rokartur.rscode.mobile.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.ui.AppViewModel

enum class WorkspaceCommand(
    val title: String,
    val category: String,
    val keywords: String
) {
    SAVE_ALL("Save all", "File", "save write tabs"),
    FIND_REPLACE("Find and replace", "Editor", "search replace in file"),
    GO_TO_FILE("Go to file", "File", "open explorer browse files"),
    SEARCH_PROJECT("Search in project", "Search", "find text across files"),
    NEW_FILE("New file", "File", "create add"),
    NEW_FOLDER("New folder", "File", "create directory"),
    TOGGLE_WORD_WRAP("Toggle word wrap", "View", "wrap lines"),
    INCREASE_FONT("Increase font size", "View", "zoom bigger text"),
    DECREASE_FONT("Decrease font size", "View", "zoom smaller text"),
    TOGGLE_THEME("Switch theme", "View", "dark light system appearance"),
    TOGGLE_LINE_NUMBERS("Toggle line numbers", "View", "gutter"),
    UNDO("Undo", "Editor", "revert"),
    REDO("Redo", "Editor", "repeat"),
    DUPLICATE_LINE("Duplicate line", "Editor", "copy line"),
    TOGGLE_COMMENT("Toggle line comment", "Editor", "comment uncomment"),
    CLOSE_TAB("Close current file", "File", "tab"),
    CONSOLE("Open console", "Tools", "terminal commands"),
    REFRESH_FILES("Refresh files", "File", "reload tree"),
    CLOSE_PROJECT("Close project", "Project", "back home")
}

@Composable
fun CommandPaletteContent(
    vm: AppViewModel,
    onRun: (WorkspaceCommand) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    onClose: (() -> Unit)? = null
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val trimmed = query.trim()
    val commands = remember(trimmed, vm.canUndo(), vm.canRedo(), vm.activeTabPath) {
        WorkspaceCommand.entries.filter { command ->
            trimmed.isEmpty() || "${command.title} ${command.category} ${command.keywords}".contains(trimmed, ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (showHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, top = 12.dp, end = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Commands", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Run an action without leaving the keyboard",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onClose != null) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close commands")
                    }
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Type a command") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear command search")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Search
            ),
            keyboardActions = KeyboardActions(onSearch = {
                val first = commands.firstOrNull { isCommandEnabled(it, vm) }
                if (first != null) {
                    focusManager.clearFocus()
                    onRun(first)
                }
            }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        if (commands.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No commands match \"$trimmed\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(commands, key = { it.name }) { command ->
                    val enabled = isCommandEnabled(command, vm)
                    CommandRow(
                        command = command,
                        enabled = enabled,
                        onClick = {
                            focusManager.clearFocus()
                            onRun(command)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandRow(
    command: WorkspaceCommand,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClick = onClick)
            .alpha(if (enabled) 1f else 0.38f)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = commandIcon(command),
                contentDescription = null,
                modifier = Modifier.padding(9.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = command.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = command.category,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline
        )
    }
}

private fun isCommandEnabled(command: WorkspaceCommand, vm: AppViewModel): Boolean = when (command) {
    WorkspaceCommand.UNDO -> vm.canUndo()
    WorkspaceCommand.REDO -> vm.canRedo()
    WorkspaceCommand.FIND_REPLACE, WorkspaceCommand.CLOSE_TAB, WorkspaceCommand.TOGGLE_COMMENT,
    WorkspaceCommand.DUPLICATE_LINE -> vm.activeTab != null
    else -> true
}

private fun commandIcon(command: WorkspaceCommand): ImageVector = when (command) {
    WorkspaceCommand.SAVE_ALL -> Icons.Rounded.Save
    WorkspaceCommand.FIND_REPLACE -> Icons.Rounded.FindInPage
    WorkspaceCommand.GO_TO_FILE -> Icons.Rounded.FolderOpen
    WorkspaceCommand.SEARCH_PROJECT -> Icons.Rounded.Search
    WorkspaceCommand.NEW_FILE -> Icons.Rounded.NoteAdd
    WorkspaceCommand.NEW_FOLDER -> Icons.Rounded.CreateNewFolder
    WorkspaceCommand.TOGGLE_WORD_WRAP -> Icons.Rounded.WrapText
    WorkspaceCommand.INCREASE_FONT -> Icons.Rounded.TextIncrease
    WorkspaceCommand.DECREASE_FONT -> Icons.Rounded.TextDecrease
    WorkspaceCommand.TOGGLE_THEME -> Icons.Rounded.DarkMode
    WorkspaceCommand.TOGGLE_LINE_NUMBERS -> Icons.Rounded.FormatListNumbered
    WorkspaceCommand.UNDO -> Icons.Rounded.Undo
    WorkspaceCommand.REDO -> Icons.Rounded.Redo
    WorkspaceCommand.DUPLICATE_LINE -> Icons.Rounded.ContentCopy
    WorkspaceCommand.TOGGLE_COMMENT -> Icons.Rounded.Code
    WorkspaceCommand.CLOSE_TAB -> Icons.Rounded.Close
    WorkspaceCommand.CONSOLE -> Icons.Rounded.Terminal
    WorkspaceCommand.REFRESH_FILES -> Icons.Rounded.Refresh
    WorkspaceCommand.CLOSE_PROJECT -> Icons.Rounded.ExitToApp
}
