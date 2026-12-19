package com.rokartur.rscode.mobile.editor

data class EditResult(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
    val changed: Boolean = true
)

data class ReplaceResult(
    val text: String,
    val cursor: Int,
    val range: IntRange
)

/**
 * Text editing operations used by the editor, find sheet, workspace search and command palette.
 *
 * Every operation runs in the native Rust core when `librscode_core.so` is loaded.
 * The Kotlin implementation below is only a fallback for builds without the native library.
 */
object EditorEngine {

    fun countMatches(text: String, query: String, matchCase: Boolean): Int {
        if (query.isEmpty()) return 0
        if (RustCore.available) return RustCore.countMatches(text, query, matchCase)
        return KotlinFallback.countMatches(text, query, matchCase)
    }

    fun findFrom(text: String, query: String, from: Int, matchCase: Boolean): IntRange? {
        if (query.isEmpty()) return null
        if (RustCore.available) return RustCore.findFrom(text, query, from.coerceAtLeast(0), matchCase)
        return KotlinFallback.findFrom(text, query, from, matchCase)
    }

    fun findNext(text: String, query: String, from: Int, matchCase: Boolean): IntRange? {
        if (query.isEmpty()) return null
        if (RustCore.available) {
            val start = from.coerceIn(0, text.length)
            RustCore.findFrom(text, query, start, matchCase)?.let { return it }
            if (start > 0) {
                RustCore.findFrom(text, query, 0, matchCase)?.let { wrapped ->
                    if (wrapped.first < start) return wrapped
                }
            }
            return null
        }
        return KotlinFallback.findNext(text, query, from, matchCase)
    }

    fun findPrevious(text: String, query: String, before: Int, matchCase: Boolean): IntRange? {
        if (query.isEmpty() || text.isEmpty()) return null
        if (RustCore.available) return RustCore.findPrevious(text, query, before, matchCase)
        return KotlinFallback.findPrevious(text, query, before, matchCase)
    }

    fun replaceAll(text: String, query: String, replacement: String, matchCase: Boolean): Pair<String, Int> {
        if (query.isEmpty()) return text to 0
        if (RustCore.available) {
            return RustCore.replaceAll(text, query, replacement, matchCase) ?: (text to 0)
        }
        return KotlinFallback.replaceAll(text, query, replacement, matchCase)
    }

    fun replaceNext(
        text: String,
        query: String,
        replacement: String,
        from: Int,
        matchCase: Boolean
    ): ReplaceResult? {
        if (query.isEmpty()) return null
        if (RustCore.available) return RustCore.replaceNext(text, query, replacement, from, matchCase)
        return KotlinFallback.replaceNext(text, query, replacement, from, matchCase)
    }

    fun toggleLineComment(text: String, selectionStart: Int, selectionEnd: Int, comment: String?): EditResult {
        if (comment.isNullOrEmpty()) return EditResult(text, selectionStart, selectionEnd, changed = false)
        if (RustCore.available) {
            RustCore.toggleLineComment(text, selectionStart, selectionEnd, comment)?.let { return it }
        }
        return KotlinFallback.toggleLineComment(text, selectionStart, selectionEnd, comment)
    }

    fun duplicateLines(text: String, selectionStart: Int, selectionEnd: Int): EditResult {
        if (RustCore.available) {
            RustCore.duplicateLines(text, selectionStart, selectionEnd)?.let { return it }
        }
        return KotlinFallback.duplicateLines(text, selectionStart, selectionEnd)
    }

    /**
     * Applies touch-keyboard helpers to a single inserted character: auto-closing
     * brackets, skipping over an existing closing bracket and keeping indentation
     * on a new line inside a block.
     */
    fun applyTyping(
        oldText: String,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        language: LanguageId,
        tabSize: Int,
        autoCloseBrackets: Boolean
    ): EditResult {
        if (RustCore.available) {
            RustCore.applyTyping(
                oldText, newText, selectionStart, selectionEnd,
                language, tabSize, autoCloseBrackets
            )?.let { return it }
        }
        return KotlinFallback.applyTyping(
            oldText, newText, selectionStart, selectionEnd, language, tabSize, autoCloseBrackets
        )
    }

    fun indentLines(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        unit: String,
        add: Boolean
    ): EditResult {
        if (RustCore.available) {
            RustCore.indentLines(text, selectionStart, selectionEnd, unit, add)?.let { return it }
        }
        return KotlinFallback.indentLines(text, selectionStart, selectionEnd, unit, add)
    }

