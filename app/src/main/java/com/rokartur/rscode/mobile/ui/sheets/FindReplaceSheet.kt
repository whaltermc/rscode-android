package com.rokartur.rscode.mobile.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rokartur.rscode.mobile.editor.EditorEngine
import com.rokartur.rscode.mobile.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FindReplaceSheet(
    vm: AppViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    var replacement by rememberSaveable { mutableStateOf("") }
    var matchCase by rememberSaveable { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val tab = vm.activeTab
    val count = remember(tab?.content, tab?.path, query, matchCase) {
        if (tab != null && query.isNotEmpty()) EditorEngine.countMatches(tab.content, query, matchCase) else 0
    }

    fun moveNext() {
        if (query.isEmpty()) return
        status = if (vm.findNextInFile(query, matchCase)) null else "No matches found"
    }

    fun movePrevious() {
        if (query.isEmpty()) return
        status = if (vm.findPreviousInFile(query, matchCase)) null else "No matches found"
    }

    fun replaceOne() {
        if (query.isEmpty()) return
        status = if (vm.replaceNextInFile(query, replacement, matchCase)) "Replaced 1 match" else "No match to replace"
    }

    fun replaceEvery() {
        if (query.isEmpty()) return
        val replaced = vm.replaceAllInFile(query, replacement, matchCase)
        status = if (replaced > 0) "Replaced $replaced ${if (replaced == 1) "match" else "matches"}" else "No matches to replace"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Find and replace", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = tab?.name ?: "No file open",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close find and replace")
                }
            }
            Spacer(Modifier.height(10.dp))
            if (tab == null) {
                Text(
                    text = "Open a file first. Find and replace works on the active editor tab.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
            }
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    status = null
                },
                label = { Text("Find") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = ""; status = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear find")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(onSearch = { moveNext() }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = replacement,
                onValueChange = {
                    replacement = it
                    status = null
                },
                label = { Text("Replace with") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { replaceOne() }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = matchCase,
                    onClick = { matchCase = !matchCase },
                    label = { Text("Match case") }
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = when {
                        query.isEmpty() -> ""
                        count == 1 -> "1 match"
                        else -> "$count matches"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (count == 0 && query.isNotEmpty()) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { movePrevious() },
                    enabled = query.isNotEmpty() && tab != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("Previous")
                }
                Button(
                    onClick = { moveNext() },
                    enabled = query.isNotEmpty() && tab != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Next")
                    Spacer(Modifier.width(2.dp))
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { replaceOne() },
                    enabled = query.isNotEmpty() && tab != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Replace")
                }
                Button(
                    onClick = { replaceEvery() },
                    enabled = query.isNotEmpty() && tab != null && count > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Replace all")
                }
            }
            if (status != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = status.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
