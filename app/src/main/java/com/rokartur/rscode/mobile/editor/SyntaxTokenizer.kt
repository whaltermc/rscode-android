package com.rokartur.rscode.mobile.editor

import java.util.concurrent.ConcurrentHashMap

enum class TokenType {
    COMMENT, KEYWORD, STRING, NUMBER, ANNOTATION, TYPE, FUNCTION,
    TAG, ATTRIBUTE, PROPERTY, HEADING, LINK, CODE, VARIABLE, PUNCTUATION
}

data class SyntaxToken(val start: Int, val end: Int, val type: TokenType)

/**
 * A small, dependency-free tokenizer. It is not a parser: it styles comments,
 * strings, keywords, numbers and a few language-specific constructs. The
 * editor stays fast on mobile files and works fully offline.
 */
object SyntaxTokenizer {

    private data class Rule(val regex: Regex, val type: TokenType)

    private val cache = ConcurrentHashMap<LanguageId, List<Rule>>()

    private val keywords: Map<LanguageId, Set<String>> = mapOf(
        LanguageId.KOTLIN to words(
            "package import class interface object fun val var if else when for while do return break continue try catch finally throw is in as by constructor init this super null true false sealed data enum open override private public protected internal abstract companion suspend inline lateinit const typealias where out vararg get set"
        ),
        LanguageId.RUST to words(
            "as async await break const continue crate dyn else enum extern false fn for if impl in let loop match mod move mut pub ref return self Self static struct super trait true type unsafe use where while"
        ),
        LanguageId.JAVASCRIPT to words(
            "async await break case catch class const continue debugger default delete do else export extends false finally for from function if import in instanceof let new null of return static super switch this throw true try typeof undefined var void while with yield"
        ),
        LanguageId.TYPESCRIPT to words(
            "async await break case catch class const continue debugger default delete do else export extends false finally for from function if import in instanceof let new null of return static super switch this throw true try typeof undefined var void while with yield as interface type enum implements private public protected readonly declare namespace abstract keyof infer number string boolean any unknown never"
        ),
        LanguageId.PYTHON to words(
            "and as assert async await break class continue def del elif else except False finally for from global if import in is lambda None nonlocal not or pass raise return True try while with yield self"
        ),
        LanguageId.SHELL to words(
            "if then else elif fi for while until do done case esac function in select time coproc echo export local readonly source alias unset return exit"
        ),
        LanguageId.JSON to words("true false null"),
        LanguageId.TOML to words("true false"),
        LanguageId.YAML to words("true false null yes no on off"),
        LanguageId.JAVA to words(
            "abstract assert boolean break byte case catch char class const continue default do double else enum extends final finally float for goto if implements import instanceof int interface long native new package private protected public return short static strictfp super switch synchronized this throw throws transient try void volatile while true false null var record sealed permits"
        ),
        LanguageId.C to words(
            "auto bool break case catch char class const constexpr continue default delete do double else enum explicit extern false float for friend if inline int long namespace new nullptr operator private protected public return short signed sizeof static struct switch template this throw true try typedef typename union unsigned using virtual void volatile while fn let mut impl trait pub use mod match"
        )
    )

    fun tokenize(text: String, language: LanguageId): List<SyntaxToken> {
        if (text.isEmpty() || language == LanguageId.PLAIN_TEXT) return emptyList()
        // Prefer the native Rust tokenizer. Returns null only when the .so is not loaded.
        RustCore.tokenize(text, language)?.let { return it }
        val rules = cache.getOrPut(language) { rulesFor(language) }
        if (rules.isEmpty()) return emptyList()

        val tokens = ArrayList<SyntaxToken>()
        var position = 0
        val length = text.length
        while (position < length) {
            var bestStart = length
            var bestEnd = -1
            var bestType: TokenType? = null
            for (rule in rules) {
                val match = rule.regex.find(text, position) ?: continue
                val start = match.range.first
                if (start < position) continue
                if (start < bestStart) {
                    bestStart = start
                    bestEnd = match.range.last + 1
                    bestType = rule.type
                    if (bestStart == position) break
                }
            }
            val type = bestType ?: break
            if (bestEnd > bestStart) {
                tokens.add(SyntaxToken(bestStart, bestEnd, type))
                position = bestEnd
            } else {
                position = bestStart + 1
            }
        }
        return tokens
    }

    private fun rulesFor(language: LanguageId): List<Rule> = when (language) {
        LanguageId.HTML -> htmlRules()
        LanguageId.CSS -> cssRules()
        LanguageId.MARKDOWN -> markdownRules()
        else -> genericRules(language)
    }