    fun lineIndentAt(text: String, offset: Int): String {
        if (RustCore.available) {
            RustCore.lineIndentAt(text, offset)?.let { return it }
        }
        return KotlinFallback.lineIndentAt(text, offset)
    }
}

/** Pure Kotlin fallback. Used only when the native Rust library is not available. */
private object KotlinFallback {

    fun findFrom(text: String, query: String, from: Int, matchCase: Boolean): IntRange? {
        if (query.isEmpty()) return null
        val start = from.coerceIn(0, text.length)
        if (start > text.length - query.length) return null
        val index = text.indexOf(query, start, ignoreCase = !matchCase)
        if (index < 0) return null
        return index until (index + query.length)
    }

    fun countMatches(text: String, query: String, matchCase: Boolean): Int {
        if (query.isEmpty()) return 0
        var count = 0
        var from = 0
        while (from <= text.length - query.length) {
            val index = text.indexOf(query, from, ignoreCase = !matchCase)
            if (index < 0) break
            count++
            from = index + query.length.coerceAtLeast(1)
        }
        return count
    }

    fun findNext(text: String, query: String, from: Int, matchCase: Boolean): IntRange? {
        if (query.isEmpty()) return null
        val start = from.coerceIn(0, text.length)
        var index = text.indexOf(query, start, ignoreCase = !matchCase)
        if (index < 0 && start > 0) {
            index = text.indexOf(query, 0, ignoreCase = !matchCase)
            if (index >= start) index = -1
        }
        if (index < 0) return null
        return index until (index + query.length)
    }

    fun findPrevious(text: String, query: String, before: Int, matchCase: Boolean): IntRange? {
        if (query.isEmpty() || text.isEmpty()) return null
        val start = (before - 1).coerceAtMost(text.length - 1)
        var index = text.lastIndexOf(query, start, ignoreCase = !matchCase)
        if (index < 0) index = text.lastIndexOf(query, text.length - 1, ignoreCase = !matchCase)
        if (index < 0) return null
        return index until (index + query.length)
    }

    fun replaceAll(text: String, query: String, replacement: String, matchCase: Boolean): Pair<String, Int> {
        if (query.isEmpty()) return text to 0
        val builder = StringBuilder()
        var from = 0
        var count = 0
        while (from <= text.length) {
            val index = text.indexOf(query, from, ignoreCase = !matchCase)
            if (index < 0) {
                builder.append(text, from, text.length)
                break
            }
            builder.append(text, from, index)
            builder.append(replacement)
            from = index + query.length
            count++
        }
        return builder.toString() to count
    }

    fun replaceNext(
        text: String,
        query: String,
        replacement: String,
        from: Int,
        matchCase: Boolean
    ): ReplaceResult? {
        val range = findNext(text, query, from, matchCase) ?: return null
        val newText = text.replaceRange(range.first, range.last + 1, replacement)
        return ReplaceResult(newText, range.first + replacement.length, range)
    }

    fun toggleLineComment(text: String, selectionStart: Int, selectionEnd: Int, comment: String?): EditResult {
        if (comment.isNullOrEmpty()) return EditResult(text, selectionStart, selectionEnd, changed = false)
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val lineStart = lineStart(text, start)
        val blockEnd = blockEndIncludingLine(text, start, end)
        val block = text.substring(lineStart, blockEnd)
        val lines = block.split("\n")
        val nonBlank = lines.filter { it.isNotBlank() }
        if (nonBlank.isEmpty()) return EditResult(text, selectionStart, selectionEnd, changed = false)
        val allCommented = nonBlank.all { it.trimStart().startsWith(comment) }
        val newLines = lines.map { line ->
            if (line.isBlank()) {
                line
            } else {
                val indent = line.takeWhile { it == ' ' || it == '\t' }
                val rest = line.substring(indent.length)
                if (allCommented) {
                    val afterComment = rest.removePrefix(comment).removePrefix(" ")
                    indent + afterComment
                } else {
                    "${indent}$comment $rest"
                }
            }
        }
        val newBlock = newLines.joinToString("\n")
        val newText = text.replaceRange(lineStart, blockEnd, newBlock)
        return EditResult(newText, lineStart, lineStart + newBlock.length)
    }

