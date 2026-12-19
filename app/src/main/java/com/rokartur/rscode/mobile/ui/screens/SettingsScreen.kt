package com.rokartur.rscode.mobile.ui.screens

import android.os.Build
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WrapText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.BuildConfig
import com.rokartur.rscode.mobile.data.ThemeMode
import com.rokartur.rscode.mobile.ui.AppViewModel
import com.rokartur.rscode.mobile.ui.components.BrandMark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: AppViewModel,
    modifier: Modifier = Modifier
) {
    val settings = vm.settings
    val uriHandler = LocalUriHandler.current
    val canUseDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Settings", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Make RSCode feel like yours",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 6.dp,
                bottom = innerPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SettingsSection(title = "APPEARANCE") {
                    Text(text = "Theme", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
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
                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    Spacer(Modifier.height(6.dp))
                    SettingSwitchRow(
                        icon = Icons.Rounded.Palette,
                        title = "Material You colors",
                        subtitle = if (canUseDynamicColor) {
                            "Use colors from your Android wallpaper"
                        } else {
                            "Available on Android 12 and newer"
                        },
                        checked = settings.dynamicColor && canUseDynamicColor,
                        enabled = canUseDynamicColor,
                        onCheckedChange = { checked -> vm.updateSettings { it.copy(dynamicColor = checked) } }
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { vm.adjustFontSize(-1) },
                                enabled = settings.fontSize > 12,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease font size")
                            }
                            Text(
                                text = "${settings.fontSize} pt",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(48.dp)
                            )
                            FilledTonalIconButton(
                                onClick = { vm.adjustFontSize(1) },
                                enabled = settings.fontSize < 22,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase font size")
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    Spacer(Modifier.height(12.dp))
                    Text(text = "Tab size", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(10.dp))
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
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    Spacer(Modifier.height(6.dp))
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
                        BrandMark(size = 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(text = "RSCode for Android", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} · Material 3",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "A native Android code editor inspired by RSCode. It brings touch-friendly projects, syntax highlighting, workspace search and a command palette to your phone or tablet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { uriHandler.openUri("https://github.com/rokartur/rscode") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open upstream RSCode on GitHub")
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "This companion app does not run the desktop Rust engine, VS Code extensions or a shell process. Not affiliated with Microsoft. Visual Studio Code is a trademark of Microsoft.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
        )
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 12.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier
                .padding(end = 12.dp)
                .size(22.dp)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                }
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}
