package com.rokartur.rscode.mobile.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorEngineTest {

    @Test
    fun findNext_wrapsToTheStart() {
        val text = "alpha beta alpha"
        val from = 12
        val range = EditorEngine.findNext(text, "alpha", from, matchCase = true)
        assertNotNull(range)
        assertEquals(0, range!!.first)
        assertEquals(4, range.last)
    }

    @Test
    fun findNext_respectsMatchCase() {
        val text = "Todo todo TODO"
        val first = EditorEngine.findNext(text, "todo", 0, matchCase = false)
        assertEquals(0, first!!.first)
        val exact = EditorEngine.findNext(text, "todo", 5, matchCase = true)
        assertEquals(5, exact!!.first)
        val upper = EditorEngine.findNext(text, "todo", 0, matchCase = true)
        assertEquals(5, upper!!.first)
        val fromUpper = EditorEngine.findNext(text, "todo", 6, matchCase = true)
        assertEquals(5, fromUpper!!.first)
    }

    @Test
    fun findPrevious_movesBackwardsAndWraps() {
        val text = "one two one two"
        val range = EditorEngine.findPrevious(text, "one", 4, matchCase = true)
        assertEquals(0, range!!.first)
        val wrapped = EditorEngine.findPrevious(text, "one", 0, matchCase = true)
        assertEquals(8, wrapped!!.first)
        assertNull(EditorEngine.findPrevious("", "one", 0, matchCase = true))
    }

    @Test
    fun replaceAll_replacesEveryLiteralMatch() {
        val (result, count) = EditorEngine.replaceAll("a-b-a-A", "a", "xy", matchCase = true)
        assertEquals(2, count)
        assertEquals("xy-b-xy-A", result)
        val (noMatch, none) = EditorEngine.replaceAll("abc", "z", "x", matchCase = true)
        assertEquals(0, none)
        assertEquals("abc", noMatch)
        val (insensitive, many) = EditorEngine.replaceAll("a-b-a-A", "a", "xy", matchCase = false)
        assertEquals(3, many)
        assertEquals("xy-b-xy-xy", insensitive)
    }

    @Test
    fun replaceNext_replacesFirstMatchAfterCursor() {
        val result = EditorEngine.replaceNext("foo bar foo", "foo", "baz", 5, matchCase = true)
        assertNotNull(result)
        assertEquals("foo bar baz", result!!.text)
        assertEquals(11, result.cursor)
        assertNull(EditorEngine.replaceNext("foo", "zzz", "x", 0, matchCase = true))
    }

    @Test
    fun toggleLineComment_addsAndRemovesCommentPrefixes() {
        val text = "fun main() {\n    println(1)\n}\n"
        val added = EditorEngine.toggleLineComment(text, 0, text.length, "//")
        assertTrue(added.changed)
        assertEquals("// fun main() {\n    // println(1)\n// }\n", added.text)

        val removed = EditorEngine.toggleLineComment(added.text, 0, added.text.length, "//")
        assertEquals(text, removed.text)
        assertFalse(EditorEngine.toggleLineComment(text, 0, 3, null).changed)
    }

    @Test
    fun toggleLineComment_handlesIndentedLines() {
        val text = "alpha\n    beta\n"
        val added = EditorEngine.toggleLineComment(text, 0, text.length, "#")
        assertEquals("# alpha\n    # beta\n", added.text)
        val removed = EditorEngine.toggleLineComment(added.text, 0, added.text.length, "#")
        assertEquals(text, removed.text)
    }

    @Test
    fun duplicateLines_copiesWholeLineAndMovesSelection() {
        val text = "one\ntwo\nthree"
        val result = EditorEngine.duplicateLines(text, 4, 5)
        assertEquals("one\ntwo\ntwo\nthree", result.text)
        assertEquals(8, result.selectionStart)
        assertEquals(9, result.selectionEnd)

        val atEnd = EditorEngine.duplicateLines("last", 0, 0)
        assertEquals("last\nlast", atEnd.text)
    }

    @Test
    fun applyTyping_autoClosesOpeningBracketsAndQuotes() {
        val paren = EditorEngine.applyTyping("", "(", 1, 1, LanguageId.KOTLIN, 4, autoCloseBrackets = true)
        assertEquals("()", paren.text)
        assertEquals(1, paren.selectionStart)
        assertEquals(1, paren.selectionEnd)

        val quote = EditorEngine.applyTyping("val name = ", "val name = \"", 12, 12, LanguageId.KOTLIN, 4, true)
        assertEquals("val name = \"\"", quote.text)
        assertEquals(12, quote.selectionStart)

        val disabled = EditorEngine.applyTyping("", "(", 1, 1, LanguageId.KOTLIN, 4, autoCloseBrackets = false)
        assertEquals("(", disabled.text)
        assertEquals(1, disabled.selectionStart)
    }

    @Test
    fun applyTyping_skipsAnExistingClosingBracket() {
        // Cursor sits between the brackets. Typing ')' should move past it, not add a third bracket.
        val result = EditorEngine.applyTyping("()", "())", 2, 2, LanguageId.KOTLIN, 4, autoCloseBrackets = true)
        assertEquals("()", result.text)
        assertEquals(2, result.selectionStart)
        assertEquals(2, result.selectionEnd)
        assertFalse(result.changed)
    }

    @Test
    fun applyTyping_keepsIndentOnNewLineInsideABlock() {
        val old = "fun main() {"
        val result = EditorEngine.applyTyping(old, old + "\n", old.length + 1, old.length + 1, LanguageId.KOTLIN, 4, true)
        assertEquals("fun main() {\n    ", result.text)
        assertEquals(result.text.length, result.selectionStart)

        val nested = "    if (ready) {"
        val nestedResult = EditorEngine.applyTyping(nested, nested + "\n", nested.length + 1, nested.length + 1, LanguageId.KOTLIN, 2, true)
        assertEquals("    if (ready) {\n      ", nestedResult.text)
    }

    @Test
    fun applyTyping_doesNotAddIndentAfterPlainText() {
        val old = "plain line"
        val result = EditorEngine.applyTyping(old, old + "\n", old.length + 1, old.length + 1, LanguageId.KOTLIN, 4, true)
        assertEquals(old + "\n", result.text)
        assertEquals(old.length + 1, result.selectionStart)
    }

    @Test
    fun indentLines_addsAndRemovesOneUnit() {
        val text = "a\n  b\nc"
        val added = EditorEngine.indentLines(text, 0, text.length, "    ", add = true)
        assertEquals("    a\n      b\n    c", added.text)
        val removed = EditorEngine.indentLines(added.text, added.selectionStart, added.selectionEnd, "    ", add = false)
        assertEquals(text, removed.text)
    }

    @Test
    fun lineIndentAt_readsLeadingWhitespaceOfTheLine() {
        val text = "root\n\t  nested"
        assertEquals("", EditorEngine.lineIndentAt(text, 2))
        assertEquals("\t  ", EditorEngine.lineIndentAt(text, 8))
        assertEquals("\t  ", EditorEngine.lineIndentAt(text, text.length))
    }
}
