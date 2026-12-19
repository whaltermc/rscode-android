package com.rokartur.rscode.mobile.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rokartur.rscode.mobile.data.AppSettings
import com.rokartur.rscode.mobile.data.ConsoleLine
import com.rokartur.rscode.mobile.data.ConsoleLineKind
import com.rokartur.rscode.mobile.data.FileNode
import com.rokartur.rscode.mobile.data.OpenTab
import com.rokartur.rscode.mobile.data.ProjectSession
import com.rokartur.rscode.mobile.data.ProjectSource
import com.rokartur.rscode.mobile.data.ProjectStore
import com.rokartur.rscode.mobile.data.ProjectSummary
import com.rokartur.rscode.mobile.data.ProjectTemplate
import com.rokartur.rscode.mobile.data.ProjectTemplates
import com.rokartur.rscode.mobile.data.SearchFileResult
import com.rokartur.rscode.mobile.data.SearchMatch
import com.rokartur.rscode.mobile.data.SettingsStore
import com.rokartur.rscode.mobile.data.ThemeMode
import com.rokartur.rscode.mobile.data.WorkspaceRepository
import com.rokartur.rscode.mobile.editor.EditResult
import com.rokartur.rscode.mobile.editor.EditorEngine
import com.rokartur.rscode.mobile.editor.LanguageId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

