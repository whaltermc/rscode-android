package com.rokartur.rscode.mobile.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxTokenizerTest {

    @Test
    fun languageDetection_usesFileExtensionsAndSpecialNames() {
        assertEquals(LanguageId.KOTLIN, LanguageId.fromFileName("Main.kt"))
        assertEquals(LanguageId.RUST, LanguageId.fromFileName("main.rs"))
        assertEquals(LanguageId.TYPESCRIPT, LanguageId.fromFileName("app.tsx"))
        assertEquals(LanguageId.MARKDOWN, LanguageId.fromFileName("README.md"))
        assertEquals(LanguageId.SHELL, LanguageId.fromFileName("Dockerfile"))
        assertEquals(LanguageId.TOML, LanguageId.fromFileName("Cargo.toml"))
        assertEquals(LanguageId.PLAIN_TEXT, LanguageId.fromFileName("notes.unknown"))
    }

    @Test
    fun kotlinTokens_coverKeywordsStringsCommentsAndNumbers() {
        val text = """
            // greet
            fun main() {
                val name = "RSCode"
                println(name + 42)
            }
        """.trimIndent()
        val tokens = SyntaxTokenizer.tokenize(text, LanguageId.KOTLIN)
        val types = tokens.map { it.type }

        assertTrue(types.contains(TokenType.COMMENT))
        assertTrue(types.contains(TokenType.KEYWORD))
        assertTrue(types.contains(TokenType.STRING))
        assertTrue(types.contains(TokenType.NUMBER))
        assertTrue(types.contains(TokenType.FUNCTION))

        val stringToken = tokens.first { it.type == TokenType.STRING }
        assertEquals("\"RSCode\"", text.substring(stringToken.start, stringToken.end))
        val commentToken = tokens.first { it.type == TokenType.COMMENT }
        assertEquals("// greet", text.substring(commentToken.start, commentToken.end))
    }

    @Test
    fun tokens_areOrderedAndDoNotOverlap() {
        val text = """
            fn main() {
                let message = "hello // not a comment";
                /* block */
                println!("{}", 12);
            }
        """.trimIndent()
        for (language in listOf(LanguageId.RUST, LanguageId.KOTLIN, LanguageId.JAVASCRIPT, LanguageId.PYTHON)) {
            val tokens = SyntaxTokenizer.tokenize(text, language)
            var previousEnd = 0
            for (token in tokens) {
                assertTrue("start before previous end in $language", token.start >= previousEnd)
                assertTrue("empty token in $language", token.end > token.start)
                assertTrue("token past end in $language", token.end <= text.length)
                previousEnd = token.end
            }
        }
    }

    @Test
    fun rustTokenizer_handlesLineAndBlockComments() {
        val text = "/* top */\nlet x = 1; // tail"
        val tokens = SyntaxTokenizer.tokenize(text, LanguageId.RUST)
        val comments = tokens.filter { it.type == TokenType.COMMENT }
        assertEquals(2, comments.size)
        assertEquals("/* top */", text.substring(comments[0].start, comments[0].end))
        assertEquals("// tail", text.substring(comments[1].start, comments[1].end))
    }

    @Test
    fun jsonTokenizer_marksPropertyNames() {
        val text = """{"name": "RSCode", "count": 2, "ok": true}"""
        val tokens = SyntaxTokenizer.tokenize(text, LanguageId.JSON)
        val properties = tokens.filter { it.type == TokenType.PROPERTY }
        assertEquals(3, properties.size)
        assertEquals("\"name\"", text.substring(properties[0].start, properties[0].end))
        assertTrue(tokens.any { it.type == TokenType.KEYWORD && text.substring(it.start, it.end) == "true" })
    }

    @Test
    fun markdownTokenizer_marksHeadingsAndCode() {
        val text = "# Title\n\nSome **bold** and `code`.\n"
        val tokens = SyntaxTokenizer.tokenize(text, LanguageId.MARKDOWN)
        assertTrue(tokens.any { it.type == TokenType.HEADING })
        assertTrue(tokens.any { it.type == TokenType.KEYWORD })
        assertTrue(tokens.any { it.type == TokenType.CODE })
    }

    @Test
    fun htmlAndCss_haveLanguageSpecificTokens() {
        val html = "<div class=\"card\">Hello</div>"
        val htmlTokens = SyntaxTokenizer.tokenize(html, LanguageId.HTML)
        assertTrue(htmlTokens.any { it.type == TokenType.TAG })
        assertTrue(htmlTokens.any { it.type == TokenType.ATTRIBUTE })
        assertTrue(htmlTokens.any { it.type == TokenType.STRING })

        val css = ".card { color: #f3632f; padding: 12px; }"
        val cssTokens = SyntaxTokenizer.tokenize(css, LanguageId.CSS)
        assertTrue(cssTokens.any { it.type == TokenType.PROPERTY })
        assertTrue(cssTokens.any { it.type == TokenType.NUMBER })
    }

    @Test
    fun plainText_producesNoTokens() {
        assertTrue(SyntaxTokenizer.tokenize("hello world", LanguageId.PLAIN_TEXT).isEmpty())
        assertFalse(SyntaxTokenizer.tokenize("fun x() = 1", LanguageId.KOTLIN).isEmpty())
    }
}
