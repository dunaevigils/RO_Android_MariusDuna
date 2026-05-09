package com.duna.gitbrowse.sdk.internal.domain.usecase

import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.GithubRepository
import com.duna.gitbrowse.sdk.model.RepoDetail

internal class GetRepoDetailUseCase(
    private val repository: GithubRepository,
) {

    suspend operator fun invoke(
        owner: String,
        name: String,
    ): DataResult<RepoDetail> = repository.getRepoDetail(owner = owner, name = name)
}
