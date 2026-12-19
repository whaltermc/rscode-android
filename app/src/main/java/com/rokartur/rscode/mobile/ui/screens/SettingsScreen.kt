package com.rokartur.rscode.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rokartur.rscode.mobile.BuildConfig
import com.rokartur.rscode.mobile.data.ThemeMode
import com.rokartur.rscode.mobile.editor.RustCore
import com.rokartur.rscode.mobile.ui.AppViewModel
import com.rokartur.rscode.mobile.ui.components.BrandMark

/** Settings panel. It lives in the workspace side bar, like the VS Code settings list. */
@Composable
fun SettingsScreen(
    vm: AppViewModel,
    modifier: Modifier = Modifier
) {
    val settings = vm.settings
    val uriHandler = LocalUriHandler.current
    val rustVersion = RustCore.versionName

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentPadding = PaddingValues(start = 14.dp, end = 12.dp, top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSection(title = "APPEARANCE") {
                Text(text = "Color theme", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { vm.setTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            label = { Text(mode.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "VS Code Dark+ and Light+ editor palettes. The status bar stays blue in both themes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingsSection(title = "EDITOR") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Font size", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "From 12 to 22 pt in the code editor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { vm.adjustFontSize(-1) },
                            enabled = settings.fontSize > 12,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease font size")
                        }
                        Text(
                            text = "${settings.fontSize} pt",
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(44.dp)
                        )
                        FilledTonalIconButton(
                            onClick = { vm.adjustFontSize(1) },
                            enabled = settings.fontSize < 22,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase font size")
                        }
                    }
                }
                SettingsDivider()
                Text(text = "Tab size", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(2, 4, 8).forEachIndexed { index, size ->
                        SegmentedButton(
                            selected = settings.tabSize == size,
                            onClick = { vm.updateSettings { it.copy(tabSize = size) } },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                            label = { Text("$size spaces") }
                        )
                    }
                }
                SettingsDivider()
                SettingSwitchRow(
                    icon = Icons.Rounded.WrapText,
                    title = "Word wrap",
                    subtitle = "Fit long lines to the screen width",
                    checked = settings.wordWrap,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(wordWrap = checked) } }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.FormatListNumbered,
                    title = "Line numbers",
                    subtitle = "Show the gutter beside the code",
                    checked = settings.lineNumbers,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(lineNumbers = checked) } }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Code,
                    title = "Auto-close brackets",
                    subtitle = "Pair brackets and quotes, and keep indentation on new lines",
                    checked = settings.autoCloseBrackets,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(autoCloseBrackets = checked) } }
                )
                SettingSwitchRow(
                    icon = Icons.Rounded.Keyboard,
                    title = "Symbol bar",
                    subtitle = "Show coding keys above the keyboard",
                    checked = settings.symbolBar,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(symbolBar = checked) } }
                )
            }
        }

        item {
            SettingsSection(title = "ABOUT") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMark(size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(text = "RSCode for Android", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} · VS Code style UI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (rustVersion != null) {
                        "Native Rust core active · $rustVersion\nEditing, find and replace, search and syntax highlighting run through JNI."
                    } else {
                        "Native Rust core not loaded. The Kotlin fallback is active."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (rustVersion != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Activity bar, side bar, tabs, editor and status bar in the VS Code layout. " +
                        "This app does not run the GPUI desktop shell, VS Code extensions or a shell process.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { uriHandler.openUri("https://github.com/rokartur/rscode") },
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Upstream RSCode on GitHub")
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Not affiliated with Microsoft. Visual Studio Code is a trademark of Microsoft.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(vertical = 10.dp)
    )
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(end = 10.dp)
                .size(19.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
