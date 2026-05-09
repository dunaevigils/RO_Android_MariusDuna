package com.duna.gitbrowse.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.duna.gitbrowse.app.RepositoryDetailRoute
import com.duna.gitbrowse.sdk.GitBrowseSdk
import com.duna.gitbrowse.sdk.model.SdkResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives [RepositoryDetailScreen].  Reads the `(owner, name)` route
 * args from [SavedStateHandle] and asks the SDK for full details.
 */
@HiltViewModel
class RepositoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val sdk: GitBrowseSdk,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<RepositoryDetailRoute>()

    private val _uiState = MutableStateFlow<RepositoryDetailUiState>(RepositoryDetailUiState.Loading)
    val uiState: StateFlow<RepositoryDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun onRetry() {
        load()
    }

    private fun load() {
        _uiState.value = RepositoryDetailUiState.Loading
        viewModelScope.launch {
            when (val result = sdk.getRepositoryDetail(route.owner, route.name)) {
                is SdkResult.Success -> _uiState.value = RepositoryDetailUiState.Success(
                    detail = result.value,
                    showingCachedData = result.fromCache,
                )
                is SdkResult.Failure -> _uiState.value = RepositoryDetailUiState.Error(
                    message = result.error.message,
                )
            }
        }
    }
}