    private fun genericRules(language: LanguageId): List<Rule> {
        val rules = ArrayList<Rule>()
        if (language == LanguageId.JSON) {
            rules += Rule(Regex("\"(?:\\\\.|[^\"\\\\\\n])*\"(?=\\s*:)"), TokenType.PROPERTY)
            rules += Rule(Regex("\"(?:\\\\.|[^\"\\\\\\n])*\""), TokenType.STRING)
        }
        if (language.blockComment) {
            rules += Rule(Regex("/\\*[\\s\\S]*?\\*/"), TokenType.COMMENT)
        }
        language.lineComment?.let { marker ->
            rules += Rule(Regex(Regex.escape(marker) + "[^\\n]*"), TokenType.COMMENT)
        }
        if (language != LanguageId.JSON) {
            if (language == LanguageId.KOTLIN || language == LanguageId.PYTHON) {
                rules += Rule(Regex("\"\"\"[\\s\\S]*?\"\"\"|'''[\\s\\S]*?'''"), TokenType.STRING)
            }
            val strings = StringBuilder("\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'")
            if (language == LanguageId.JAVASCRIPT || language == LanguageId.TYPESCRIPT) {
                strings.append("|`(?:\\\\.|[^`\\\\])*`")
            }
            rules += Rule(Regex(strings.toString()), TokenType.STRING)
            if (language == LanguageId.SHELL) {
                rules += Rule(Regex("\\$\\{?[A-Za-z_][A-Za-z0-9_]*\\}?"), TokenType.VARIABLE)
            }
            if (language == LanguageId.KOTLIN || language == LanguageId.PYTHON || language == LanguageId.JAVA) {
                rules += Rule(Regex("@[A-Za-z_][A-Za-z0-9_.]*"), TokenType.ANNOTATION)
            }
            if (language == LanguageId.KOTLIN) {
                rules += Rule(Regex("\\b[A-Z][A-Za-z0-9_]*(?=\\s*\\()"), TokenType.FUNCTION)
            }
        }
        keywords[language]?.takeIf { it.isNotEmpty() }?.let { words ->
            val keywordPattern = words.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }
            rules += Rule(Regex("\\b(?:$keywordPattern)\\b"), TokenType.KEYWORD)
        }
        rules += Rule(
            Regex("\\b(?:0[xX][0-9a-fA-F_]+|0[bB][01_]+|\\d[\\d_]*(?:\\.\\d[\\d_]*)?(?:[eE][+-]?\\d+)?[fFlLuU]*)\\b"),
            TokenType.NUMBER
        )
        if (language != LanguageId.JSON) {
            rules += Rule(Regex("\\b[A-Za-z_][A-Za-z0-9_]*(?=\\s*\\()"), TokenType.FUNCTION)
            if (language != LanguageId.KOTLIN) {
                rules += Rule(Regex("\\b[A-Z][A-Za-z0-9_]*\\b"), TokenType.TYPE)
            }
        }
        return rules
    }

    private fun htmlRules(): List<Rule> = listOf(
        Rule(Regex("<!--[\\s\\S]*?-->"), TokenType.COMMENT),
        Rule(Regex("<!DOCTYPE[^>]*>", RegexOption.IGNORE_CASE), TokenType.KEYWORD),
        Rule(Regex("</?[A-Za-z][\\w:.-]*"), TokenType.TAG),
        Rule(Regex("[A-Za-z_:][\\w:.-]*(?=\\s*=)"), TokenType.ATTRIBUTE),
        Rule(Regex("\"[^\"]*\"|'[^']*'"), TokenType.STRING)
    )

    private fun cssRules(): List<Rule> = listOf(
        Rule(Regex("/\\*[\\s\\S]*?\\*/"), TokenType.COMMENT),
        Rule(Regex("\"[^\"\\n]*\"|'[^'\\n]*'"), TokenType.STRING),
        Rule(Regex("@[A-Za-z-]+"), TokenType.KEYWORD),
        Rule(Regex("#[0-9a-fA-F]{3,8}\\b"), TokenType.NUMBER),
        Rule(
            Regex("\\b-?\\d+(?:\\.\\d+)?(?:px|em|rem|%|vh|vw|vmin|vmax|s|ms|deg|fr|ch|ex)?\\b"),
            TokenType.NUMBER
        ),
        Rule(Regex("!important\\b"), TokenType.KEYWORD),
        Rule(Regex("-{0,2}[A-Za-z][A-Za-z-]*(?=\\s*:)"), TokenType.PROPERTY),
        Rule(Regex("[.#][A-Za-z_][\\w-]*"), TokenType.TAG)
    )

    private fun markdownRules(): List<Rule> = listOf(
        Rule(Regex("```[\\s\\S]*?```"), TokenType.CODE),
        Rule(Regex("(?m)^#{1,6}[^\\n]*"), TokenType.HEADING),
        Rule(Regex("(?m)^>.*$"), TokenType.COMMENT),
        Rule(Regex("\\[\\s*[^\\]\\n]+\\s*]\\([^)\\n]+\\)"), TokenType.LINK),
        Rule(Regex("\\*\\*[^*\\n]+\\*\\*|__[^_\\n]+__"), TokenType.KEYWORD),
        Rule(Regex("`[^`\\n]+`"), TokenType.CODE),
        Rule(Regex("(?m)^\\s*(?:[-*+]|\\d+\\.)\\s"), TokenType.PUNCTUATION)
    )

    private fun words(value: String): Set<String> =
        value.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
}
