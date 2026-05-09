package com.duna.gitbrowse.ui.detail

import com.duna.gitbrowse.sdk.model.RepoDetail

/**
 * Sealed UI state for the repository detail screen.
 */
sealed interface RepositoryDetailUiState {

    data object Loading : RepositoryDetailUiState

    data class Success(
        val detail: RepoDetail,
        val showingCachedData: Boolean,
    ) : RepositoryDetailUiState

    data class Error(
        val message: String,
    ) : RepositoryDetailUiState
}
