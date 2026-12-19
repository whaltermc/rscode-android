package com.rokartur.rscode.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rokartur.rscode.mobile.data.OpenTab
import com.rokartur.rscode.mobile.editor.RustCore
import com.rokartur.rscode.mobile.ui.AppViewModel
import com.rokartur.rscode.mobile.ui.components.BrandMark
import com.rokartur.rscode.mobile.ui.components.CodeEditor
import com.rokartur.rscode.mobile.ui.components.CommandPaletteContent
import com.rokartur.rscode.mobile.ui.components.ConsoleContent
import com.rokartur.rscode.mobile.ui.components.EditorSymbolBar
import com.rokartur.rscode.mobile.ui.components.FileExplorerContent
import com.rokartur.rscode.mobile.ui.components.TextInputDialog
import com.rokartur.rscode.mobile.ui.components.WorkspaceCommand
import com.rokartur.rscode.mobile.ui.components.WorkspaceSearchContent
import com.rokartur.rscode.mobile.ui.components.fileVisual
import com.rokartur.rscode.mobile.ui.sheets.FindReplaceSheet

private const val TOOL_FILES = "files"
private const val TOOL_SEARCH = "search"
private const val TOOL_CONSOLE = "console"
private const val TOOL_COMMANDS = "commands"
private const val TOOL_SETTINGS = "settings"

private fun toolTitle(tool: String): String = when (tool) {
    TOOL_FILES -> "Explorer"
    TOOL_SEARCH -> "Search"
    TOOL_CONSOLE -> "Console"
    TOOL_COMMANDS -> "Commands"
    TOOL_SETTINGS -> "Settings"
    else -> ""
}

