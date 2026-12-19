package com.rokartur.rscode.mobile.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.ui.AppViewModel
import com.rokartur.rscode.mobile.ui.components.EmptyState
import com.rokartur.rscode.mobile.ui.components.WorkspaceSearchContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    vm: AppViewModel,
    onGoToProjects: () -> Unit,
    onOpenResult: (path: String, line: Int, column: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Search", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = vm.currentProject?.let { "Across ${it.name}" } ?: "No project open",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            if (vm.currentProject == null) {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Search your code",
                    body = "Open a project first. Then search every file from one place, with match case and regex options.",
                    actionLabel = "Go to Projects",
                    onAction = onGoToProjects,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                WorkspaceSearchContent(
                    vm = vm,
                    onOpenResult = onOpenResult,
                    modifier = Modifier.fillMaxSize(),
                    showHeader = false
                )
            }
        }
    }
}
