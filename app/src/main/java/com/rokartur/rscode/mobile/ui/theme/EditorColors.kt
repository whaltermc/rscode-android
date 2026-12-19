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

/** VS Code Dark+ editor colors. */
private val DarkEditorPalette = EditorPalette(
    background = Color(0xFF1E1E1E),
    gutter = Color(0xFF858585),
    currentLineNumber = Color(0xFFC6C6C6),
    cursor = Color(0xFFAEAFAD),
    plain = Color(0xFFD4D4D4),
    comment = Color(0xFF6A9955),
    keyword = Color(0xFF569CD6),
    string = Color(0xFFCE9178),
    number = Color(0xFFB5CEA8),
    annotation = Color(0xFFDCDCAA),
    type = Color(0xFF4EC9B0),
    function = Color(0xFFDCDCAA),
    tag = Color(0xFF569CD6),
    attribute = Color(0xFF9CDCFE),
    property = Color(0xFF9CDCFE),
    heading = Color(0xFF569CD6),
    link = Color(0xFF3794FF),
    code = Color(0xFFCE9178),
    variable = Color(0xFF9CDCFE),
    punctuation = Color(0xFFD4D4D4)
)

/** VS Code Light+ editor colors. */
private val LightEditorPalette = EditorPalette(
    background = Color(0xFFFFFFFF),
    gutter = Color(0xFF237893),
    currentLineNumber = Color(0xFF0B216F),
    cursor = Color(0xFF000000),
    plain = Color(0xFF000000),
    comment = Color(0xFF008000),
    keyword = Color(0xFF0000FF),
    string = Color(0xFFA31515),
    number = Color(0xFF098658),
    annotation = Color(0xFF795E26),
    type = Color(0xFF267F99),
    function = Color(0xFF795E26),
    tag = Color(0xFF800000),
    attribute = Color(0xFFE50000),
    property = Color(0xFF001080),
    heading = Color(0xFF800000),
    link = Color(0xFF0070C1),
    code = Color(0xFFA31515),
    variable = Color(0xFF001080),
    punctuation = Color(0xFF000000)
)

fun editorPalette(dark: Boolean): EditorPalette = if (dark) DarkEditorPalette else LightEditorPalette
