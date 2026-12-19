package com.rokartur.rscode.mobile.editor

enum class LanguageId(
    val displayName: String,
    val extensions: List<String>,
    val lineComment: String? = null,
    val blockComment: Boolean = false
) {
    KOTLIN("Kotlin", listOf("kt", "kts"), "//", true),
    RUST("Rust", listOf("rs"), "//", true),
    JAVASCRIPT("JavaScript", listOf("js", "mjs", "cjs", "jsx"), "//", true),
    TYPESCRIPT("TypeScript", listOf("ts", "tsx"), "//", true),
    PYTHON("Python", listOf("py", "pyw"), "#"),
    HTML("HTML", listOf("html", "htm", "xml", "svg", "vue"), null, true),
    CSS("CSS", listOf("css", "scss", "sass", "less"), null, true),
    JSON("JSON", listOf("json", "jsonc"), "//", true),
    MARKDOWN("Markdown", listOf("md", "markdown", "mdx"), null, false),
    SHELL("Shell", listOf("sh", "bash", "zsh", "fish"), "#"),
    TOML("TOML", listOf("toml"), "#"),
    YAML("YAML", listOf("yml", "yaml"), "#"),
    JAVA("Java", listOf("java"), "//", true),
    C("C / C++", listOf("c", "h", "cpp", "cc", "cxx", "hpp", "hh"), "//", true),
    PLAIN_TEXT("Plain Text", listOf("txt", "log", "env", "gitignore", "properties", "csv"), null, false);

    companion object {
        fun fromFileName(fileName: String): LanguageId {
            val lower = fileName.lowercase()
            val special = when (lower) {
                "dockerfile", "makefile", "justfile" -> SHELL
                "cargo.lock" -> TOML
                "package-lock.json" -> JSON
                else -> null
            }
            if (special != null) return special
            val extension = lower.substringAfterLast('.', "")
            return entries.firstOrNull { extension in it.extensions } ?: PLAIN_TEXT
        }
    }
}
