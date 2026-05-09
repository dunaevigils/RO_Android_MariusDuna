package com.duna.gitbrowse.ui.repositories

import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.SortOption

/**
 * Sealed UI state for the repositories grid.
 *
 * Per agents/viewmodels.md the canonical states are Loading / Success /
 * Error.  The Success state carries pagination / refresh sub-flags so
 * we don't drop back to a full-screen spinner when loading more pages.
 */
sealed interface RepositoriesUiState {

    val language: String
    val sort: SortOption

    data class Loading(
        override val language: String = "",
        override val sort: SortOption = SortOption.Stars,
    ) : RepositoriesUiState

    data class Success(
        override val language: String,
        override val sort: SortOption,
        val items: List<Repo>,
        val hasMore: Boolean,
        val loadingMore: Boolean,
        val refreshing: Boolean,
        val showingCachedData: Boolean,
    ) : RepositoriesUiState

    data class Error(
        override val language: String,
        override val sort: SortOption,
        val message: String,
    ) : RepositoriesUiState
}
