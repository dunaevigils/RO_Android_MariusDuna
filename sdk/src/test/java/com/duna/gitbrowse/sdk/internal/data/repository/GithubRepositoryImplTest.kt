package com.duna.gitbrowse.sdk.internal.data.repository

import com.duna.gitbrowse.sdk.internal.data.cache.CachedPage
import com.duna.gitbrowse.sdk.internal.data.cache.CachedRepo
import com.duna.gitbrowse.sdk.internal.data.cache.CacheSnapshot
import com.duna.gitbrowse.sdk.internal.data.cache.PageKey
import com.duna.gitbrowse.sdk.internal.data.cache.fakeRepoCacheDataStore
import com.duna.gitbrowse.sdk.internal.data.remote.GithubApi
import com.duna.gitbrowse.sdk.internal.data.remote.dto.OwnerDto
import com.duna.gitbrowse.sdk.internal.data.remote.dto.RepoSummaryDto
import com.duna.gitbrowse.sdk.internal.data.remote.dto.SearchReposResponseDto
import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.DomainError
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/**
 * Behavioural tests for [GithubRepositoryImpl].
 *
 * Mocks only the external boundary ([GithubApi]) per the testing
 * conventions; the cache is exercised through a real
 * `RepoCacheDataStore` backed by the in-memory [FakeCacheDataStore].
 */
class GithubRepositoryImplTest {

    private val now: Instant = Instant.parse("2026-05-05T09:00:00Z")
    private val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)

    private val api: GithubApi = mockk(relaxed = false)

    @Test
    fun `GIVEN fresh cached page WHEN getReposPage THEN returns cache without hitting network`() = runTest {
        val cache = fakeRepoCacheDataStore(
            CacheSnapshot(
                pages = mapOf(
                    PageKey(language = "kotlin", sort = "stars", page = 1).encode() to CachedPage(
                        items = listOf(sampleCachedRepo()),
                        nextPage = 2,
                        totalCount = 100,
                        cachedAtEpochSeconds = now.epochSecond - 60,
                    ),
                ),
            ),
        )
        val repository = GithubRepositoryImpl(api, cache, clock)

        val result = repository.getReposPage(language = "kotlin", sort = "stars", page = 1)

        assertThat(result).isInstanceOf(DataResult.Success::class.java)
        val success = result as DataResult.Success
        assertThat(success.fromCache).isTrue()
        assertThat(success.value.items).hasSize(1)
        coVerify(exactly = 0) { api.searchRepositories(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `GIVEN cache miss WHEN getReposPage THEN fetches network and writes through`() = runTest {
        val cache = fakeRepoCacheDataStore()
        coEvery { api.searchRepositories(any(), any(), any(), any(), any()) } returns
            sampleResponse(totalCount = 100, items = listOf(sampleRepoDto()))

        val repository = GithubRepositoryImpl(api, cache, clock)

        val result = repository.getReposPage(language = "kotlin", sort = "stars", page = 1)

        val success = result as DataResult.Success
        assertThat(success.fromCache).isFalse()
        assertThat(success.value.items).hasSize(1)

        // Cache was populated.
        val key = PageKey(language = "kotlin", sort = "stars", page = 1)
        assertThat(cache.getPage(key)).isNotNull()
    }

    @Test
    fun `GIVEN network failure with cache present WHEN getReposPage THEN falls back to cache`() = runTest {
        val cache = fakeRepoCacheDataStore(
            CacheSnapshot(
                pages = mapOf(
                    PageKey(language = "kotlin", sort = "stars", page = 1).encode() to CachedPage(
                        items = listOf(sampleCachedRepo()),
                        nextPage = null,
                        totalCount = 1,
                        // Stale to force a network attempt.
                        cachedAtEpochSeconds = now.epochSecond - 60 * 60,
                    ),
                ),
            ),
        )
        coEvery { api.searchRepositories(any(), any(), any(), any(), any()) } throws IOException("offline")

        val repository = GithubRepositoryImpl(api, cache, clock)

        val result = repository.getReposPage(language = "kotlin", sort = "stars", page = 1)

        val success = result as DataResult.Success
        assertThat(success.fromCache).isTrue()
        assertThat(success.value.items).hasSize(1)
    }

    @Test
    fun `GIVEN no cache WHEN network fails THEN returns Network failure`() = runTest {
        val cache = fakeRepoCacheDataStore()
        coEvery { api.searchRepositories(any(), any(), any(), any(), any()) } throws IOException("offline")

        val repository = GithubRepositoryImpl(api, cache, clock)

        val result = repository.getReposPage(language = "kotlin", sort = "stars", page = 1)

        assertThat(result).isInstanceOf(DataResult.Failure::class.java)
        val failure = result as DataResult.Failure
        assertThat(failure.error).isInstanceOf(DomainError.Network::class.java)
    }

    @Test
    fun `GIVEN 403 WHEN getReposPage THEN reports RateLimited`() = runTest {
        val cache = fakeRepoCacheDataStore()
        coEvery { api.searchRepositories(any(), any(), any(), any(), any()) } throws HttpException(
            Response.error<Any>(
                403,
                "rate limited".toResponseBody("text/plain".toMediaType()),
            ),
        )

        val repository = GithubRepositoryImpl(api, cache, clock)

        val result = repository.getReposPage(language = "kotlin", sort = "stars", page = 1)

        assertThat(result).isInstanceOf(DataResult.Failure::class.java)
        assertThat((result as DataResult.Failure).error).isInstanceOf(DomainError.RateLimited::class.java)
    }

    private fun sampleCachedRepo(): CachedRepo = CachedRepo(
        id = 1L,
        owner = "JetBrains",
        name = "kotlin",
        fullName = "JetBrains/kotlin",
        description = "language",
        ownerAvatarUrl = "",
        language = "Kotlin",
        stars = 1000,
    )

    private fun sampleRepoDto(): RepoSummaryDto = RepoSummaryDto(
        id = 1L,
        name = "kotlin",
        fullName = "JetBrains/kotlin",
        description = "language",
        owner = OwnerDto(login = "JetBrains", avatarUrl = ""),
        language = "Kotlin",
        stars = 1000,
    )

    private fun sampleResponse(totalCount: Int, items: List<RepoSummaryDto>): SearchReposResponseDto =
        SearchReposResponseDto(totalCount = totalCount, items = items)
}
