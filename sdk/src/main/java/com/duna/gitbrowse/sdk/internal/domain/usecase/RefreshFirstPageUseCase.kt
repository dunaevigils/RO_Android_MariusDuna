package com.duna.gitbrowse.sdk.internal.domain.usecase

import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.GithubRepository
import com.duna.gitbrowse.sdk.model.SortOption

internal class RefreshFirstPageUseCase(
    private val repository: GithubRepository,
) {

    suspend operator fun invoke(
        language: String?,
        sort: SortOption,
    ): DataResult<Unit> = repository.refreshFirstPage(
        language = language?.trim()?.takeIf { it.isNotEmpty() },
        sort = sort.apiValue,
    )
}
