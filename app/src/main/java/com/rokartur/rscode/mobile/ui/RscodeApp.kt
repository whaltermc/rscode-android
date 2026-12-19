package com.rokartur.rscode.mobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.data.ThemeMode
import com.rokartur.rscode.mobile.ui.screens.HomeScreen
import com.rokartur.rscode.mobile.ui.screens.WorkspaceScreen
import com.rokartur.rscode.mobile.ui.theme.RscodeTheme

/**
 * VS Code style root: the welcome page when no project is open, otherwise the workspace
 * with its title bar, activity bar, side bar, tabs, editor and status bar.
 */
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

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val isWide = maxWidth >= 840.dp
            if (vm.currentProject != null) {
                WorkspaceScreen(
                    vm = vm,
                    darkTheme = darkTheme,
                    isWide = isWide,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                HomeScreen(vm = vm, modifier = Modifier.fillMaxSize())
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = if (imeVisible) 16.dp else 36.dp)
            )
        }
    }
}
