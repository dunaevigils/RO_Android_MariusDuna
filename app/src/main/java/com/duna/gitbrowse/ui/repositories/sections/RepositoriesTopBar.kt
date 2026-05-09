package com.duna.gitbrowse.ui.repositories.sections

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.duna.gitbrowse.sdk.model.SortOption
import com.duna.gitbrowse.ui.theme.GitBrowseTheme

/**
 * Top bar for [com.duna.gitbrowse.ui.repositories.RepositoriesScreen].
 * Title is fixed per the brief; sort menu is a small overflow icon.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepositoriesTopBar(
    selectedSort: SortOption,
    onSortChanged: (SortOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(text = "Github Repositories") },
        actions = {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(imageVector = Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort")
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
            ) {
                SortOption.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(text = option.displayLabel()) },
                        onClick = {
                            menuExpanded = false
                            onSortChanged(option)
                        },
                        trailingIcon = {
                            if (option == selectedSort) {
                                Text(
                                    text = "•",
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = modifier,
    )
}

private fun SortOption.displayLabel(): String = when (this) {
    SortOption.Stars -> "Most stars"
    SortOption.Updated -> "Recently updated"
    SortOption.Forks -> "Most forks"
}

@Preview
@Composable
private fun RepositoriesTopBarPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoriesTopBar(selectedSort = SortOption.Stars, onSortChanged = {})
    }
}
