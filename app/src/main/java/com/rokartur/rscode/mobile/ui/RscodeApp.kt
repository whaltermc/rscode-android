package com.rokartur.rscode.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.data.ThemeMode
import com.rokartur.rscode.mobile.ui.components.BrandMark
import com.rokartur.rscode.mobile.ui.screens.HomeScreen
import com.rokartur.rscode.mobile.ui.screens.SearchScreen
import com.rokartur.rscode.mobile.ui.screens.SettingsScreen
import com.rokartur.rscode.mobile.ui.screens.WorkspaceScreen
import com.rokartur.rscode.mobile.ui.theme.RscodeTheme

private enum class RootTab(val label: String) {
    PROJECTS("Projects"),
    SEARCH("Search"),
    SETTINGS("Settings")
}

@Composable
fun RscodeApp(vm: AppViewModel) {
    val settings = vm.settings
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    RscodeTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor) {
        var rootTabName by rememberSaveable { mutableStateOf(RootTab.PROJECTS.name) }
        val rootTab = RootTab.entries.firstOrNull { it.name == rootTabName } ?: RootTab.PROJECTS
        val snackbarHostState = remember { SnackbarHostState() }
        val density = LocalDensity.current
        val imeVisible = WindowInsets.ime.getBottom(density) > 0

        LaunchedEffect(vm.snackbarMessage) {
            val message = vm.snackbarMessage ?: return@LaunchedEffect
            snackbarHostState.showSnackbar(
                message = message,
                actionLabel = null,
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
            vm.consumeMessage()
        }

        BackHandler(enabled = rootTab != RootTab.PROJECTS) {
            rootTabName = RootTab.PROJECTS.name
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isWide = maxWidth >= 840.dp

            val content: @Composable (Modifier) -> Unit = { contentModifier ->
                when (rootTab) {
                    RootTab.PROJECTS -> {
                        if (vm.currentProject != null) {
                            WorkspaceScreen(
                                vm = vm,
                                darkTheme = darkTheme,
                                isWide = isWide,
                                modifier = contentModifier
                            )
                        } else {
                            HomeScreen(vm = vm, modifier = contentModifier)
                        }
                    }

                    RootTab.SEARCH -> SearchScreen(
                        vm = vm,
                        onGoToProjects = { rootTabName = RootTab.PROJECTS.name },
                        onOpenResult = { path, line, column ->
                            vm.openFileAt(path, line, column)
                            rootTabName = RootTab.PROJECTS.name
                        },
                        modifier = contentModifier
                    )

                    RootTab.SETTINGS -> SettingsScreen(vm = vm, modifier = contentModifier)
                }
            }

            if (isWide) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            windowInsets = NavigationRailDefaults.windowInsets,
                            header = {
                                BrandMark(
                                    size = 42.dp,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        ) {
                            RootTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = rootTab == tab,
                                    onClick = { rootTabName = tab.name },
                                    icon = { RootNavIcon(tab = tab, vm = vm) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            content(Modifier.fillMaxSize())
                        }
                    }
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(16.dp)
                    )
                }
            } else {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!imeVisible) {
                            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                RootTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = rootTab == tab,
                                        onClick = { rootTabName = tab.name },
                                        icon = { RootNavIcon(tab = tab, vm = vm) },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        content(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun RootNavIcon(tab: RootTab, vm: AppViewModel) {
    val icon: ImageVector = when (tab) {
        RootTab.PROJECTS -> if (vm.currentProject != null) Icons.Rounded.FolderOpen else Icons.Rounded.Home
        RootTab.SEARCH -> Icons.Rounded.Search
        RootTab.SETTINGS -> Icons.Rounded.Settings
    }
    val description = tab.label
    if (tab == RootTab.PROJECTS) {
        val dirtyCount = vm.tabs.count { it.isDirty }
        BadgedBox(
            badge = {
                if (dirtyCount > 0) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Text(dirtyCount.toString())
                    }
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = description)
        }
    } else {
        Icon(imageVector = icon, contentDescription = description)
    }
}
