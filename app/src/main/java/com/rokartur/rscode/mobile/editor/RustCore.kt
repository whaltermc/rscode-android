package com.rokartur.rscode.mobile.editor

/**
 * JNI bridge to the native Rust core (`librscode_core.so`, crate `rust/rscode-core`).
 *
 * The library contains the editing engine (find, replace, comments, duplicate lines,
 * indentation, smart typing) and the syntax tokenizer for 14 languages.
 * If the native library cannot be loaded, callers fall back to the Kotlin code.
 */
object RustCore {

    private val loadFailure: Throwable? = runCatching { System.loadLibrary("rscode_core") }.exceptionOrNull()

    val available: Boolean = loadFailure == null

    /** Reason why the native library is not available, or null when it loaded. */
    val loadError: String? = loadFailure?.let { "${it.javaClass.simpleName}: ${it.message}" }

    /** Version string reported by the native library, or null when it is not loaded. */
    val versionName: String? = if (available) runCatching { nativeVersion() }.getOrNull() else null

    external fun nativeVersion(): String

    external fun nativeTokenize(text: String, language: String): IntArray?

    external fun nativeCountMatches(text: String, query: String, matchCase: Boolean): Int

    external fun nativeFindFrom(text: String, query: String, from: Int, matchCase: Boolean): IntArray?

    external fun nativeFindPrevious(text: String, query: String, before: Int, matchCase: Boolean): IntArray?

    external fun nativeReplaceAll(
        text: String,
        query: String,
        replacement: String,
        matchCase: Boolean
    ): Array<String>

    external fun nativeReplaceNext(
        text: String,
        query: String,
        replacement: String,
        from: Int,
        matchCase: Boolean
    ): Array<String>?

    external fun nativeToggleLineComment(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        comment: String?
    ): Array<String>

    external fun nativeDuplicateLines(text: String, selectionStart: Int, selectionEnd: Int): Array<String>

    external fun nativeIndentLines(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        unit: String,
        add: Boolean
    ): Array<String>

    external fun nativeApplyTyping(
        oldText: String,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        language: String,
        tabSize: Int,
        autoCloseBrackets: Boolean
    ): Array<String>

    external fun nativeLineIndentAt(text: String, offset: Int): String

    // ------------------------------------------------------------------
    // Kotlin-friendly wrappers
    // ------------------------------------------------------------------

    /** Returns tokens from the Rust tokenizer, or null when the native library is not loaded. */
    fun tokenize(text: String, language: LanguageId): List<SyntaxToken>? {
        if (!available) return null
        val flat = runCatching { nativeTokenize(text, language.name) }.getOrNull() ?: return emptyList()
        val count = flat.size / 3
        val types = TokenType.entries
        val tokens = ArrayList<SyntaxToken>(count)
        for (index in 0 until count) {
            val base = index * 3
            val type = types.getOrNull(flat[base + 2]) ?: continue
            val start = flat[base]
            val end = flat[base + 1]
            if (end > start) tokens.add(SyntaxToken(start, end, type))
        }
        return tokens
    }

    fun findFrom(text: String, query: String, from: Int, matchCase: Boolean): IntRange? {
        if (!available || query.isEmpty()) return null
        val pair = runCatching { nativeFindFrom(text, query, from, matchCase) }.getOrNull() ?: return null
        if (pair.size < 2 || pair[1] <= pair[0]) return null
        return pair[0] until pair[1]
    }

    fun findPrevious(text: String, query: String, before: Int, matchCase: Boolean): IntRange? {
        if (!available || query.isEmpty() || text.isEmpty()) return null
        val pair = runCatching { nativeFindPrevious(text, query, before, matchCase) }.getOrNull() ?: return null
        if (pair.size < 2 || pair[1] <= pair[0]) return null
        return pair[0] until pair[1]
    }

    fun countMatches(text: String, query: String, matchCase: Boolean): Int {
        if (!available || query.isEmpty()) return 0
        return runCatching { nativeCountMatches(text, query, matchCase) }.getOrDefault(0)
    }

    fun replaceAll(text: String, query: String, replacement: String, matchCase: Boolean): Pair<String, Int>? {
        if (!available || query.isEmpty()) return null
        val values = runCatching { nativeReplaceAll(text, query, replacement, matchCase) }.getOrNull()
            ?: return null
        if (values.size < 2) return null
        return values[0] to (values[1].toIntOrNull() ?: 0)
    }

    fun replaceNext(
        text: String,
        query: String,
        replacement: String,
        from: Int,
        matchCase: Boolean
    ): ReplaceResult? {
        if (!available || query.isEmpty()) return null
        val values = runCatching { nativeReplaceNext(text, query, replacement, from, matchCase) }.getOrNull()
            ?: return null
        if (values.size < 4) return null
        val cursor = values[1].toIntOrNull() ?: return null
        val start = values[2].toIntOrNull() ?: return null
        val end = values[3].toIntOrNull() ?: return null
        if (end <= start) return null
        return ReplaceResult(values[0], cursor, start until end)
    }

    fun toggleLineComment(text: String, selectionStart: Int, selectionEnd: Int, comment: String?): EditResult? {
        if (!available) return null
        val values = runCatching {
            nativeToggleLineComment(text, selectionStart, selectionEnd, comment)
        }.getOrNull() ?: return null
        return values.toEditResultOrNull()
    }

    fun duplicateLines(text: String, selectionStart: Int, selectionEnd: Int): EditResult? {
        if (!available) return null
        val values = runCatching { nativeDuplicateLines(text, selectionStart, selectionEnd) }.getOrNull()
            ?: return null
        return values.toEditResultOrNull()
    }

    fun indentLines(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        unit: String,
        add: Boolean
    ): EditResult? {
        if (!available) return null
        val values = runCatching {
            nativeIndentLines(text, selectionStart, selectionEnd, unit, add)
        }.getOrNull() ?: return null
        return values.toEditResultOrNull()
    }

    fun applyTyping(
        oldText: String,
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        language: LanguageId,
        tabSize: Int,
        autoCloseBrackets: Boolean
    ): EditResult? {
        if (!available) return null
        val values = runCatching {
            nativeApplyTyping(
                oldText, newText, selectionStart, selectionEnd,
                language.name, tabSize, autoCloseBrackets
            )
        }.getOrNull() ?: return null
        return values.toEditResultOrNull()
    }

    fun lineIndentAt(text: String, offset: Int): String? {
        if (!available) return null
        return runCatching { nativeLineIndentAt(text, offset) }.getOrNull()
    }

    private fun Array<String>.toEditResultOrNull(): EditResult? {
        if (size < 4) return null
        val start = this[1].toIntOrNull() ?: return null
        val end = this[2].toIntOrNull() ?: return null
        return EditResult(this[0], start, end, changed = this[3] == "1")
    }
}