@Composable
fun WorkspaceScreen(
    vm: AppViewModel,
    darkTheme: Boolean,
    isWide: Boolean,
    modifier: Modifier = Modifier
) {
    val project = vm.currentProject ?: return
    val activeTab = vm.activeTab
    val dirtyCount = vm.tabs.count { it.isDirty }
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0

    var activeTool by rememberSaveable { mutableStateOf(if (isWide) TOOL_FILES else null) }
    var showFindSheet by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }
    var tabPendingClose by remember { mutableStateOf<String?>(null) }
    var showNewFileDialog by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showProjectInfo by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }

    fun attemptCloseProject() {
        if (vm.anyDirty) showExitDialog = true else vm.closeProject()
    }

    fun requestCloseTab(path: String) {
        val tab = vm.tabs.firstOrNull { it.path == path } ?: return
        if (tab.isDirty) tabPendingClose = path else vm.closeTab(path)
    }

    fun toggleTool(tool: String) {
        activeTool = if (activeTool == tool) null else tool
    }

    fun runCommand(command: WorkspaceCommand) {
        when (command) {
            WorkspaceCommand.SAVE_ALL -> vm.saveAll()
            WorkspaceCommand.FIND_REPLACE -> showFindSheet = true
            WorkspaceCommand.GO_TO_FILE -> activeTool = TOOL_FILES
            WorkspaceCommand.SEARCH_PROJECT -> activeTool = TOOL_SEARCH
            WorkspaceCommand.NEW_FILE -> showNewFileDialog = true
            WorkspaceCommand.NEW_FOLDER -> showNewFolderDialog = true
            WorkspaceCommand.TOGGLE_WORD_WRAP -> vm.toggleWordWrap()
            WorkspaceCommand.INCREASE_FONT -> vm.adjustFontSize(1)
            WorkspaceCommand.DECREASE_FONT -> vm.adjustFontSize(-1)
            WorkspaceCommand.TOGGLE_THEME -> vm.toggleTheme()
            WorkspaceCommand.TOGGLE_LINE_NUMBERS -> vm.toggleLineNumbers()
            WorkspaceCommand.UNDO -> vm.undo()
            WorkspaceCommand.REDO -> vm.redo()
            WorkspaceCommand.DUPLICATE_LINE -> vm.duplicateLine()
            WorkspaceCommand.TOGGLE_COMMENT -> vm.toggleComment()
            WorkspaceCommand.CLOSE_TAB -> vm.activeTabPath?.let { requestCloseTab(it) }
            WorkspaceCommand.CONSOLE -> activeTool = TOOL_CONSOLE
            WorkspaceCommand.REFRESH_FILES -> vm.refreshProject()
            WorkspaceCommand.CLOSE_PROJECT -> attemptCloseProject()
        }
    }

    BackHandler {
        when {
            showFindSheet -> showFindSheet = false
            !isWide && activeTool != null -> activeTool = null
            else -> attemptCloseProject()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        WorkspaceTitleBar(
            vm = vm,
            projectName = project.name,
            activeTab = activeTab,
            dirtyCount = dirtyCount,
            darkTheme = darkTheme,
            isWide = isWide,
            overflowOpen = overflowOpen,
            onOverflowOpenChange = { overflowOpen = it },
            onBack = { attemptCloseProject() },
            onSave = { vm.saveAll() },
            onFind = { showFindSheet = true },
            onOpenFiles = { activeTool = TOOL_FILES },
            onNewFile = { showNewFileDialog = true },
            onNewFolder = { showNewFolderDialog = true },
            onSearchProject = { activeTool = TOOL_SEARCH },
            onConsole = { activeTool = TOOL_CONSOLE },
            onCommands = { activeTool = TOOL_COMMANDS },
            onSettings = { activeTool = TOOL_SETTINGS },
            onRefresh = { vm.refreshProject() },
            onProjectInfo = { showProjectInfo = true },
            onCloseProject = { attemptCloseProject() }
        )

        if (isWide) {
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                ActivityBar(
                    activeTool = activeTool,
                    darkTheme = darkTheme,
                    onToolClick = { toggleTool(it) },
                    onToggleTheme = { vm.toggleTheme() }
                )
                if (activeTool != null) {
                    SidebarPanel(
                        tool = activeTool.orEmpty(),
                        vm = vm,
                        onClose = null,
                        onNewFile = { showNewFileDialog = true },
                        onRunCommand = { runCommand(it) },
                        onOpenResult = { path, line, column -> vm.openFileAt(path, line, column) },
                        modifier = Modifier.width(308.dp).fillMaxHeight()
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                EditorArea(
                    vm = vm,
                    activeTab = activeTab,
                    darkTheme = darkTheme,
                    imeVisible = imeVisible,
                    showOpenFiles = { activeTool = TOOL_FILES },
                    onNewFile = { showNewFileDialog = true },
                    onFind = { showFindSheet = true },
                    onCloseTab = { requestCloseTab(it) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        } else {
            Row(modifier = Modifier.weight(1f).fillMaxWidth().imePadding()) {
                ActivityBar(
                    activeTool = activeTool,
                    darkTheme = darkTheme,
                    onToolClick = { toggleTool(it) },
                    onToggleTheme = { vm.toggleTheme() }
                )
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    EditorArea(
                        vm = vm,
                        activeTab = activeTab,
                        darkTheme = darkTheme,
                        imeVisible = imeVisible,
                        showOpenFiles = { activeTool = TOOL_FILES },
                        onNewFile = { showNewFileDialog = true },
                        onFind = { showFindSheet = true },
                        onCloseTab = { requestCloseTab(it) },
                        modifier = Modifier.fillMaxSize()
                    )
                    if (activeTool != null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.45f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { activeTool = null }
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.88f)
                                .widthIn(max = 348.dp)
                                .align(Alignment.CenterStart)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {}
                        ) {
                            SidebarPanel(
                                tool = activeTool.orEmpty(),
                                vm = vm,
                                onClose = { activeTool = null },
                                onNewFile = { showNewFileDialog = true },
                                onRunCommand = { runCommand(it) },
                                onOpenResult = { path, line, column ->
                                    activeTool = null
                                    vm.openFileAt(path, line, column)
                                },
                                closeOnFileSelected = true,
                                onFileSelected = { activeTool = null },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }

        if (!imeVisible) {
            WorkspaceStatusBar(vm = vm, activeTab = activeTab, onOpenConsole = { activeTool = TOOL_CONSOLE })
        }
    }

    if (showFindSheet) {
        FindReplaceSheet(vm = vm, onDismiss = { showFindSheet = false })
    }

    if (showNewFileDialog) {
        TextInputDialog(
            title = "New file",
            label = "File path",
            initialValue = "",
            confirmLabel = "Create",
            supportingText = "You can include folders, for example src/app.kt",
            onConfirm = { value -> vm.createFile(value) },
            onDismiss = { showNewFileDialog = false }
        )
    }

    if (showNewFolderDialog) {
        TextInputDialog(
            title = "New folder",
            label = "Folder path",
            initialValue = "",
            confirmLabel = "Create",
            supportingText = "You can include parent folders, for example src/utils",
            onConfirm = { value -> vm.createFolder(value) },
            onDismiss = { showNewFolderDialog = false }
        )
    }

    if (showProjectInfo) {
        val fileCount = vm.countTreeFiles(vm.tree)
        AlertDialog(
            onDismissRequest = { showProjectInfo = false },
            title = { Text(project.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (project.isExternal) {
                            "Folder picked on this device. RSCode reads and writes it through Android's Storage Access Framework."
                        } else {
                            "Stored in RSCode's private project folder on this device."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "$fileCount files · ${vm.tabs.size} open tabs · $dirtyCount unsaved",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Editing engine: " + (RustCore.versionName?.let { "Rust core ($it)" } ?: "Kotlin fallback (native library not loaded)"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (project.sample) {
                        Text(
                            text = "This is the built-in Rust sample tour.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProjectInfo = false }) {
                    Text("Close")
                }
            }
        )
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Save changes?") },
            text = {
                Text(
                    "You have unsaved changes in $dirtyCount ${if (dirtyCount == 1) "file" else "files"}. " +
                        "Save them before closing the project?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (vm.saveAll()) {
                        showExitDialog = false
                        vm.closeProject()
                    }
                }) {
                    Text("Save & close")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showExitDialog = false
                        vm.closeProject()
                    }) {
                        Text("Discard")
                    }
                    TextButton(onClick = { showExitDialog = false }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    tabPendingClose?.let { path ->
        val tab = vm.tabs.firstOrNull { it.path == path }
        if (tab != null) {
            AlertDialog(
                onDismissRequest = { tabPendingClose = null },
                title = { Text("Save changes to ${tab.name}?") },
                text = { Text("Your edits will be lost if you close this tab without saving.") },
                confirmButton = {
                    Button(onClick = {
                        if (vm.saveAll()) {
                            vm.closeTab(path)
                            tabPendingClose = null
                        }
                    }) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            vm.closeTab(path)
                            tabPendingClose = null
                        }) {
                            Text("Discard")
                        }
                        TextButton(onClick = { tabPendingClose = null }) {
                            Text("Cancel")
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun WorkspaceTitleBar(
    vm: AppViewModel,
    projectName: String,
    activeTab: OpenTab?,
    dirtyCount: Int,
    darkTheme: Boolean,
    isWide: Boolean,
    overflowOpen: Boolean,
    onOverflowOpenChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onFind: () -> Unit,
    onOpenFiles: () -> Unit,
    onNewFile: () -> Unit,
    onNewFolder: () -> Unit,
    onSearchProject: () -> Unit,
    onConsole: () -> Unit,
    onCommands: () -> Unit,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onProjectInfo: () -> Unit,
    onCloseProject: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(38.dp)
                .padding(start = 2.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to projects",
                    modifier = Modifier.size(18.dp)
                )
            }
            if (isWide) {
                Box(
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        onClick = onCommands,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.extraLarge,
                        modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().height(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$projectName  ·  ${activeTab?.name ?: "No file open"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandMark(size = 16.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = projectName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onSave, modifier = Modifier.size(36.dp)) {
                BadgedBox(
                    badge = {
                        if (dirtyCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Text(dirtyCount.toString())
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = "Save all changes",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Box {
                IconButton(onClick = { onOverflowOpenChange(true) }, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More actions",
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(expanded = overflowOpen, onDismissRequest = { onOverflowOpenChange(false) }) {
                    DropdownMenuItem(
                        text = { Text("Save all") },
                        leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onSave()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Find and replace") },
                        leadingIcon = { Icon(Icons.Rounded.FindInPage, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onFind()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Search in project") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onSearchProject()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("New file") },
                        leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onNewFile()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("New folder") },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onNewFolder()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Explorer") },
                        leadingIcon = { Icon(Icons.Rounded.FolderOpen, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onOpenFiles()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Console") },
                        leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onConsole()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Command palette") },
                        leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onCommands()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onSettings()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Refresh files") },
                        leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onRefresh()
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Project info") },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onProjectInfo()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Close project") },
                        leadingIcon = { Icon(Icons.Rounded.ExitToApp, contentDescription = null) },
                        onClick = {
                            onOverflowOpenChange(false)
                            onCloseProject()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivityBar(
    activeTool: String?,
    darkTheme: Boolean,
    onToolClick: (String) -> Unit,
    onToggleTheme: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxHeight().width(48.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ActivityBarItem(
                icon = Icons.Rounded.FolderOpen,
                label = "Explorer",
                selected = activeTool == TOOL_FILES,
                onClick = { onToolClick(TOOL_FILES) }
            )
            ActivityBarItem(
                icon = Icons.Rounded.Search,
                label = "Search",
                selected = activeTool == TOOL_SEARCH,
                onClick = { onToolClick(TOOL_SEARCH) }
            )
            ActivityBarItem(
                icon = Icons.Rounded.Terminal,
                label = "Console",
                selected = activeTool == TOOL_CONSOLE,
                onClick = { onToolClick(TOOL_CONSOLE) }
            )
            ActivityBarItem(
                icon = Icons.Rounded.Bolt,
                label = "Commands",
                selected = activeTool == TOOL_COMMANDS,
                onClick = { onToolClick(TOOL_COMMANDS) }
            )
            Spacer(Modifier.weight(1f))
            ActivityBarItem(
                icon = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                label = "Switch theme",
                selected = false,
                onClick = onToggleTheme
            )
            ActivityBarItem(
                icon = Icons.Rounded.Settings,
                label = "Settings",
                selected = activeTool == TOOL_SETTINGS,
                onClick = { onToolClick(TOOL_SETTINGS) }
            )
        }
    }
}

@Composable
private fun ActivityBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(2.dp)
                    .height(30.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.65f)
            },
            modifier = Modifier.size(23.dp)
        )
    }
}

@Composable
private fun SidebarPanel(
    tool: String,
    vm: AppViewModel,
    onClose: (() -> Unit)?,
    onNewFile: () -> Unit,
    onRunCommand: (WorkspaceCommand) -> Unit,
    onOpenResult: (String, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    closeOnFileSelected: Boolean = false,
    onFileSelected: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(start = 14.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = toolTitle(tool).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (onClose != null) {
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close panel",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (tool) {
                TOOL_FILES -> FileExplorerContent(
                    vm = vm,
                    modifier = Modifier.fillMaxSize(),
                    showHeader = false,
                    onFileSelected = if (closeOnFileSelected) onFileSelected else null
                )

                TOOL_SEARCH -> WorkspaceSearchContent(
                    vm = vm,
                    onOpenResult = onOpenResult,
                    modifier = Modifier.fillMaxSize(),
                    showHeader = false
                )

                TOOL_CONSOLE -> ConsoleContent(
                    vm = vm,
                    modifier = Modifier.fillMaxSize(),
                    showHeader = false
                )

                TOOL_COMMANDS -> CommandPaletteContent(
                    vm = vm,
                    onRun = onRunCommand,
                    modifier = Modifier.fillMaxSize(),
                    showHeader = false
                )

                TOOL_SETTINGS -> SettingsScreen(vm = vm, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun EditorArea(
    vm: AppViewModel,
    activeTab: OpenTab?,
    darkTheme: Boolean,
    imeVisible: Boolean,
    showOpenFiles: () -> Unit,
    onNewFile: () -> Unit,
    onFind: () -> Unit,
    onCloseTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        if (vm.tabs.isNotEmpty()) {
            EditorTabStrip(
                tabs = vm.tabs,
                activePath = vm.activeTabPath,
                onSelect = { vm.selectTab(it) },
                onClose = onCloseTab,
                onAdd = showOpenFiles
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                vm.loadingProject -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Opening project…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                activeTab == null -> {
                    EmptyEditorState(
                        onOpenFiles = showOpenFiles,
                        onNewFile = onNewFile,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    CodeEditor(
                        tab = activeTab,
                        settings = vm.settings,
                        darkTheme = darkTheme,
                        onValueChange = { text, start, end ->
                            vm.onEditorValueChange(activeTab.path, text, start, end)
                        },
                        onSaveShortcut = { vm.saveAll() },
                        onFindShortcut = onFind,
                        onTabShortcut = { vm.insertTab() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        if (imeVisible && vm.settings.symbolBar && activeTab != null) {
            EditorSymbolBar(
                onInsert = { vm.insertSnippet(it) },
                onTab = { vm.insertTab() },
                onUndo = { vm.undo() },
                onRedo = { vm.redo() },
                canUndo = vm.canUndo(),
                canRedo = vm.canRedo()
            )
        }
    }
}

@Composable
private fun EditorTabStrip(
    tabs: List<OpenTab>,
    activePath: String?,
    onSelect: (String) -> Unit,
    onClose: (String) -> Unit,
    onAdd: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = tab.path == activePath
                val visual = fileVisual(tab.name)
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(
                            if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent
                        )
                        .clickable { onSelect(tab.path) }
                ) {
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = null,
                            tint = visual.tint,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tab.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 140.dp)
                        )
                        if (tab.isDirty) {
                            Spacer(Modifier.width(5.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(MaterialTheme.colorScheme.onSurface, CircleShape)
                            )
                        }
                        IconButton(
                            onClick = { onClose(tab.path) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close ${tab.name}",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onAdd, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Open file",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyEditorState(
    onOpenFiles: () -> Unit,
    onNewFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark(size = 56.dp, modifier = Modifier.alpha(0.9f))
        Spacer(Modifier.height(16.dp))
        Text(
            text = "RSCode",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "No file open",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Pick a file in Explorer or create a new one. Tabs come back when you reopen this project.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onOpenFiles, modifier = Modifier.height(40.dp)) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open file")
            }
            TextButton(onClick = onNewFile, modifier = Modifier.height(40.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New file")
            }
        }
    }
}

@Composable
private fun WorkspaceStatusBar(
    vm: AppViewModel,
    activeTab: OpenTab?,
    onOpenConsole: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(24.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onOpenConsole),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (RustCore.available) "Rust core" else "Kotlin fallback",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (activeTab != null) {
                val (line, column) = activeTab.lineAndColumn()
                Text(
                    text = "Ln $line, Col $column",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Spaces: ${vm.settings.tabSize}",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "UTF-8",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = activeTab.language.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            } else {
                Text(
                    text = "Ready",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }
    }
}
