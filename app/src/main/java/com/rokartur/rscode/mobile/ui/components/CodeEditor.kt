package com.rokartur.rscode.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rokartur.rscode.mobile.data.AppSettings
import com.rokartur.rscode.mobile.data.OpenTab
import com.rokartur.rscode.mobile.editor.SyntaxToken
import com.rokartur.rscode.mobile.editor.SyntaxTokenizer
import com.rokartur.rscode.mobile.ui.theme.EditorPalette
import com.rokartur.rscode.mobile.ui.theme.editorPalette

@Composable
fun CodeEditor(
    tab: OpenTab,
    settings: AppSettings,
    darkTheme: Boolean,
    onValueChange: (String, Int, Int) -> Unit,
    onSaveShortcut: () -> Unit,
    onFindShortcut: () -> Unit,
    onTabShortcut: () -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val palette = remember(darkTheme) { editorPalette(darkTheme) }
    val density = LocalDensity.current
    val fontSize = settings.fontSize.sp
    val lineHeight = (settings.fontSize * 1.55f).sp
    val lineHeightPx = with(density) { lineHeight.toPx() }
    val lineHeightDp = with(density) { lineHeight.toDp() }

    val highlighted = remember(tab.content, tab.language, palette) {
        buildHighlightedText(tab.content, tab.language, palette)
    }
    val transformation = remember(highlighted) {
        VisualTransformation { TransformedText(highlighted, OffsetMapping.Identity) }
    }

    var fieldValue by remember(tab.path) {
        mutableStateOf(
            TextFieldValue(
                text = tab.content,
                selection = TextRange(
                    tab.selectionStart.coerceIn(0, tab.content.length),
                    tab.selectionEnd.coerceIn(tab.selectionStart.coerceIn(0, tab.content.length), tab.content.length)
                )
            )
        )
    }
    LaunchedEffect(tab.content, tab.selectionStart, tab.selectionEnd) {
        val start = tab.selectionStart.coerceIn(0, tab.content.length)
        val end = tab.selectionEnd.coerceIn(start, tab.content.length)
        if (fieldValue.text != tab.content || fieldValue.selection.start != start || fieldValue.selection.end != end) {
            fieldValue = TextFieldValue(text = tab.content, selection = TextRange(start, end))
        }
    }

    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val textMeasurer = rememberTextMeasurer()
    val charWidthPx = remember(fontSize, palette, density) {
        val measured = textMeasurer.measure(
            text = AnnotatedString("M"),
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = fontSize, letterSpacing = 0.sp)
        ).size.width
        if (measured > 0) measured.toFloat() else with(density) { 8.4.sp.toPx() }
    }
    val lineCount = remember(tab.content) { tab.content.count { it == '\n' } + 1 }
    val maxLineLength = remember(tab.content) { tab.content.lineSequence().maxOfOrNull { it.length } ?: 0 }
    val digits = lineCount.toString().length.coerceAtLeast(2)
    val gutterWidth = (digits * 8.5f + 22f).dp
    val currentLine = remember(tab.content, tab.selectionStart) { lineNumberAt(tab.content, tab.selectionStart) }

    LaunchedEffect(tab.revealVersion) {
        if (tab.revealVersion > 0) {
            val line = lineNumberAt(tab.content, tab.selectionStart)
            val column = tab.selectionStart - lineStartAt(tab.content, tab.selectionStart)
            val targetY = (((line - 3).coerceAtLeast(1)) - 1) * lineHeightPx
            verticalScroll.animateScrollTo(targetY.toInt().coerceAtLeast(0))
            if (!settings.wordWrap) {
                val targetX = (((column - 6).coerceAtLeast(0)) * charWidthPx).toInt()
                horizontalScroll.animateScrollTo(targetX)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        val viewportWidth = maxWidth
        val viewportHeight = maxHeight
        val gutterSpace = if (settings.lineNumbers) gutterWidth else 0.dp
        val availableWidth = (viewportWidth - gutterSpace).coerceAtLeast(80.dp)
        val longestLineDp = with(density) { (maxLineLength * charWidthPx).toDp() }
        val textWidth = if (settings.wordWrap) availableWidth else maxOf(availableWidth, longestLineDp + 40.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScroll)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight)
            ) {
                if (settings.lineNumbers) {
                    Column(
                        modifier = Modifier
                            .width(gutterWidth)
                            .padding(top = 10.dp, bottom = 24.dp)
                    ) {
                        for (line in 1..lineCount) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(lineHeightDp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                androidx.compose.material3.Text(
                                    text = line.toString(),
                                    color = if (line == currentLine) palette.currentLineNumber else palette.gutter,
                                    fontSize = (settings.fontSize - 2).coerceAtLeast(10).sp,
                                    lineHeight = lineHeight,
                                    fontFamily = FontFamily.Monospace,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            }
                        }
                    }
                }

                val scrollModifier = if (settings.wordWrap) Modifier else Modifier.horizontalScroll(horizontalScroll)
                Box(modifier = Modifier.weight(1f).then(scrollModifier)) {
                    BasicTextField(
                        value = fieldValue,
                        onValueChange = { updated ->
                            fieldValue = updated
                            onValueChange(updated.text, updated.selection.start, updated.selection.end)
                        },
                        modifier = Modifier
                            .then(if (settings.wordWrap) Modifier.fillMaxWidth() else Modifier.width(textWidth))
                            .padding(top = 10.dp, bottom = 24.dp, start = 4.dp, end = 16.dp)
                            .focusRequester(focusRequester)
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when {
                                    event.key == Key.Tab -> {
                                        onTabShortcut()
                                        true
                                    }

                                    event.isCtrlPressed && event.key == Key.S -> {
                                        onSaveShortcut()
                                        true
                                    }

                                    event.isCtrlPressed && event.key == Key.F -> {
                                        onFindShortcut()
                                        true
                                    }

                                    else -> false
                                }
                            },
                        textStyle = TextStyle(
                            color = palette.plain,
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.sp
                        ),
                        cursorBrush = SolidColor(palette.cursor),
                        visualTransformation = transformation,
                        keyboardOptions = KeyboardOptions(
                            autoCorrectEnabled = false,
                            capitalization = KeyboardCapitalization.None
                        )
                    )
                }
            }
        }
    }
}

private fun buildHighlightedText(
    text: String,
    language: com.rokartur.rscode.mobile.editor.LanguageId,
    palette: EditorPalette
): AnnotatedString {
    if (text.isEmpty()) return AnnotatedString("")
    val tokens = SyntaxTokenizer.tokenize(text, language)
    if (tokens.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        for (token in tokens) {
            val start = token.start.coerceIn(0, text.length)
            val end = token.end.coerceIn(0, text.length)
            if (end <= cursor || start < cursor) continue
            if (start > cursor) append(text.substring(cursor, start))
            withStyle(SpanStyle(color = palette.colorFor(token.type))) {
                append(text.substring(start, end))
            }
            cursor = end
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
}

internal fun lineNumberAt(text: String, offset: Int): Int {
    val safe = offset.coerceIn(0, text.length)
    var line = 1
    for (index in 0 until safe) {
        if (text[index] == '\n') line++
    }
    return line
}

internal fun lineStartAt(text: String, offset: Int): Int {
    val safe = offset.coerceIn(0, text.length)
    if (safe == 0) return 0
    val newline = text.lastIndexOf('\n', safe - 1)
    return if (newline < 0) 0 else newline + 1
}
