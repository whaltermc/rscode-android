package com.rokartur.rscode.mobile.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.data.OpenTab
import com.rokartur.rscode.mobile.ui.AppViewModel
import com.rokartur.rscode.mobile.ui.components.BrandMark
import com.rokartur.rscode.mobile.ui.components.CodeEditor
import com.rokartur.rscode.mobile.ui.components.CommandPaletteContent
import com.rokartur.rscode.mobile.ui.components.ConfirmDialog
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

@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun attemptCloseProject() {
        if (vm.anyDirty) showExitDialog = true else vm.closeProject()
    }

    fun requestCloseTab(path: String) {
        val tab = vm.tabs.firstOrNull { it.path == path } ?: return
        if (tab.isDirty) tabPendingClose = path else vm.closeTab(path)
    }

    fun runCommand(command: WorkspaceCommand) {
        when (command) {
            WorkspaceCommand.SAVE_ALL -> {
                vm.saveAll()
                activeTool = null
            }

            WorkspaceCommand.FIND_REPLACE -> {
                activeTool = null
                showFindSheet = true
            }

            WorkspaceCommand.GO_TO_FILE -> activeTool = TOOL_FILES
            WorkspaceCommand.SEARCH_PROJECT -> activeTool = TOOL_SEARCH
            WorkspaceCommand.NEW_FILE -> {
                activeTool = null
                showNewFileDialog = true
            }

            WorkspaceCommand.NEW_FOLDER -> {
                activeTool = null
                showNewFolderDialog = true
            }

            WorkspaceCommand.TOGGLE_WORD_WRAP -> {
                vm.toggleWordWrap()
                activeTool = null
            }

            WorkspaceCommand.INCREASE_FONT -> {
                vm.adjustFontSize(1)
                activeTool = null
            }

            WorkspaceCommand.DECREASE_FONT -> {
                vm.adjustFontSize(-1)
                activeTool = null
            }

            WorkspaceCommand.TOGGLE_THEME -> {
                vm.toggleTheme()
                activeTool = null
            }

            WorkspaceCommand.TOGGLE_LINE_NUMBERS -> {
                vm.toggleLineNumbers()
                activeTool = null
            }

            WorkspaceCommand.UNDO -> {
                vm.undo()
                activeTool = null
            }

            WorkspaceCommand.REDO -> {
                vm.redo()
                activeTool = null
            }

            WorkspaceCommand.DUPLICATE_LINE -> {
                vm.duplicateLine()
                activeTool = null
            }

            WorkspaceCommand.TOGGLE_COMMENT -> {
                vm.toggleComment()
                activeTool = null
            }

            WorkspaceCommand.CLOSE_TAB -> {
                activeTool = null
                vm.activeTabPath?.let { requestCloseTab(it) }
            }

            WorkspaceCommand.CONSOLE -> activeTool = TOOL_CONSOLE
            WorkspaceCommand.REFRESH_FILES -> {
                vm.refreshProject()
                activeTool = null
            }

            WorkspaceCommand.CLOSE_PROJECT -> {
                activeTool = null
                attemptCloseProject()
            }
        }
    }

    BackHandler {
        attemptCloseProject()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { attemptCloseProject() }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back to projects")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                activeTab == null -> "No file open"
                                activeTab.isDirty -> "${activeTab.name} · Edited"
                                else -> activeTab.name
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        activeTool = if (isWide && activeTool == TOOL_FILES) null else TOOL_FILES
                    }) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = "Files")
                    }
                    IconButton(onClick = { vm.saveAll() }) {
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
                            Icon(Icons.Rounded.Save, contentDescription = "Save all changes")
                        }
                    }
                    Box {
                        IconButton(onClick = { overflowOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                        }
                        DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Save all") },
                                leadingIcon = { Icon(Icons.Rounded.Save, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    vm.saveAll()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Find and replace") },
                                leadingIcon = { Icon(Icons.Rounded.FindInPage, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    showFindSheet = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Search in project") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    activeTool = TOOL_SEARCH
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("New file") },
                                leadingIcon = { Icon(Icons.Rounded.NoteAdd, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    showNewFileDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("New folder") },
                                leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    showNewFolderDialog = true
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Console") },
                                leadingIcon = { Icon(Icons.Rounded.Terminal, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    activeTool = TOOL_CONSOLE
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Commands") },
                                leadingIcon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    activeTool = TOOL_COMMANDS
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Refresh files") },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    vm.refreshProject()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Project info") },
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    showProjectInfo = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Close project") },
                                leadingIcon = { Icon(Icons.Rounded.ExitToApp, contentDescription = null) },
                                onClick = {
                                    overflowOpen = false
                                    attemptCloseProject()
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            if (!imeVisible) {
                WorkspaceStatusBar(vm = vm, activeTab = activeTab)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding(), bottom = innerPadding.calculateBottomPadding())
                .imePadding()
        ) {
            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (activeTool != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .width(344.dp)
                                .fillMaxHeight()
                        ) {
                            WideToolPanel(
                                tool = activeTool.orEmpty(),
                                vm = vm,
                                onClose = { activeTool = null },
                                onRunCommand = { runCommand(it) },
                                onOpenResult = { path, line, column -> vm.openFileAt(path, line, column) }
                            )
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }
                    EditorArea(
                        vm = vm,
                        activeTab = activeTab,
                        darkTheme = darkTheme,
                        imeVisible = imeVisible,
                        onOpenFiles = { activeTool = TOOL_FILES },
                        onNewFile = { showNewFileDialog = true },
                        onFind = { showFindSheet = true },
                        onCloseTab = { requestCloseTab(it) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                EditorArea(
                    vm = vm,
                    activeTab = activeTab,
                    darkTheme = darkTheme,
                    imeVisible = imeVisible,
                    onOpenFiles = { activeTool = TOOL_FILES },
                    onNewFile = { showNewFileDialog = true },
                    onFind = { showFindSheet = true },
                    onCloseTab = { requestCloseTab(it) },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (!isWide && activeTool != null) {
        ModalBottomSheet(
            onDismissRequest = { activeTool = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ) {
            when (activeTool) {
                TOOL_FILES -> FileExplorerContent(
                    vm = vm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.82f)
                        .navigationBarsPadding()
                        .imePadding(),
                    onFileSelected = { activeTool = null },
                    onClose = { activeTool = null }
                )

                TOOL_SEARCH -> WorkspaceSearchContent(
                    vm = vm,
                    onOpenResult = { path, line, column ->
                        activeTool = null
                        vm.openFileAt(path, line, column)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.86f)
                        .navigationBarsPadding()
                        .imePadding(),
                    onClose = { activeTool = null }
                )

                TOOL_CONSOLE -> ConsoleContent(
                    vm = vm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.72f)
                        .navigationBarsPadding(),
                    onClose = { activeTool = null }
                )

                TOOL_COMMANDS -> CommandPaletteContent(
                    vm = vm,
                    onRun = { runCommand(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.82f)
                        .navigationBarsPadding()
                        .imePadding(),
                    onClose = { activeTool = null }
                )
            }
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
                    if (project.sample) {
                        Text(
                            text = "This is the built-in sample tour.",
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
private fun WideToolPanel(
    tool: String,
    vm: AppViewModel,
    onClose: () -> Unit,
    onRunCommand: (WorkspaceCommand) -> Unit,
    onOpenResult: (String, Int, Int) -> Unit
) {
    when (tool) {
        TOOL_FILES -> FileExplorerContent(
            vm = vm,
            modifier = Modifier.fillMaxSize(),
            onClose = onClose
        )

        TOOL_SEARCH -> WorkspaceSearchContent(
            vm = vm,
            onOpenResult = onOpenResult,
            modifier = Modifier.fillMaxSize(),
            onClose = onClose
        )

        TOOL_CONSOLE -> ConsoleContent(
            vm = vm,
            modifier = Modifier.fillMaxSize(),
            onClose = onClose
        )

        TOOL_COMMANDS -> CommandPaletteContent(
            vm = vm,
            onRun = onRunCommand,
            modifier = Modifier.fillMaxSize(),
            onClose = onClose
        )
    }
}

@Composable
private fun EditorArea(
    vm: AppViewModel,
    activeTab: OpenTab?,
    darkTheme: Boolean,
    imeVisible: Boolean,
    onOpenFiles: () -> Unit,
    onNewFile: () -> Unit,
    onFind: () -> Unit,
    onCloseTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        if (vm.tabs.isNotEmpty()) {
            EditorTabStrip(
                tabs = vm.tabs,
                activePath = vm.activeTabPath,
                onSelect = { vm.selectTab(it) },
                onClose = onCloseTab,
                onAdd = onOpenFiles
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
                        CircularProgressIndicator()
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
                        onOpenFiles = onOpenFiles,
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
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEach { tab ->
                val selected = tab.path == activePath
                val visual = fileVisual(tab.name)
                Surface(
                    onClick = { onSelect(tab.path) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    tonalElevation = if (selected) 1.dp else 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .height(38.dp)
                            .padding(start = 10.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = null,
                            tint = visual.tint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tab.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 132.dp)
                        )
                        if (tab.isDirty) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Spacer(Modifier.width(2.dp))
                        } else {
                            Spacer(Modifier.width(2.dp))
                        }
                        IconButton(
                            onClick = { onClose(tab.path) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close ${tab.name}",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            Surface(
                onClick = onAdd,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Open file",
                        modifier = Modifier.size(18.dp)
                    )
                }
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
        BrandMark(size = 64.dp)
        Spacer(Modifier.height(18.dp))
        Text(text = "No file open", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pick a file from the explorer or create a new one. Your tabs come back when you reopen this project.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onOpenFiles) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open file")
            }
            OutlinedButton(onClick = onNewFile) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("New file")
            }
        }
    }
}

@Composable
private fun WorkspaceStatusBar(
    vm: AppViewModel,
    activeTab: OpenTab?
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (activeTab != null) {
                val visual = fileVisual(activeTab.name)
                Icon(
                    imageVector = visual.icon,
                    contentDescription = null,
                    tint = visual.tint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = activeTab.language.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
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
            } else {
                Text(
                    text = "Ready",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "RSCode for Android",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}
