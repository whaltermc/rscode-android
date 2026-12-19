package com.rokartur.rscode.mobile.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Css
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Html
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Javascript
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class FileVisual(val icon: ImageVector, val tint: Color)

fun fileVisual(fileName: String, isDirectory: Boolean = false): FileVisual {
    if (isDirectory) return FileVisual(Icons.Rounded.Folder, Color(0xFFE0A23C))
    val extension = fileName.substringAfterLast('.', "").lowercase()
    return when (extension) {
        "kt", "kts" -> FileVisual(Icons.Rounded.Code, Color(0xFF8C7BFF))
        "java" -> FileVisual(Icons.Rounded.Code, Color(0xFFE58A64))
        "rs" -> FileVisual(Icons.Rounded.Memory, Color(0xFFF3632F))
        "js", "mjs", "cjs", "jsx" -> FileVisual(Icons.Rounded.Javascript, Color(0xFFE6B83C))
        "ts", "tsx" -> FileVisual(Icons.Rounded.Code, Color(0xFF5BA5EB))
        "html", "htm", "vue", "svg" -> FileVisual(Icons.Rounded.Html, Color(0xFFEE7853))
        "css", "scss", "sass", "less" -> FileVisual(Icons.Rounded.Css, Color(0xFF5BA5EB))
        "json", "jsonc" -> FileVisual(Icons.Rounded.DataObject, Color(0xFFE6B83C))
        "md", "markdown", "mdx" -> FileVisual(Icons.Rounded.Article, Color(0xFF74B4EC))
        "py", "pyw" -> FileVisual(Icons.Rounded.Code, Color(0xFF6BBF8A))
        "sh", "bash", "zsh", "fish" -> FileVisual(Icons.Rounded.Terminal, Color(0xFF86C482))
        "toml", "yaml", "yml", "xml", "ini" -> FileVisual(Icons.Rounded.Settings, Color(0xFFB59A8D))
        "png", "jpg", "jpeg", "gif", "webp", "bmp" -> FileVisual(Icons.Rounded.Image, Color(0xFFD58FC9))
        else -> FileVisual(Icons.Rounded.Description, Color(0xFFB09E97))
    }
}
