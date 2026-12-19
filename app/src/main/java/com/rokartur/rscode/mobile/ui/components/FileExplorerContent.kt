package com.rokartur.rscode.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.data.FileNode
import com.rokartur.rscode.mobile.ui.AppViewModel

private sealed interface ExplorerDialog {
    data class NewFile(val prefix: String) : ExplorerDialog
    data class NewFolder(val prefix: String) : ExplorerDialog
    data class Rename(val path: String, val currentName: String) : ExplorerDialog
    data class Delete(val path: String, val name: String, val isDirectory: Boolean) : ExplorerDialog
}

private data class ExplorerRow(
    val node: FileNode,
    val depth: Int,
    val subtitle: String? = null
)

@Composable
fun FileExplorerContent(
    vm: AppViewModel,
    modifier: Modifier = Modifier,
    onFileSelected: (() -> Unit)? = null,
    showHeader: Boolean = true,
    onClose: (() -> Unit)? = null
) {
    val project = vm.currentProject ?: return
    var filter by rememberSaveable(project.id) { mutableStateOf("") }
    val expanded = remember(project.id) { mutableStateMapOf<String, Boolean>() }
    var initialized by remember(project.id) { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<ExplorerDialog?>(null) }
    var headerMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(vm.tree, project.id) {
        if (!initialized && vm.tree.isNotEmpty()) {
            vm.tree.filter { it.isDirectory }.forEach { expanded[it.path] = true }
            initialized = true
        }
    }

    val rows = remember(vm.tree, expanded.toMap(), filter) {
        val trimmed = filter.trim()
        if (trimmed.isEmpty()) {
            buildExplorerRows(vm.tree, expanded, 0)
        } else {
            flattenFiles(vm.tree)
                .filter { it.name.contains(trimmed, ignoreCase = true) || it.path.contains(trimmed, ignoreCase = true) }
                .map { file ->
                    ExplorerRow(
                        node = file,
                        depth = 0,
                        subtitle = file.path.substringBeforeLast('/', "").takeIf { it.isNotBlank() }
                    )
                }
        }
    }
    val dirtyPaths = remember(vm.tabs) { vm.tabs.filter { it.isDirty }.map { it.path }.toSet() }
    val fileCount = remember(vm.tree) { vm.currentProject?.let { vm.countTreeFiles(vm.tree) } ?: 0 }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (showHeader) 18.dp else 8.dp,
                    top = if (showHeader) 12.dp else 2.dp,
                    end = 4.dp,
                    bottom = 2.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showHeader) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Explorer", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${project.name} · $fileCount files",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            IconButton(onClick = { dialog = ExplorerDialog.NewFile("") }) {
                Icon(Icons.Rounded.NoteAdd, contentDescription = "New file")
            }
            IconButton(onClick = { dialog = ExplorerDialog.NewFolder("") }) {
                Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder")
            }
            Box {
                IconButton(onClick = { headerMenuOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "Explorer options")
                }
                DropdownMenu(expanded = headerMenuOpen, onDismissRequest = { headerMenuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Collapse all folders") },
                        onClick = {
                            headerMenuOpen = false
                            expanded.clear()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Refresh files") },
                        onClick = {
                            headerMenuOpen = false
                            vm.refreshProject()
                        }
                    )
                }
            }
            if (onClose != null) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close explorer")
                }
            }
        }

        OutlinedTextField(
            value = filter,
            onValueChange = { filter = it },
            placeholder = { Text("Filter files") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (filter.isNotEmpty()) {
                    IconButton(onClick = { filter = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear filter")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            modifier = Modifier.padding(top = 4.dp)
        )

        if (rows.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (filter.isNotBlank()) "No files match \"${filter.trim()}\"" else "This project has no files yet",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (filter.isNotBlank()) "Try a different name." else "Create a file or a folder to start.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    if (filter.isBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { dialog = ExplorerDialog.NewFile("") }) {
                                Text("New file")
                            }
                            TextButton(onClick = { dialog = ExplorerDialog.NewFolder("") }) {
                                Text("New folder")
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp)
            ) {
                items(rows, key = { it.node.path }) { row ->
                    ExplorerRowItem(
                        row = row,
                        expanded = expanded[row.node.path] == true,
                        dirty = row.node.path in dirtyPaths,
                        onToggleFolder = { expanded[row.node.path] = !(expanded[row.node.path] == true) },
                        onOpenFile = {
                            vm.openFileAt(row.node.path, null, 0)
                            onFileSelected?.invoke()
                        },
                        onNewFile = { dialog = ExplorerDialog.NewFile(row.node.path + "/") },
                        onNewFolder = { dialog = ExplorerDialog.NewFolder(row.node.path + "/") },
                        onRename = { dialog = ExplorerDialog.Rename(row.node.path, row.node.name) },
                        onDelete = {
                            dialog = ExplorerDialog.Delete(row.node.path, row.node.name, row.node.isDirectory)
                        }
                    )
                }
            }
        }
    }

    when (val activeDialog = dialog) {
        is ExplorerDialog.NewFile -> TextInputDialog(
            title = "New file",
            label = "File path",
            initialValue = activeDialog.prefix,
            confirmLabel = "Create",
            supportingText = "You can include folders, for example src/app.kt",
            onConfirm = { value ->
                val created = vm.createFile(value)
                if (created) onFileSelected?.invoke()
                created
            },
            onDismiss = { dialog = null }
        )

        is ExplorerDialog.NewFolder -> TextInputDialog(
            title = "New folder",
            label = "Folder path",
            initialValue = activeDialog.prefix,
            confirmLabel = "Create",
            supportingText = "You can include parent folders, for example src/utils",
            onConfirm = { value ->
                vm.createFolder(value)
            },
            onDismiss = { dialog = null }
        )

        is ExplorerDialog.Rename -> TextInputDialog(
            title = "Rename",
            label = "New name",
            initialValue = activeDialog.currentName,
            confirmLabel = "Rename",
            supportingText = "Use a single name, without slashes.",
            onConfirm = { value ->
                vm.renameEntry(activeDialog.path, value) != null
            },
            onDismiss = { dialog = null }
        )

        is ExplorerDialog.Delete -> ConfirmDialog(
            title = "Delete \"${activeDialog.name}\"?",
            text = if (activeDialog.isDirectory) {
                "This folder and everything inside it will be deleted from the project. Open tabs inside it will close."
            } else {
                "This file will be deleted from the project. An open tab for it will close."
            },
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = { vm.deleteEntry(activeDialog.path) },
            onDismiss = { dialog = null }
        )

        null -> Unit
    }
}