data class SearchOutcome(
    val results: List<SearchFileResult> = emptyList(),
    val totalMatches: Int = 0,
    val truncated: Boolean = false,
    val error: String? = null
)

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WorkspaceRepository(application)
    private val projectStore = ProjectStore(application)
    private val settingsStore = SettingsStore(application)

    var settings by mutableStateOf(settingsStore.load())
        private set
    var projects by mutableStateOf(emptyList<ProjectSummary>())
        private set
    var currentProject by mutableStateOf<ProjectSummary?>(null)
        private set
    var tree by mutableStateOf(emptyList<FileNode>())
        private set
    var tabs by mutableStateOf(emptyList<OpenTab>())
        private set
    var activeTabPath by mutableStateOf<String?>(null)
        private set
    var loadingProject by mutableStateOf(false)
        private set
    var snackbarMessage by mutableStateOf<String?>(null)
        private set
    var consoleLines by mutableStateOf(emptyList<ConsoleLine>())
        private set

    private val undoStacks = mutableMapOf<String, ArrayDeque<String>>()
    private val redoStacks = mutableMapOf<String, ArrayDeque<String>>()
    private val lastEditAt = mutableMapOf<String, Long>()
    private var loadToken = 0
    private var nextConsoleId = 0L

    val activeTab: OpenTab?
        get() = tabs.firstOrNull { it.path == activeTabPath }

    val anyDirty: Boolean
        get() = tabs.any { it.isDirty }

    val activeDirty: Boolean
        get() = activeTab?.isDirty == true

    fun countTreeFiles(nodes: List<FileNode>): Int = repository.countFiles(nodes)

    fun canUndo(): Boolean = undoStacks[activeTabPath]?.isNotEmpty() == true

    fun canRedo(): Boolean = redoStacks[activeTabPath]?.isNotEmpty() == true

    init {
        val stored = projectStore.loadProjects().sortedByDescending { it.lastOpened }
        projects = stored
        if (stored.isEmpty() && !projectStore.wasSeeded()) {
            projectStore.markSeeded()
            seedSampleProject()
        }
    }

    // ---------------------------------------------------------------------
    // Projects
    // ---------------------------------------------------------------------

    private fun seedSampleProject() {
        val id = SAMPLE_PROJECT_ID
        if (!repository.createInternalProject(id, ProjectTemplates.sampleTour())) return
        val project = ProjectSummary(
            id = id,
            name = "RSCode Tour",
            location = id,
            source = ProjectSource.INTERNAL,
            sample = true,
            lastOpened = System.currentTimeMillis()
        )
        updateProjects(projects + project)
    }

    fun addSampleProject(openAfter: Boolean = true): Boolean {
        if (projects.any { it.sample }) {
            snackbarMessage = "The sample project is already in your list"
            return false
        }
        seedSampleProject()
        val sample = projects.firstOrNull { it.sample } ?: return false
        if (openAfter) openProject(sample)
        return true
    }

    fun createProject(name: String, template: ProjectTemplate): Boolean {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            snackbarMessage = "Enter a project name first"
            return false
        }
        val id = "${ProjectTemplates.slug(cleanName).take(24)}-${System.currentTimeMillis().toString(36)}"
        val files = ProjectTemplates.filesFor(template, cleanName)
        if (!repository.createInternalProject(id, files)) {
            snackbarMessage = "Could not create the project folder"
            return false
        }
        val project = ProjectSummary(
            id = id,
            name = cleanName,
            location = id,
            source = ProjectSource.INTERNAL,
            lastOpened = System.currentTimeMillis()
        )
        updateProjects(projects + project)
        openProject(project)
        return true
    }

    fun openExternalProject(uri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        try {
            resolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            try {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Some providers do not support persistable permissions. The folder stays usable this session.
            }
        }

        val name = runCatching { DocumentFile.fromTreeUri(getApplication(), uri)?.name }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: "Opened folder"
        val id = "ext-${Integer.toHexString(uri.toString().hashCode())}"
        val existing = projects.firstOrNull { it.id == id }
        val project = ProjectSummary(
            id = id,
            name = name,
            location = uri.toString(),
            source = ProjectSource.EXTERNAL,
            sample = false,
            lastOpened = System.currentTimeMillis()
        )
        if (existing == null) updateProjects(projects + project) else updateProjects(projects.map { if (it.id == id) project else it })
        openProject(project)
    }

    fun openProject(project: ProjectSummary) {
        loadToken++
        val token = loadToken
        currentProject = project
        loadingProject = true
        tree = emptyList()
        tabs = emptyList()
        activeTabPath = null
        clearHistory()
        consoleLines = welcomeConsole(project)

        viewModelScope.launch {
            val loadedTree = withContext(Dispatchers.IO) {
                runCatching { repository.listTree(project) }.getOrDefault(emptyList())
            }
            if (token != loadToken) return@launch

            val leaves = repository.leaves(loadedTree)
            val leavesByPath = leaves.associateBy { it.path }
            val skippedNames = ArrayList<String>()

            val updatedProject = project.copy(lastOpened = System.currentTimeMillis())
            updateProjects(projects.map { if (it.id == updatedProject.id) updatedProject else it })

            val session = projectStore.loadSession(project.id)
            val pathsToRestore = session?.openPaths.orEmpty().filter { it in leavesByPath }
            val restoredTabs = withContext(Dispatchers.IO) {
                pathsToRestore.mapNotNull { path ->
                    val node = leavesByPath[path] ?: return@mapNotNull null
                    if (node.size > MAX_FILE_SIZE) {
                        skippedNames.add(node.name)
                        return@mapNotNull null
                    }
                    runCatching {
                        val content = repository.readText(updatedProject, path)
                        OpenTab(
                            path = path,
                            name = node.name,
                            content = content,
                            savedContent = content,
                            language = node.language
                        )
                    }.getOrNull()
                }
            }
            if (token != loadToken) return@launch

            currentProject = updatedProject
            tree = loadedTree
            tabs = restoredTabs
            activeTabPath = session?.activePath?.takeIf { path -> restoredTabs.any { it.path == path } }
                ?: restoredTabs.firstOrNull()?.path
            loadingProject = false
            if (skippedNames.isNotEmpty()) {
                snackbarMessage = "Skipped ${skippedNames.first()}: larger than 1.5 MB"
            }
        }
    }

    fun closeProject() {
        loadToken++
        currentProject = null
        loadingProject = false
        tree = emptyList()
        tabs = emptyList()
        activeTabPath = null
        consoleLines = emptyList()
        clearHistory()
    }

    fun deleteProject(project: ProjectSummary) {
        if (project.source == ProjectSource.INTERNAL) {
            repository.deleteInternalProject(project.location)
        }
        projectStore.removeSession(project.id)
        updateProjects(projects.filterNot { it.id == project.id })
        if (currentProject?.id == project.id) closeProject()
        snackbarMessage = if (project.isExternal) "Removed from RSCode. Files on the device are unchanged." else "Project deleted"
    }

    fun refreshTree() {
        val project = currentProject ?: return
        val token = loadToken
        viewModelScope.launch {
            val refreshed = withContext(Dispatchers.IO) { repository.listTree(project) }
            if (token == loadToken && currentProject?.id == project.id) tree = refreshed
        }
    }

    private fun updateProjects(updated: List<ProjectSummary>) {
        projects = updated.sortedByDescending { it.lastOpened }
        projectStore.saveProjects(projects)
    }

    // ---------------------------------------------------------------------
    // Tabs and files
    // ---------------------------------------------------------------------

    fun openFile(path: String) = openFileAt(path, null, 0)

    fun openFileAt(path: String, line: Int?, column: Int) {
        val project = currentProject ?: return
        val existing = tabs.firstOrNull { it.path == path }
        if (existing != null) {
            activeTabPath = path
            if (line != null) {
                val offset = offsetForLineColumn(existing.content, line, column)
                setTabSelection(path, offset, offset, reveal = true)
            }
            persistSession()
            return
        }

        val node = repository.leaves(tree).firstOrNull { it.path == path && !it.isDirectory }
        if (node == null) {
            snackbarMessage = "File not found: $path"
            return
        }
        if (node.size > MAX_FILE_SIZE) {
            snackbarMessage = "${node.name} is larger than 1.5 MB"
            return
        }

        viewModelScope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching { repository.readText(project, path) }.getOrNull()
            }
            if (currentProject?.id != project.id) return@launch
            if (content == null) {
                snackbarMessage = "Could not open ${node.name}"
                return@launch
            }
            val offset = if (line != null) offsetForLineColumn(content, line, column) else 0
            val newTab = OpenTab(
                path = path,
                name = node.name,
                content = content,
                savedContent = content,
                language = node.language,
                selectionStart = offset,
                selectionEnd = offset,
                revealVersion = if (line != null) 1 else 0
            )
            tabs = tabs.filterNot { it.path == path } + newTab
            activeTabPath = path
            persistSession()
        }
    }

    fun selectTab(path: String) {
        if (tabs.any { it.path == path }) {
            activeTabPath = path
            persistSession()
        }
    }

    fun closeTab(path: String) {
        val index = tabs.indexOfFirst { it.path == path }
        if (index < 0) return
        val remaining = tabs.filterNot { it.path == path }
        tabs = remaining
        if (activeTabPath == path) {
            activeTabPath = remaining.getOrNull(index)?.path
                ?: remaining.getOrNull(index - 1)?.path
                ?: remaining.firstOrNull()?.path
        }
        removeHistory(path)
        persistSession()
    }

    fun closeAllTabs() {
        tabs.forEach { removeHistory(it.path) }
        tabs = emptyList()
        activeTabPath = null
        persistSession()
    }

    fun saveAll(): Boolean {
        val project = currentProject ?: return false
        val dirty = tabs.filter { it.isDirty }
        if (dirty.isEmpty()) {
            snackbarMessage = "Everything is saved"
            return true
        }
        val failed = ArrayList<String>()
        var saved = 0
        dirty.forEach { tab ->
            if (repository.writeText(project, tab.path, tab.content)) {
                saved++
                tabs = tabs.map { current ->
                    if (current.path == tab.path) current.copy(savedContent = current.content) else current
                }
            } else {
                failed.add(tab.name)
            }
        }
        snackbarMessage = when {
            failed.isEmpty() && saved == 1 -> "${dirty.first().name} saved"
            failed.isEmpty() -> "$saved files saved"
            saved == 0 -> "Could not save ${failed.first()}"
            else -> "Saved $saved files. Could not save ${failed.joinToString()}"
        }
        return failed.isEmpty()
    }

    fun refreshProject() {
        val project = currentProject ?: return
        val token = loadToken
        viewModelScope.launch {
            val refreshed = withContext(Dispatchers.IO) { repository.listTree(project) }
            if (token != loadToken || currentProject?.id != project.id) return@launch
            tree = refreshed
            snackbarMessage = "Files refreshed"
        }
    }

    private fun createFileInternal(rawPath: String, content: String?, openAfter: Boolean): Boolean {
        val project = currentProject ?: return false
        val path = normalizeRelativePath(rawPath, isFolder = false)
        if (path == null) {
            snackbarMessage = "Enter a valid file path, for example src/app.kt"
            return false
        }
        val name = path.substringAfterLast('/')
        if (!repository.createFile(project, path)) {
            snackbarMessage = "$name already exists or could not be created"
            return false
        }
        if (content != null) repository.writeText(project, path, content)
        refreshTree()
        if (openAfter) {
            val initial = content ?: ""
            val language = LanguageId.fromFileName(name)
            tabs = tabs.filterNot { it.path == path } + OpenTab(
                path = path,
                name = name,
                content = initial,
                savedContent = initial,
                language = language
            )
            activeTabPath = path
            removeHistory(path)
            persistSession()
        }
        snackbarMessage = "Created $path"
        return true
    }

    fun createFile(rawPath: String): Boolean = createFileInternal(rawPath, null, openAfter = true)

    fun createFolder(rawPath: String): Boolean {
        val project = currentProject ?: return false
        val path = normalizeRelativePath(rawPath, isFolder = true)
        if (path == null) {
            snackbarMessage = "Enter a valid folder path"
            return false
        }
        if (!repository.createFolder(project, path)) {
            snackbarMessage = "Folder already exists or could not be created"
            return false
        }
        refreshTree()
        snackbarMessage = "Created folder $path"
        return true
    }

    fun deleteEntry(path: String): Boolean {
        val project = currentProject ?: return false
        if (!repository.delete(project, path)) {
            snackbarMessage = "Could not delete ${path.substringAfterLast('/')}"
            return false
        }
        val removedPaths = tabs.filter { it.path == path || it.path.startsWith("$path/") }.map { it.path }
        tabs = tabs.filterNot { it.path == path || it.path.startsWith("$path/") }
        if (activeTabPath != null && activeTabPath !in tabs.map { it.path }) {
            activeTabPath = tabs.lastOrNull()?.path
        }
        removedPaths.forEach { removeHistory(it) }
        refreshTree()
        persistSession()
        snackbarMessage = "Deleted ${path.substringAfterLast('/')}"
        return true
    }

    fun renameEntry(path: String, newNameRaw: String): String? {
        val project = currentProject ?: return null
        val newName = newNameRaw.trim()
        val newPath = repository.rename(project, path, newName)
        if (newPath == null) {
            snackbarMessage = "Could not rename to \"$newName\". The name may be in use."
            return null
        }
        if (newPath == path) return path

        fun remap(value: String): String = when {
            value == path -> newPath
            value.startsWith("$path/") -> newPath + value.removePrefix(path)
            else -> value
        }

        tabs = tabs.map { tab ->
            when {
                tab.path == path || tab.path.startsWith("$path/") -> {
                    val mapped = remap(tab.path)
                    tab.copy(
                        path = mapped,
                        name = mapped.substringAfterLast('/'),
                        language = if (mapped == tab.path) tab.language else LanguageId.fromFileName(mapped)
                    )
                }

                else -> tab
            }
        }
        activeTabPath = activeTabPath?.let { remap(it) }

        val oldUndo = undoStacks.toMap()
        undoStacks.clear()
        oldUndo.forEach { (key, value) -> undoStacks[remap(key)] = value }
        val oldRedo = redoStacks.toMap()
        redoStacks.clear()
        oldRedo.forEach { (key, value) -> redoStacks[remap(key)] = value }
        val oldEditTimes = lastEditAt.toMap()
        lastEditAt.clear()
        oldEditTimes.forEach { (key, value) -> lastEditAt[remap(key)] = value }

        refreshTree()
        persistSession()
        snackbarMessage = "Renamed to $newName"
        return newPath
    }

    private fun persistSession() {
        val project = currentProject ?: return
        projectStore.saveSession(project.id, tabs.map { it.path }, activeTabPath)
    }

    // ---------------------------------------------------------------------
    // Editing
    // ---------------------------------------------------------------------

    fun onEditorValueChange(path: String, newText: String, selectionStart: Int, selectionEnd: Int) {
        val tab = tabs.firstOrNull { it.path == path } ?: return
        val rawStart = selectionStart.coerceIn(0, newText.length)
        val rawEnd = selectionEnd.coerceIn(rawStart, newText.length)
        if (tab.content == newText) {
            setTabSelection(path, rawStart, rawEnd, reveal = false)
            return
        }

        val result = EditorEngine.applyTyping(
            oldText = tab.content,
            newText = newText,
            selectionStart = rawStart,
            selectionEnd = rawEnd,
            language = tab.language,
            tabSize = settings.tabSize,
            autoCloseBrackets = settings.autoCloseBrackets
        )
        if (result.text != tab.content) recordUndo(tab)
        tabs = tabs.map {
            if (it.path == path) {
                it.copy(
                    content = result.text,
                    selectionStart = result.selectionStart.coerceIn(0, result.text.length),
                    selectionEnd = result.selectionEnd.coerceIn(0, result.text.length)
                )
            } else {
                it
            }
        }
    }

    fun setTabSelection(path: String, start: Int, end: Int, reveal: Boolean) {
        tabs = tabs.map { tab ->
            if (tab.path != path) return@map tab
            val safeStart = start.coerceIn(0, tab.content.length)
            val safeEnd = end.coerceIn(safeStart, tab.content.length)
            tab.copy(
                selectionStart = safeStart,
                selectionEnd = safeEnd,
                revealVersion = if (reveal) tab.revealVersion + 1 else tab.revealVersion
            )
        }
    }

    fun insertSnippet(snippet: String) {
        val tab = activeTab ?: return
        val start = tab.selectionStart.coerceIn(0, tab.content.length)
        val end = tab.selectionEnd.coerceIn(start, tab.content.length)
        val newText = tab.content.replaceRange(start, end, snippet)
        recordUndo(tab, force = true)
        val cursor = start + snippet.length
        tabs = tabs.map {
            if (it.path == tab.path) {
                it.copy(content = newText, selectionStart = cursor, selectionEnd = cursor)
            } else {
                it
            }
        }
    }

    fun insertTab() {
        val tab = activeTab ?: return
        val start = tab.selectionStart.coerceIn(0, tab.content.length)
        val end = tab.selectionEnd.coerceIn(start, tab.content.length)
        if (start == end) {
            val column = start - lineStartIndex(tab.content, start)
            val spaces = settings.tabSize - (column % settings.tabSize)
            insertSnippet(" ".repeat(spaces))
        } else {
            applyEdit(EditorEngine.indentLines(tab.content, start, end, " ".repeat(settings.tabSize), add = true), tab, reveal = false)
        }
    }

    fun undo() {
        val path = activeTabPath ?: return
        val tab = activeTab(path) ?: return
        val stack = undoStacks[path] ?: return
        val previous = stack.removeLastOrNull() ?: return
        redoStacks.getOrPut(path) { ArrayDeque() }.addLast(tab.content)
        lastEditAt[path] = 0L
        val cursor = previous.length.coerceAtMost(tab.selectionStart)
        tabs = tabs.map {
            if (it.path == path) {
                it.copy(
                    content = previous,
                    selectionStart = cursor,
                    selectionEnd = cursor,
                    revealVersion = it.revealVersion + 1
                )
            } else {
                it
            }
        }
    }

    fun redo() {
        val path = activeTabPath ?: return
        val tab = activeTab(path) ?: return
        val stack = redoStacks[path] ?: return
        val next = stack.removeLastOrNull() ?: return
        undoStacks.getOrPut(path) { ArrayDeque() }.addLast(tab.content)
        lastEditAt[path] = 0L
        val cursor = next.length.coerceAtMost(tab.selectionStart)
        tabs = tabs.map {
            if (it.path == path) {
                it.copy(
                    content = next,
                    selectionStart = cursor,
                    selectionEnd = cursor,
                    revealVersion = it.revealVersion + 1
                )
            } else {
                it
            }
        }
    }

    fun toggleComment() {
        val tab = activeTab ?: return
        if (tab.language.lineComment == null) {
            snackbarMessage = "Line comments are not available for ${tab.language.displayName}"
            return
        }
        val result = EditorEngine.toggleLineComment(tab.content, tab.selectionStart, tab.selectionEnd, tab.language.lineComment)
        if (!result.changed) return
        applyEdit(result, tab, reveal = true)
        snackbarMessage = "Toggled line comment"
    }

    fun duplicateLine() {
        val tab = activeTab ?: return
        val result = EditorEngine.duplicateLines(tab.content, tab.selectionStart, tab.selectionEnd)
        applyEdit(result, tab, reveal = true)
    }

    private fun applyEdit(result: EditResult, tab: OpenTab, reveal: Boolean) {
        if (!result.changed) return
        recordUndo(tab, force = true)
        tabs = tabs.map {
            if (it.path == tab.path) {
                it.copy(
                    content = result.text,
                    selectionStart = result.selectionStart.coerceIn(0, result.text.length),
                    selectionEnd = result.selectionEnd.coerceIn(0, result.text.length),
                    revealVersion = if (reveal) it.revealVersion + 1 else it.revealVersion
                )
            } else {
                it
            }
        }
    }

    fun findNextInFile(query: String, matchCase: Boolean): Boolean {
        val tab = activeTab ?: return false
        if (query.isEmpty()) return false
        val from = if (tab.selectionEnd > tab.selectionStart) tab.selectionEnd else tab.selectionStart
        val range = EditorEngine.findNext(tab.content, query, from, matchCase) ?: return false
        setTabSelection(tab.path, range.first, range.last + 1, reveal = true)
        return true
    }

    fun findPreviousInFile(query: String, matchCase: Boolean): Boolean {
        val tab = activeTab ?: return false
        if (query.isEmpty()) return false
        val range = EditorEngine.findPrevious(tab.content, query, tab.selectionStart, matchCase) ?: return false
        setTabSelection(tab.path, range.first, range.last + 1, reveal = true)
        return true
    }

    fun replaceAllInFile(query: String, replacement: String, matchCase: Boolean): Int {
        val tab = activeTab ?: return 0
        if (query.isEmpty()) return 0
        val (newText, count) = EditorEngine.replaceAll(tab.content, query, replacement, matchCase)
        if (count == 0) return 0
        recordUndo(tab, force = true)
        tabs = tabs.map {
            if (it.path == tab.path) {
                it.copy(
                    content = newText,
                    selectionStart = it.selectionStart.coerceIn(0, newText.length),
                    selectionEnd = it.selectionEnd.coerceIn(0, newText.length)
                )
            } else {
                it
            }
        }
        return count
    }

    fun replaceNextInFile(query: String, replacement: String, matchCase: Boolean): Boolean {
        val tab = activeTab ?: return false
        if (query.isEmpty()) return false
        val from = tab.selectionStart.coerceIn(0, tab.content.length)
        val result = EditorEngine.replaceNext(tab.content, query, replacement, from, matchCase) ?: return false
        recordUndo(tab, force = true)
        tabs = tabs.map {
            if (it.path == tab.path) {
                it.copy(
                    content = result.text,
                    selectionStart = result.cursor.coerceIn(0, result.text.length),
                    selectionEnd = result.cursor.coerceIn(0, result.text.length),
                    revealVersion = it.revealVersion + 1
                )
            } else {
                it
            }
        }
        return true
    }

    private fun recordUndo(tab: OpenTab, force: Boolean = false) {
        val now = System.currentTimeMillis()
        val last = lastEditAt[tab.path] ?: 0L
        if (force || now - last > EDIT_COALESCE_MS) {
            val stack = undoStacks.getOrPut(tab.path) { ArrayDeque() }
            stack.addLast(tab.content)
            while (stack.size > MAX_HISTORY) stack.removeFirst()
        }
        lastEditAt[tab.path] = now
        redoStacks[tab.path]?.clear()
    }

    private fun activeTab(path: String): OpenTab? = tabs.firstOrNull { it.path == path }

    private fun removeHistory(path: String) {
        undoStacks.remove(path)
        redoStacks.remove(path)
        lastEditAt.remove(path)
    }

    private fun clearHistory() {
        undoStacks.clear()
        redoStacks.clear()
        lastEditAt.clear()
    }

    private fun lineStartIndex(text: String, index: Int): Int {
        if (index <= 0) return 0
        val newline = text.lastIndexOf('\n', index - 1)
        return if (newline < 0) 0 else newline + 1
    }

    private fun offsetForLineColumn(content: String, line: Int, column: Int): Int {
        if (line <= 1) return column.coerceAtLeast(0).coerceAtMost(content.length)
        var currentLine = 1
        var index = 0
        while (currentLine < line && index < content.length) {
            if (content[index] == '\n') currentLine++
            index++
        }
        return (index + column.coerceAtLeast(0)).coerceIn(0, content.length)
    }

    // ---------------------------------------------------------------------
    // Search
    // ---------------------------------------------------------------------

    suspend fun searchProject(
        query: String,
        matchCase: Boolean,
        useRegex: Boolean,
        maxResults: Int = 300
    ): SearchOutcome {
        val project = currentProject ?: return SearchOutcome()
        if (query.isBlank()) return SearchOutcome()
        val regex = if (useRegex) {
            runCatching {
                val options = if (matchCase) emptySet() else setOf(RegexOption.IGNORE_CASE)
                Regex(query, options)
            }.getOrElse { return SearchOutcome(error = "Invalid regular expression") }
        } else {
            null
        }
        val leaves = repository.leaves(tree)
        return withContext(Dispatchers.IO) {
            val results = ArrayList<SearchFileResult>()
            var total = 0
            var truncated = false
            for (leaf in leaves) {
                if (total >= maxResults) {
                    truncated = true
                    break
                }
                if (leaf.size > MAX_SEARCH_FILE_SIZE) continue
                val text = runCatching { repository.readText(project, leaf.path) }.getOrNull() ?: continue
                if ('\u0000' in text) continue
                val matches = ArrayList<SearchMatch>()
                text.lineSequence().forEachIndexed { lineIndex, line ->
                    if (total >= maxResults) {
                        truncated = true
                        return@forEachIndexed
                    }
                    if (regex != null) {
                        regex.findAll(line).forEach { match ->
                            if (total >= maxResults) {
                                truncated = true
                                return@forEach
                            }
                            if (match.range.isEmpty()) return@forEach
                            matches.add(buildSearchMatch(line, match.range.first, match.range.last + 1, lineIndex + 1))
                            total++
                        }
                    } else {
                        var from = 0
                        while (from <= line.length - query.length) {
                            if (total >= maxResults) {
                                truncated = true
                                break
                            }
                            // Literal matches come from the native Rust engine when it is loaded.
                            val range = EditorEngine.findFrom(line, query, from, matchCase) ?: break
                            matches.add(buildSearchMatch(line, range.first, range.last + 1, lineIndex + 1))
                            total++
                            from = range.last + 1
                        }
                    }
                }
                if (matches.isNotEmpty()) {
                    results.add(SearchFileResult(leaf.path, leaf.name, leaf.language, matches))
                }
                if (total >= maxResults) {
                    truncated = true
                    if (results.isNotEmpty()) break
                }
            }
            SearchOutcome(results = results, totalMatches = total, truncated = truncated)
        }
    }

    private fun buildSearchMatch(line: String, matchStart: Int, matchEnd: Int, lineNumber: Int): SearchMatch {
        val windowStart = (matchStart - 28).coerceAtLeast(0)
        val windowEnd = (windowStart + 150).coerceAtMost(line.length)
        val prefix = if (windowStart > 0) "…" else ""
        val suffix = if (windowEnd < line.length) "…" else ""
        val snippet = prefix + line.substring(windowStart, windowEnd).trimEnd() + suffix
        val adjustedStart = prefix.length + (matchStart - windowStart)
        val adjustedEnd = prefix.length + (matchEnd.coerceAtMost(windowEnd) - windowStart)
        return SearchMatch(
            lineNumber = lineNumber,
            lineText = snippet,
            matchStart = adjustedStart,
            matchEnd = adjustedEnd.coerceAtMost(snippet.length),
            sourceColumn = matchStart
        )
    }

    // ---------------------------------------------------------------------
    // Console
    // ---------------------------------------------------------------------

    private fun welcomeConsole(project: ProjectSummary): List<ConsoleLine> = listOf(
        consoleLine("RSCode Console · ${project.name}", ConsoleLineKind.MUTED),
        consoleLine("Built-in commands: ls, tree, cat, open, new, pwd, stats, echo, date, clear, help", ConsoleLineKind.MUTED)
    )

    private fun consoleLine(text: String, kind: ConsoleLineKind): ConsoleLine =
        ConsoleLine(nextConsoleId++, text, kind)

    private fun addConsole(text: String, kind: ConsoleLineKind) {
        consoleLines = consoleLines + consoleLine(text, kind)
    }

    fun clearConsole() {
        consoleLines = emptyList()
    }

    fun runConsoleCommand(raw: String) {
        val input = raw.trim()
        if (input.isEmpty()) return
        val project = currentProject ?: return
        addConsole("$ $input", ConsoleLineKind.INPUT)
        val command = input.substringBefore(' ').lowercase(Locale.ROOT)
        val argument = input.substringAfter(' ', "").trim()

        when (command) {
            "help" -> {
                addConsole(
                    "ls [folder]     List files in the project or a folder\n" +
                        "tree            Show the project as a tree\n" +
                        "cat <file>      Print a file\n" +
                        "open <file>     Open a file in the editor\n" +
                        "new <file> [text]  Create a file, optionally with text\n" +
                        "pwd             Show the project location type\n" +
                        "stats           Count files, lines and bytes\n" +
                        "echo <text>     Print text\n" +
                        "date            Show the current date and time\n" +
                        "clear           Clear the console",
                    ConsoleLineKind.OUTPUT
                )
            }

            "clear" -> clearConsole()

            "pwd" -> {
                val where = if (project.isExternal) "Picked folder on this device" else "App-private project folder"
                addConsole("/${ProjectTemplates.slug(project.name)}\n$where", ConsoleLineKind.OUTPUT)
            }

            "ls" -> {
                val target = argument.trim('/').trim()
                val nodes: List<FileNode>? = when (target) {
                    "", ".", "/" -> tree
                    else -> findNode(tree, target)?.let { node ->
                        if (node.isDirectory) node.children else {
                            addConsole("${node.name}  (${formatBytes(node.size)})", ConsoleLineKind.OUTPUT)
                            return
                        }
                    }
                }
                if (nodes == null) {
                    addConsole("ls: folder not found: $argument", ConsoleLineKind.ERROR)
                } else if (nodes.isEmpty()) {
                    addConsole("(empty folder)", ConsoleLineKind.MUTED)
                } else {
                    addConsole(
                        nodes.joinToString("\n") { node ->
                            if (node.isDirectory) "${node.name}/" else "${node.name}  ${formatBytes(node.size)}"
                        },
                        ConsoleLineKind.OUTPUT
                    )
                }
            }

            "tree" -> {
                if (tree.isEmpty()) {
                    addConsole("(empty project)", ConsoleLineKind.MUTED)
                } else {
                    val lines = ArrayList<String>()
                    lines.add("/${ProjectTemplates.slug(project.name)}")
                    appendTreeLines(tree, "", lines)
                    addConsole(lines.joinToString("\n"), ConsoleLineKind.OUTPUT)
                }
            }

            "cat" -> {
                val path = normalizeRelativePath(argument, isFolder = false)
                if (path == null) {
                    addConsole("cat: usage: cat <file>", ConsoleLineKind.ERROR)
                    return
                }
                val content = runCatching { repository.readText(project, path) }.getOrNull()
                if (content == null) {
                    addConsole("cat: file not found: $path", ConsoleLineKind.ERROR)
                } else if ('\u0000' in content) {
                    addConsole("cat: $path looks like a binary file", ConsoleLineKind.ERROR)
                } else {
                    val clipped = if (content.length > CONSOLE_TEXT_LIMIT) {
                        content.take(CONSOLE_TEXT_LIMIT) + "\n… output clipped at ${CONSOLE_TEXT_LIMIT / 1000}k characters"
                    } else {
                        content.trimEnd('\n')
                    }
                    addConsole(clipped.ifEmpty { "(empty file)" }, ConsoleLineKind.OUTPUT)
                }
            }

            "open" -> {
                val path = normalizeRelativePath(argument, isFolder = false)
                val node = if (path == null) null else repository.leaves(tree).firstOrNull { it.path == path }
                if (node == null) {
                    addConsole("open: file not found: $argument", ConsoleLineKind.ERROR)
                } else {
                    openFileAt(node.path, null, 0)
                    addConsole("Opened ${node.path}", ConsoleLineKind.SUCCESS)
                }
            }

            "new" -> {
                val pathPart = argument.substringBefore(' ').trim()
                val text = argument.substringAfter(' ', "").ifEmpty { "" }
                if (pathPart.isEmpty()) {
                    addConsole("new: usage: new <file> [text]", ConsoleLineKind.ERROR)
                } else if (createFileInternal(pathPart, text, openAfter = false)) {
                    addConsole("Created $pathPart", ConsoleLineKind.SUCCESS)
                } else {
                    addConsole("new: could not create $pathPart", ConsoleLineKind.ERROR)
                }
            }

            "stats" -> {
                val leaves = repository.leaves(tree)
                var lines = 0
                var bytes = 0L
                val languages = HashMap<String, Int>()
                for (leaf in leaves) {
                    bytes += leaf.size
                    val text = if (leaf.size <= MAX_SEARCH_FILE_SIZE) {
                        runCatching { repository.readText(project, leaf.path) }.getOrNull()
                    } else {
                        null
                    }
                    if (text != null) lines += text.count { it == '\n' } + 1
                    val label = leaf.language.displayName
                    languages[label] = (languages[label] ?: 0) + 1
                }
                val languageLine = languages.entries.sortedByDescending { it.value }.take(5)
                    .joinToString(" · ") { "${it.key} ${it.value}" }
                val folders = countFolders(tree)
                addConsole(
                    "${leaves.size} files, $folders folders\n$lines lines, ${formatBytes(bytes)}\n$languageLine",
                    ConsoleLineKind.OUTPUT
                )
            }

            "echo" -> addConsole(argument, ConsoleLineKind.OUTPUT)

            "date" -> addConsole(DateFormat.getDateTimeInstance().format(Date()), ConsoleLineKind.OUTPUT)

            else -> addConsole("Unknown command: $command. Type help for the command list.", ConsoleLineKind.ERROR)
        }
    }

    private fun findNode(nodes: List<FileNode>, path: String): FileNode? {
        for (node in nodes) {
            if (node.path == path) return node
            if (node.isDirectory && path.startsWith(node.path + "/")) {
                findNode(node.children, path)?.let { return it }
            }
        }
        return null
    }

    private fun appendTreeLines(nodes: List<FileNode>, prefix: String, out: MutableList<String>) {
        nodes.forEachIndexed { index, node ->
            val last = index == nodes.lastIndex
            out.add(prefix + if (last) "└── " else "├── " + node.name + if (node.isDirectory) "/" else "")
            if (node.isDirectory) {
                appendTreeLines(node.children, prefix + if (last) "    " else "│   ", out)
            }
        }
    }

    private fun countFolders(nodes: List<FileNode>): Int {
        var count = 0
        nodes.forEach { node ->
            if (node.isDirectory) {
                count += 1 + countFolders(node.children)
            }
        }
        return count
    }

    private fun formatBytes(bytes: Long): String = when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    // ---------------------------------------------------------------------
    // Settings and messages
    // ---------------------------------------------------------------------

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(settings).let {
            it.copy(
                fontSize = it.fontSize.coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE),
                tabSize = if (it.tabSize == 2 || it.tabSize == 8) it.tabSize else 4
            )
        }
        settings = updated
        settingsStore.save(updated)
    }

    fun setTheme(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }

    fun toggleTheme() {
        val next = when (settings.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setTheme(next)
        snackbarMessage = "Theme: ${next.label}"
    }

    fun toggleWordWrap() {
        updateSettings { it.copy(wordWrap = !it.wordWrap) }
        snackbarMessage = if (settings.wordWrap) "Word wrap on" else "Word wrap off"
    }

    fun toggleLineNumbers() {
        updateSettings { it.copy(lineNumbers = !it.lineNumbers) }
        snackbarMessage = if (settings.lineNumbers) "Line numbers on" else "Line numbers off"
    }

    fun adjustFontSize(delta: Int) {
        updateSettings { it.copy(fontSize = it.fontSize + delta) }
        snackbarMessage = "Font size ${settings.fontSize} pt"
    }

    fun consumeMessage() {
        snackbarMessage = null
    }

    private fun normalizeRelativePath(raw: String, isFolder: Boolean): String? {
        val value = raw.trim().replace('\\', '/').trim('/')
        if (value.isEmpty()) return null
        if (!isFolder && raw.trimEnd().endsWith("/")) return null
        val parts = value.split('/')
        if (parts.any { it.isBlank() || it == "." || it == ".." || '\u0000' in it }) return null
        return parts.joinToString("/")
    }

    companion object {
        const val SAMPLE_PROJECT_ID = "sample-rscode-tour"
        const val MAX_FILE_SIZE = 1_500_000L
        private const val MAX_SEARCH_FILE_SIZE = 512_000L
        private const val MAX_HISTORY = 100
        private const val EDIT_COALESCE_MS = 700L
        private const val MIN_FONT_SIZE = 12
        private const val MAX_FONT_SIZE = 22
        private const val CONSOLE_TEXT_LIMIT = 20_000
    }
}
