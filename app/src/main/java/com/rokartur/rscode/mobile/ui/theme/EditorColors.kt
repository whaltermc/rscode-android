package com.rokartur.rscode.mobile.ui.theme

import androidx.compose.ui.graphics.Color
import com.rokartur.rscode.mobile.editor.TokenType

data class EditorPalette(
    val background: Color,
    val gutter: Color,
    val currentLineNumber: Color,
    val cursor: Color,
    val plain: Color,
    val comment: Color,
    val keyword: Color,
    val string: Color,
    val number: Color,
    val annotation: Color,
    val type: Color,
    val function: Color,
    val tag: Color,
    val attribute: Color,
    val property: Color,
    val heading: Color,
    val link: Color,
    val code: Color,
    val variable: Color,
    val punctuation: Color
) {
    fun colorFor(tokenType: TokenType): Color = when (tokenType) {
        TokenType.COMMENT -> comment
        TokenType.KEYWORD -> keyword
        TokenType.STRING -> string
        TokenType.NUMBER -> number
        TokenType.ANNOTATION -> annotation
        TokenType.TYPE -> this.type
        TokenType.FUNCTION -> function
        TokenType.TAG -> tag
        TokenType.ATTRIBUTE -> attribute
        TokenType.PROPERTY -> property
        TokenType.HEADING -> heading
        TokenType.LINK -> link
        TokenType.CODE -> code
        TokenType.VARIABLE -> variable
        TokenType.PUNCTUATION -> punctuation
        else -> plain
    }
}

private val LightEditorPalette = EditorPalette(
    background = Color(0xFFFFFDFC),
    gutter = Color(0xFF9C8C85),
    currentLineNumber = Color(0xFFB8400D),
    cursor = Color(0xFFB8400D),
    plain = Color(0xFF251D1A),
    comment = Color(0xFF8B7B74),
    keyword = Color(0xFFB33B0B),
    string = Color(0xFF1E7A46),
    number = Color(0xFF8A4B9C),
    annotation = Color(0xFFA2600A),
    type = Color(0xFF2866A8),
    function = Color(0xFF6A3EA1),
    tag = Color(0xFFB33B0B),
    attribute = Color(0xFF8A5A00),
    property = Color(0xFF2B5F9E),
    heading = Color(0xFFB33B0B),
    link = Color(0xFF1B6BB0),
    code = Color(0xFF1E7A46),
    variable = Color(0xFF8A4B9C),
    punctuation = Color(0xFF6B5A54)
)

private val DarkEditorPalette = EditorPalette(
    background = Color(0xFF120E0D),
    gutter = Color(0xFF72645E),
    currentLineNumber = Color(0xFFFF9A6E),
    cursor = Color(0xFFFF9A6E),
    plain = Color(0xFFEFE5E0),
    comment = Color(0xFF93847E),
    keyword = Color(0xFFFF9A6E),
    string = Color(0xFFA8D98A),
    number = Color(0xFFE3B7FF),
    annotation = Color(0xFFFFD37A),
    type = Color(0xFF8FC7FF),
    function = Color(0xFFD6B4FF),
    tag = Color(0xFFFF9A6E),
    attribute = Color(0xFFFFD37A),
    property = Color(0xFF9CCBFF),
    heading = Color(0xFFFF9A6E),
    link = Color(0xFF82C7FF),
    code = Color(0xFFA8D98A),
    variable = Color(0xFFE3B7FF),
    punctuation = Color(0xFFB9A7A0)
)

fun editorPalette(dark: Boolean): EditorPalette = if (dark) DarkEditorPalette else LightEditorPalette
