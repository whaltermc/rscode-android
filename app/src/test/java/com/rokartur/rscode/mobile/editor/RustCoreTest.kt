package com.rokartur.rscode.mobile.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * These tests fail when the native Rust library is missing, so the JVM test run
 * proves that the real Rust core is loaded and used through JNI.
 */
class RustCoreTest {

    @Test
    fun nativeLibraryLoadsAndReportsVersion() {
        assertTrue(
            "librscode_core.so must load for JVM tests; error=${RustCore.loadError}; " +
                "java.library.path=${System.getProperty("java.library.path")}",
            RustCore.available
        )
        val version = RustCore.versionName
        assertNotNull(version)
        assertTrue(version!!.startsWith("rscode-core "))
    }

    @Test
    fun nativeTokenizerAndEngineRunThroughJni() {
        val tokens = RustCore.tokenize("fn main() { let x = 42; }", LanguageId.RUST)
        assertNotNull(tokens)
        assertTrue(tokens!!.any { it.type == TokenType.KEYWORD })
        assertTrue(tokens.any { it.type == TokenType.FUNCTION })
        assertTrue(tokens.any { it.type == TokenType.NUMBER })

        val typed = RustCore.applyTyping("", "(", 1, 1, LanguageId.RUST, 4, autoCloseBrackets = true)
        assertNotNull(typed)
        assertEquals("()", typed!!.text)
        assertEquals(1, typed.selectionStart)

        val replaced = RustCore.replaceAll("fn a() { a(); }", "a", "b", matchCase = true)
        assertNotNull(replaced)
        assertEquals("fn b() { b(); }", replaced!!.first)
        assertEquals(2, replaced.second)
    }
}
