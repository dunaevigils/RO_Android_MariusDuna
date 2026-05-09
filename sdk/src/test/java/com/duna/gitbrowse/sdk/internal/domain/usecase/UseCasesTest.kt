package com.duna.gitbrowse.sdk.internal.domain.usecase

import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.GithubRepository
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SortOption
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Instant

class UseCasesTest {

    @Test
    fun `GIVEN GetReposPageUseCase with negative page WHEN invoked THEN coerces to 1`() = runTest {
        val repository = RecordingRepository()
        val useCase = GetReposPageUseCase(repository)

        useCase(language = "kotlin", sort = SortOption.Stars, page = -5)

        assertThat(repository.lastPageRequest).isEqualTo(
            RecordingRepository.PageRequest(language = "kotlin", sort = "stars", page = 1),
        )
    }

    @Test
    fun `GIVEN GetReposPageUseCase with whitespace language WHEN invoked THEN normalises to null`() = runTest {
        val repository = RecordingRepository()
        val useCase = GetReposPageUseCase(repository)

        useCase(language = "   ", sort = SortOption.Forks, page = 2)

        assertThat(repository.lastPageRequest).isEqualTo(
            RecordingRepository.PageRequest(language = null, sort = "forks", page = 2),
        )
    }

    @Test
    fun `GIVEN GetRepoDetailUseCase WHEN invoked THEN delegates to repository unchanged`() = runTest {
        val repository = RecordingRepository()
        val useCase = GetRepoDetailUseCase(repository)

        useCase(owner = "JetBrains", name = "kotlin")

        assertThat(repository.lastDetailRequest).isEqualTo(
            RecordingRepository.DetailRequest(owner = "JetBrains", name = "kotlin"),
        )
    }

    @Test
    fun `GIVEN RefreshFirstPageUseCase WHEN invoked THEN passes sort apiValue`() = runTest {
        val repository = RecordingRepository()
        val useCase = RefreshFirstPageUseCase(repository)

        useCase(language = "rust", sort = SortOption.Updated)

        assertThat(repository.lastRefreshRequest).isEqualTo(
            RecordingRepository.RefreshRequest(language = "rust", sort = "updated"),
        )
    }

    /**
     * Fake repository used by these tests; per
     * agents/testing.md, prefer a fake over a mock when the
     * collaborator is internal.
     */
    private class RecordingRepository : GithubRepository {

        data class PageRequest(val language: String?, val sort: String, val page: Int)
        data class DetailRequest(val owner: String, val name: String)
        data class RefreshRequest(val language: String?, val sort: String)

        var lastPageRequest: PageRequest? = null
        var lastDetailRequest: DetailRequest? = null
        var lastRefreshRequest: RefreshRequest? = null

        override suspend fun getReposPage(language: String?, sort: String, page: Int): DataResult<RepoPage> {
            lastPageRequest = PageRequest(language, sort, page)
            return DataResult.Success(RepoPage(emptyList(), page, null, 0), fromCache = false)
        }

        override suspend fun getRepoDetail(owner: String, name: String): DataResult<RepoDetail> {
            lastDetailRequest = DetailRequest(owner, name)
            return DataResult.Success(
                RepoDetail(
                    id = 0, owner = owner, name = name, fullName = "$owner/$name",
                    description = null, ownerAvatarUrl = "", htmlUrl = "",
                    language = null, stars = 0, forks = 0, watchers = 0, openIssues = 0,
                    updatedAt = Instant.EPOCH, pushedAt = null,
                    defaultBranch = null, license = null, topics = emptyList(),
                ),
                fromCache = false,
            )
        }

        override suspend fun refreshFirstPage(language: String?, sort: String): DataResult<Unit> {
            lastRefreshRequest = RefreshRequest(language, sort)
            return DataResult.Success(Unit, fromCache = false)
        }
    }
}
