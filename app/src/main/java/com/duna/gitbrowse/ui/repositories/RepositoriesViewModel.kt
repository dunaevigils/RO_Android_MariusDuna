package com.duna.gitbrowse.ui.repositories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duna.gitbrowse.sdk.GitBrowseSdk
import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.SdkResult
import com.duna.gitbrowse.sdk.model.SortOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Drives [RepositoriesScreen].
 *
 * State exposed as a `StateFlow<RepositoriesUiState>` of a sealed
 * type, per agents/viewmodels.md.  All asynchronous work runs on
 * `viewModelScope` and is funnelled through [GitBrowseSdk]; we never
 * touch the network or DataStore directly here.
 */
@HiltViewModel
class RepositoriesViewModel @Inject constructor(
    private val sdk: GitBrowseSdk,
) : ViewModel() {

    private val _uiState = MutableStateFlow<RepositoriesUiState>(RepositoriesUiState.Loading())
    val uiState: StateFlow<RepositoriesUiState> = _uiState.asStateFlow()

    /** Most-recent in-flight load; cancelled on filter / sort change. */
    private var loadJob: Job? = null

    /** Stream of language-input edits, debounced before triggering loads. */
    private val languageInputs = MutableSharedFlow<String>(extraBufferCapacity = 1)

    init {
        observeLanguageInputs()
        loadFirstPage(language = "", sort = SortOption.Stars)
    }

    @OptIn(FlowPreview::class)
    private fun observeLanguageInputs() {
        viewModelScope.launch {
            languageInputs
                .debounce(300L)
                .distinctUntilChanged()
                .collect { language -> loadFirstPage(language, currentSort()) }
        }
    }

    fun onLanguageChanged(language: String) {
        // Update the visible text immediately while waiting for the debounced load.
        _uiState.update { current -> current.withLanguage(language) }
        languageInputs.tryEmit(language)
    }

    fun onSortChanged(sort: SortOption) {
        if (sort == currentSort()) return
        loadFirstPage(currentLanguage(), sort)
    }

    fun onRefresh() {
        val current = _uiState.value as? RepositoriesUiState.Success ?: return loadFirstPage(currentLanguage(), currentSort())
        viewModelScope.launch {
            _uiState.value = current.copy(refreshing = true)
            when (val result = sdk.refresh(current.language.takeIfNotEmpty(), current.sort)) {
                is SdkResult.Success -> loadFirstPage(current.language, current.sort)
                is SdkResult.Failure -> {
                    _uiState.value = current.copy(
                        refreshing = false,
                        showingCachedData = true,
                    )
                }
            }
        }
    }

    fun onLoadMore() {
        val current = _uiState.value as? RepositoriesUiState.Success ?: return
        if (!current.hasMore || current.loadingMore) return
        viewModelScope.launch {
            _uiState.value = current.copy(loadingMore = true)
            val nextPage = (current.items.size / PAGE_SIZE) + 1
            when (val result = sdk.getRepositories(current.language.takeIfNotEmpty(), current.sort, page = nextPage)) {
                is SdkResult.Success -> {
                    val merged = (current.items + result.value.items).distinctBy { it.id }
                    _uiState.value = current.copy(
                        items = merged,
                        hasMore = result.value.nextPage != null,
                        loadingMore = false,
                        showingCachedData = current.showingCachedData || result.fromCache,
                    )
                }
                is SdkResult.Failure -> {
                    _uiState.value = current.copy(loadingMore = false)
                }
            }
        }
    }

    fun onRetry() {
        loadFirstPage(currentLanguage(), currentSort())
    }

    private fun loadFirstPage(language: String, sort: SortOption) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.value = RepositoriesUiState.Loading(language = language, sort = sort)
            when (val result = sdk.getRepositories(language.takeIfNotEmpty(), sort, page = 1)) {
                is SdkResult.Success -> {
                    _uiState.value = RepositoriesUiState.Success(
                        language = language,
                        sort = sort,
                        items = result.value.items,
                        hasMore = result.value.nextPage != null,
                        loadingMore = false,
                        refreshing = false,
                        showingCachedData = result.fromCache,
                    )
                }
                is SdkResult.Failure -> {
                    _uiState.value = RepositoriesUiState.Error(
                        language = language,
                        sort = sort,
                        message = result.error.message,
                    )
                }
            }
        }
    }

    private fun currentLanguage(): String = _uiState.value.language
    private fun currentSort(): SortOption = _uiState.value.sort

    private fun String.takeIfNotEmpty(): String? = takeIf { it.isNotBlank() }

    private fun MutableStateFlow<RepositoriesUiState>.update(transform: (RepositoriesUiState) -> RepositoriesUiState) {
        value = transform(value)
    }

    private fun RepositoriesUiState.withLanguage(language: String): RepositoriesUiState = when (this) {
        is RepositoriesUiState.Loading -> copy(language = language)
        is RepositoriesUiState.Success -> copy(language = language)
        is RepositoriesUiState.Error -> copy(language = language)
    }

    companion object {
        // Mirrors GithubApi.DEFAULT_PAGE_SIZE; kept here so the VM
        // doesn't need to peek into the SDK's internal package.
        const val PAGE_SIZE: Int = 30
    }
}