@Composable
private fun ExplorerRowItem(
    row: ExplorerRow,
    expanded: Boolean,
    dirty: Boolean,
    onToggleFolder: () -> Unit,
    onOpenFile: () -> Unit,
    onNewFile: () -> Unit,
    onNewFolder: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val node = row.node
    var menuOpen by remember { mutableStateOf(false) }
    val startPadding = 10.dp + (row.depth * 16).dp + if (node.isDirectory) 0.dp else 24.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (row.subtitle != null) 58.dp else 46.dp)
            .clickable(onClick = if (node.isDirectory) onToggleFolder else onOpenFile)
            .padding(start = startPadding, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (node.isDirectory) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowRight,
                contentDescription = if (expanded) "Collapse ${node.name}" else "Expand ${node.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(if (expanded) 90f else 0f)
            )
            Spacer(Modifier.width(4.dp))
        }
        val visual = fileVisual(node.name, node.isDirectory)
        Icon(
            imageVector = visual.icon,
            contentDescription = null,
            tint = visual.tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = node.name,
                    style = if (node.isDirectory) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                    fontWeight = if (node.isDirectory) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (dirty) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
            if (row.subtitle != null) {
                Text(
                    text = row.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options for ${node.name}",
                    modifier = Modifier.size(20.dp)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (!node.isDirectory) {
                    DropdownMenuItem(
                        text = { Text("Open") },
                        onClick = {
                            menuOpen = false
                            onOpenFile()
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("New file here") },
                        onClick = {
                            menuOpen = false
                            onNewFile()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("New folder here") },
                        onClick = {
                            menuOpen = false
                            onNewFolder()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Rename") },
                    onClick = {
                        menuOpen = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}

private fun buildExplorerRows(
    nodes: List<FileNode>,
    expanded: Map<String, Boolean>,
    depth: Int
): List<ExplorerRow> = buildList {
    nodes.forEach { node ->
        add(ExplorerRow(node, depth))
        if (node.isDirectory && expanded[node.path] == true) {
            addAll(buildExplorerRows(node.children, expanded, depth + 1))
        }
    }
}

private fun flattenFiles(nodes: List<FileNode>): List<FileNode> = buildList {
    nodes.forEach { node ->
        if (node.isDirectory) addAll(flattenFiles(node.children)) else add(node)
    }
}
