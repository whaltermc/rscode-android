package com.rokartur.rscode.mobile.data

import com.rokartur.rscode.mobile.editor.LanguageId

enum class ProjectSource { INTERNAL, EXTERNAL }

data class ProjectSummary(
    val id: String,
    val name: String,
    val location: String,
    val source: ProjectSource = ProjectSource.INTERNAL,
    val sample: Boolean = false,
    val lastOpened: Long = 0L
) {
    val isExternal: Boolean get() = source == ProjectSource.EXTERNAL
}

data class FileNode(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val children: List<FileNode> = emptyList(),
    val size: Long = 0L,
    val modified: Long = 0L
) {
    val language: LanguageId
        get() = if (isDirectory) LanguageId.PLAIN_TEXT else LanguageId.fromFileName(name)
}

data class OpenTab(
    val path: String,
    val name: String,
    val content: String,
    val savedContent: String,
    val language: LanguageId,
    val selectionStart: Int = 0,
    val selectionEnd: Int = 0,
    val revealVersion: Int = 0
) {
    val isDirty: Boolean get() = content != savedContent

    fun lineAndColumn(): Pair<Int, Int> {
        val safe = selectionStart.coerceIn(0, content.length)
        var line = 1
        var lineStart = 0
        for (i in 0 until safe) {
            if (content[i] == '\n') {
                line++
                lineStart = i + 1
            }
        }
        return line to (safe - lineStart + 1)
    }
}

enum class ConsoleLineKind { INPUT, OUTPUT, ERROR, MUTED, SUCCESS }

data class ConsoleLine(
    val id: Long,
    val text: String,
    val kind: ConsoleLineKind
)

data class SearchMatch(
    val lineNumber: Int,
    val lineText: String,
    val matchStart: Int,
    val matchEnd: Int,
    val sourceColumn: Int = 0
)

data class SearchFileResult(
    val path: String,
    val name: String,
    val language: LanguageId,
    val matches: List<SearchMatch>
)

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val fontSize: Int = 14,
    val tabSize: Int = 4,
    val wordWrap: Boolean = false,
    val lineNumbers: Boolean = true,
    val autoCloseBrackets: Boolean = true,
    val symbolBar: Boolean = true
)

enum class ProjectTemplate(
    val title: String,
    val description: String,
    val badge: String
) {
    EMPTY("Empty project", "A clean folder with a README", "MD"),
    WEB("Web app", "HTML, CSS and JavaScript starter", "WEB"),
    PYTHON("Python script", "A small runnable Python program", "PY"),
    RUST("Rust CLI", "Cargo manifest and a Rust main file", "RS"),
    KOTLIN("Kotlin starter", "A tiny Kotlin/JVM console app", "KT")
}
