package com.duna.gitbrowse.ui.repositories

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.SortOption
import com.duna.gitbrowse.ui.common.EmptyState
import com.duna.gitbrowse.ui.common.ErrorMessage
import com.duna.gitbrowse.ui.common.LoadingIndicator
import com.duna.gitbrowse.ui.repositories.components.OfflineBanner
import com.duna.gitbrowse.ui.repositories.sections.LanguageSearchField
import com.duna.gitbrowse.ui.repositories.sections.RepositoriesGrid
import com.duna.gitbrowse.ui.repositories.sections.RepositoriesTopBar
import com.duna.gitbrowse.ui.theme.GitBrowseTheme

/**
 * Repositories screen — top-level Composable wired by the navigation
 * graph.  Per agents/compose-ui.md the structure is
 * Screen -> Sections -> Components.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepositoriesScreen(
    onRepoClicked: (Repo) -> Unit,
    viewModel: RepositoriesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val refreshing = (state as? RepositoriesUiState.Success)?.refreshing == true
    val pullState = rememberPullToRefreshState()

    Scaffold(
        topBar = {
            RepositoriesTopBar(
                selectedSort = state.sort,
                onSortChanged = viewModel::onSortChanged,
            )
        },
    ) { padding ->
        Column(modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        ) {
            LanguageSearchField(
                value = state.language,
                onValueChange = viewModel::onLanguageChanged,
            )

            if ((state as? RepositoriesUiState.Success)?.showingCachedData == true) {
                OfflineBanner()
            }

            PullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = viewModel::onRefresh,
                state = pullState,
                modifier = Modifier.fillMaxSize(),
            ) {
                RepositoriesContent(
                    state = state,
                    onRepoClicked = onRepoClicked,
                    onLoadMore = viewModel::onLoadMore,
                    onRetry = viewModel::onRetry,
                )
            }
        }
    }
}

@Composable
private fun RepositoriesContent(
    state: RepositoriesUiState,
    onRepoClicked: (Repo) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        is RepositoriesUiState.Loading -> LoadingIndicator()
        is RepositoriesUiState.Error -> ErrorMessage(message = state.message, onRetry = onRetry)
        is RepositoriesUiState.Success -> when {
            state.items.isEmpty() -> EmptyState(
                title = "No repositories found",
                subtitle = if (state.language.isNotBlank()) {
                    "Nothing matches \"${state.language}\". Try a different language."
                } else {
                    null
                },
            )
            else -> Box(modifier = Modifier.fillMaxSize()) {
                RepositoriesGrid(
                    items = state.items,
                    loadingMore = state.loadingMore,
                    onRepoClicked = onRepoClicked,
                    onLoadMore = onLoadMore,
                )
            }
        }
    }
}

// ---------------- Previews ----------------

@Preview
@Composable
private fun RepositoriesContentLoadingPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoriesContent(
            state = RepositoriesUiState.Loading(),
            onRepoClicked = {},
            onLoadMore = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun RepositoriesContentSuccessPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoriesContent(
            state = RepositoriesUiState.Success(
                language = "kotlin",
                sort = SortOption.Stars,
                items = List(6) { idx ->
                    Repo(
                        id = idx.toLong(),
                        owner = "JetBrains",
                        name = "kotlin-$idx",
                        fullName = "JetBrains/kotlin-$idx",
                        description = "Preview repository description $idx.",
                        ownerAvatarUrl = "",
                        language = "Kotlin",
                        stars = 1000 * (idx + 1),
                    )
                },
                hasMore = true,
                loadingMore = false,
                refreshing = false,
                showingCachedData = false,
            ),
            onRepoClicked = {},
            onLoadMore = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun RepositoriesContentErrorPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoriesContent(
            state = RepositoriesUiState.Error(
                language = "kotlin",
                sort = SortOption.Stars,
                message = "GitHub rate limit reached",
            ),
            onRepoClicked = {},
            onLoadMore = {},
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun RepositoriesContentEmptyPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoriesContent(
            state = RepositoriesUiState.Success(
                language = "klingon",
                sort = SortOption.Stars,
                items = emptyList(),
                hasMore = false,
                loadingMore = false,
                refreshing = false,
                showingCachedData = false,
            ),
            onRepoClicked = {},
            onLoadMore = {},
            onRetry = {},
        )
    }
}
