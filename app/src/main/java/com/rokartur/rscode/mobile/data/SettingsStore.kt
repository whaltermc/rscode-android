package com.rokartur.rscode.mobile.data

import android.content.Context

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("rscode_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        themeMode = enumValueOr(prefs.getString(KEY_THEME, null), ThemeMode.SYSTEM),
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC, true),
        fontSize = prefs.getInt(KEY_FONT_SIZE, 14).coerceIn(12, 22),
        tabSize = prefs.getInt(KEY_TAB_SIZE, 4).let { if (it == 2 || it == 8) it else 4 },
        wordWrap = prefs.getBoolean(KEY_WORD_WRAP, false),
        lineNumbers = prefs.getBoolean(KEY_LINE_NUMBERS, true),
        autoCloseBrackets = prefs.getBoolean(KEY_AUTO_CLOSE, true),
        symbolBar = prefs.getBoolean(KEY_SYMBOL_BAR, true)
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_DYNAMIC, settings.dynamicColor)
            .putInt(KEY_FONT_SIZE, settings.fontSize)
            .putInt(KEY_TAB_SIZE, settings.tabSize)
            .putBoolean(KEY_WORD_WRAP, settings.wordWrap)
            .putBoolean(KEY_LINE_NUMBERS, settings.lineNumbers)
            .putBoolean(KEY_AUTO_CLOSE, settings.autoCloseBrackets)
            .putBoolean(KEY_SYMBOL_BAR, settings.symbolBar)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumValueOr(raw: String?, fallback: T): T =
        raw?.let { value -> enumValues<T>().firstOrNull { it.name == value } } ?: fallback

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_FONT_SIZE = "font_size"
        const val KEY_TAB_SIZE = "tab_size"
        const val KEY_WORD_WRAP = "word_wrap"
        const val KEY_LINE_NUMBERS = "line_numbers"
        const val KEY_AUTO_CLOSE = "auto_close_brackets"
        const val KEY_SYMBOL_BAR = "symbol_bar"
    }
}
