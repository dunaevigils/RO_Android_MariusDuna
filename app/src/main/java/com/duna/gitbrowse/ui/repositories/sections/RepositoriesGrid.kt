package com.duna.gitbrowse.ui.repositories.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.ui.repositories.components.RepoCard
import com.duna.gitbrowse.ui.theme.GitBrowseTheme

/**
 * 2-column grid of [RepoCard]s.  Triggers `onLoadMore` when the user
 * scrolls within [LOAD_MORE_THRESHOLD] cards of the end.
 */
@Composable
fun RepositoriesGrid(
    items: List<Repo>,
    loadingMore: Boolean,
    onRepoClicked: (Repo) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
) {
    val gridState = rememberLazyGridState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            items.isNotEmpty() && lastVisible >= items.size - LOAD_MORE_THRESHOLD
        }
    }

    LaunchedEffect(shouldLoadMore) {
        snapshotFlow { shouldLoadMore }
            .collect { triggered -> if (triggered) onLoadMore() }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        state = gridState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = items, key = { it.id }) { repo ->
            RepoCard(repo = repo, onClick = { onRepoClicked(repo) })
        }
        if (loadingMore) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

private const val LOAD_MORE_THRESHOLD: Int = 6

@Preview
@Composable
private fun RepositoriesGridPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoriesGrid(
            items = List(6) { idx ->
                Repo(
                    id = idx.toLong(),
                    owner = "octocat",
                    name = "repo-$idx",
                    fullName = "octocat/repo-$idx",
                    description = "Sample repository number $idx for preview.",
                    ownerAvatarUrl = "",
                    language = "Kotlin",
                    stars = 1234 * (idx + 1),
                )
            },
            loadingMore = false,
            onRepoClicked = {},
            onLoadMore = {},
        )
    }
}
