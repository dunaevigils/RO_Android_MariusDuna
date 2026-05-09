package com.duna.gitbrowse.sdk.internal.domain.usecase

import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.GithubRepository
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SortOption

/**
 * Fetches one page of search results.  Pure orchestration over
 * [GithubRepository]; kept as a use case so the IPC dispatcher is
 * decoupled from the data layer.
 */
internal class GetReposPageUseCase(
    private val repository: GithubRepository,
) {

    suspend operator fun invoke(
        language: String?,
        sort: SortOption,
        page: Int,
    ): DataResult<RepoPage> {
        val safePage = page.coerceAtLeast(1)
        return repository.getReposPage(
            language = language?.trim()?.takeIf { it.isNotEmpty() },
            sort = sort.apiValue,
            page = safePage,
        )
    }
}