    fun duplicateLines(text: String, selectionStart: Int, selectionEnd: Int): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val lineStart = lineStart(text, start)
        val blockEnd = blockEndIncludingLine(text, start, end)
        val block = text.substring(lineStart, blockEnd)
        val insertion = "\n$block"
        val newText = text.substring(0, blockEnd) + insertion + text.substring(blockEnd)
        val delta = insertion.length
        return EditResult(newText, start + delta, end + delta)
    }

    fun applyTyping(
        oldText: String,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        language: LanguageId,
        tabSize: Int,
        autoCloseBrackets: Boolean
    ): EditResult {
        val start = selectionStart.coerceIn(0, newText.length)
        val end = selectionEnd.coerceIn(start, newText.length)
        val raw = EditResult(newText, start, end, changed = newText != oldText)
        if (start != end || newText.length != oldText.length + 1) return raw

        val insertedAt = start - 1
        if (insertedAt < 0 || insertedAt >= newText.length) return raw
        if (!newText.regionMatches(0, oldText, 0, insertedAt)) return raw
        if (!newText.regionMatches(insertedAt + 1, oldText, insertedAt, oldText.length - insertedAt)) return raw

        val inserted = newText[insertedAt]
        val next = oldText.getOrNull(insertedAt)
        val pairs = mapOf('(' to ')', '[' to ']', '{' to '}', '"' to '"', '\'' to '\'', '`' to '`')

        if (next == inserted && inserted in ")]}\"'`") {
            return EditResult(oldText, insertedAt + 1, insertedAt + 1, changed = false)
        }

        if (autoCloseBrackets) {
            val closing = pairs[inserted]
            val allowPair = next == null || next.isWhitespace() || next in ")]},;:"
            if (closing != null && allowPair) {
                val paired = newText.substring(0, insertedAt + 1) + closing + newText.substring(insertedAt + 1)
                return EditResult(paired, insertedAt + 1, insertedAt + 1, changed = true)
            }
        }

        if (inserted == '\n' && language != LanguageId.MARKDOWN) {
            val indent = lineIndentAt(oldText, insertedAt)
            val previous = oldText.getOrNull(insertedAt - 1)
            val extra = if (previous != null && previous in "{[(:" ) " ".repeat(tabSize.coerceAtLeast(1)) else ""
            if (indent.isNotEmpty() || extra.isNotEmpty()) {
                val updated = newText.substring(0, insertedAt + 1) + indent + extra + newText.substring(insertedAt + 1)
                val cursor = insertedAt + 1 + indent.length + extra.length
                return EditResult(updated, cursor, cursor, changed = true)
            }
        }
        return raw
    }

    fun indentLines(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        unit: String,
        add: Boolean
    ): EditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(start, text.length)
        val lineStart = lineStart(text, start)
        val blockEnd = blockEndIncludingLine(text, start, end)
        val block = text.substring(lineStart, blockEnd)
        val lines = block.split("\n")
        val newLines = lines.map { line ->
            if (line.isBlank()) {
                line
            } else if (add) {
                unit + line
            } else {
                var remove = 0
                if (line.startsWith("\t")) {
                    remove = 1
                } else {
                    while (remove < unit.length && remove < line.length && line[remove] == ' ') remove++
                }
                line.substring(remove)
            }
        }
        val newBlock = newLines.joinToString("\n")
        return EditResult(
            text = text.replaceRange(lineStart, blockEnd, newBlock),
            selectionStart = lineStart,
            selectionEnd = lineStart + newBlock.length,
            changed = newBlock != block
        )
    }

    fun lineIndentAt(text: String, offset: Int): String {
        val safe = offset.coerceIn(0, text.length)
        val start = lineStart(text, safe)
        var i = start
        while (i < text.length && (text[i] == ' ' || text[i] == '\t')) i++
        return text.substring(start, i)
    }

    private fun lineStart(text: String, index: Int): Int {
        if (index <= 0) return 0
        val newline = text.lastIndexOf('\n', index - 1)
        return if (newline < 0) 0 else newline + 1
    }

    private fun blockEndIncludingLine(text: String, start: Int, end: Int): Int {
        val effectiveEnd = if (end > start && text.getOrNull(end - 1) == '\n') end - 1 else end
        val newline = text.indexOf('\n', effectiveEnd.coerceIn(0, text.length))
        return if (newline < 0) text.length else newline
    }
}
