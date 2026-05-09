package com.duna.gitbrowse.sdk.internal.data.repository

import com.duna.gitbrowse.sdk.internal.data.cache.CachedPage
import com.duna.gitbrowse.sdk.internal.data.cache.PageKey
import com.duna.gitbrowse.sdk.internal.data.cache.RepoCacheDataStore
import com.duna.gitbrowse.sdk.internal.data.cache.toCached
import com.duna.gitbrowse.sdk.internal.data.cache.toDomain
import com.duna.gitbrowse.sdk.internal.data.remote.GithubApi
import com.duna.gitbrowse.sdk.internal.data.remote.toDomain
import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.DomainError
import com.duna.gitbrowse.sdk.internal.domain.GithubRepository
import com.duna.gitbrowse.sdk.internal.domain.QueryBuilder
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import kotlin.math.min

/**
 * Coordinates the [RepoCacheDataStore] (offline source of truth) and
 * the [GithubApi] (network).  The strategy is:
 *
 *  1. Read the cached page if present.
 *  2. If the cache is fresh, return it immediately and skip network.
 *  3. Otherwise fetch from the network, write through to the cache,
 *     and return the fresh data.
 *  4. If the network fails but cached data exists, fall back to cache.
 *
 * Errors are reported as [DataResult.Failure]; we never throw across
 * this boundary because the IPC layer needs structured failures.
 */
internal class GithubRepositoryImpl(
    private val api: GithubApi,
    private val cache: RepoCacheDataStore,
    private val clock: Clock,
) : GithubRepository {

    override suspend fun getReposPage(
        language: String?,
        sort: String,
        page: Int,
    ): DataResult<RepoPage> {
        val key = PageKey(
            language = language ?: PageKey.NO_LANGUAGE,
            sort = sort,
            page = page,
        )

        val cached = cache.getPage(key)
        if (cached != null && isFresh(cached.cachedAtEpochSeconds)) {
            return DataResult.Success(cached.toRepoPage(page), fromCache = true)
        }

        return fetchAndCachePage(key, language, sort, page, fallback = cached)
    }

    override suspend fun getRepoDetail(
        owner: String,
        name: String,
    ): DataResult<RepoDetail> {
        val cached = cache.getDetail(owner, name)
        val cachedDomain = cached?.toDomain()

        return try {
            val fresh = api.getRepository(owner, name).toDomain()
            cache.putDetail(owner, name, fresh.toCached(clock.instant()))
            DataResult.Success(fresh, fromCache = false)
        } catch (e: HttpException) {
            val domainErr = mapHttp(e)
            if (cachedDomain != null && domainErr !is DomainError.NotFound) {
                DataResult.Success(cachedDomain, fromCache = true)
            } else {
                DataResult.Failure(domainErr)
            }
        } catch (e: IOException) {
            if (cachedDomain != null) {
                DataResult.Success(cachedDomain, fromCache = true)
            } else {
                DataResult.Failure(DomainError.Network(e.message ?: "Network error"))
            }
        } catch (e: Exception) {
            DataResult.Failure(DomainError.Unknown(e.message ?: "Unknown error"))
        }
    }

    override suspend fun refreshFirstPage(
        language: String?,
        sort: String,
    ): DataResult<Unit> {
        val key = PageKey(
            language = language ?: PageKey.NO_LANGUAGE,
            sort = sort,
            page = 1,
        )
        return when (val r = fetchAndCachePage(key, language, sort, page = 1, fallback = null)) {
            is DataResult.Success -> DataResult.Success(Unit, r.fromCache)
            is DataResult.Failure -> r
        }
    }

    private suspend fun fetchAndCachePage(
        key: PageKey,
        language: String?,
        sort: String,
        page: Int,
        fallback: CachedPage?,
    ): DataResult<RepoPage> {
        return try {
            val response = api.searchRepositories(
                q = QueryBuilder.build(language),
                sort = sort,
                page = page,
                perPage = GithubApi.DEFAULT_PAGE_SIZE,
            )

            val items = response.items.map { it.toDomain() }
            val effectiveTotal = min(response.totalCount, GithubApi.MAX_SEARCH_RESULTS)
            val nextPage = computeNextPage(page, items.size, effectiveTotal)

            val cachedPage = CachedPage(
                items = items.map { it.toCached() },
                nextPage = nextPage,
                totalCount = effectiveTotal,
                cachedAtEpochSeconds = clock.instant().epochSecond,
            )
            cache.putPage(key, cachedPage)

            DataResult.Success(
                value = RepoPage(items, page, nextPage, effectiveTotal),
                fromCache = false,
            )
        } catch (e: HttpException) {
            val err = mapHttp(e)
            fallback?.toRepoPageOrNull(page)?.let { DataResult.Success(it, fromCache = true) }
                ?: DataResult.Failure(err)
        } catch (e: IOException) {
            fallback?.toRepoPageOrNull(page)?.let { DataResult.Success(it, fromCache = true) }
                ?: DataResult.Failure(DomainError.Network(e.message ?: "Network error"))
        } catch (e: Exception) {
            DataResult.Failure(DomainError.Unknown(e.message ?: "Unknown error"))
        }
    }

    private fun isFresh(cachedAtEpochSeconds: Long): Boolean {
        val age = clock.instant().epochSecond - cachedAtEpochSeconds
        return age in 0..FRESHNESS_WINDOW_SECONDS
    }

    private fun mapHttp(e: HttpException): DomainError = when (e.code()) {
        404 -> DomainError.NotFound()
        403 -> {
            val reset = e.response()?.headers()?.get("X-RateLimit-Reset")?.toLongOrNull()
            DomainError.RateLimited(reset)
        }
        in 500..599 -> DomainError.Unknown("Server error ${e.code()}")
        else -> DomainError.Unknown("HTTP ${e.code()}")
    }

    private fun CachedPage.toRepoPage(page: Int): RepoPage = RepoPage(
        items = items.map { it.toDomain() },
        page = page,
        nextPage = nextPage,
        totalCount = totalCount,
    )

    private fun CachedPage.toRepoPageOrNull(page: Int): RepoPage? =
        toRepoPage(page).takeIf { items.isNotEmpty() }

    private fun computeNextPage(currentPage: Int, returned: Int, totalCount: Int): Int? {
        if (returned < GithubApi.DEFAULT_PAGE_SIZE) return null
        val nextStart = currentPage * GithubApi.DEFAULT_PAGE_SIZE
        if (nextStart >= totalCount) return null
        if (nextStart >= GithubApi.MAX_SEARCH_RESULTS) return null
        return currentPage + 1
    }

    private companion object {
        /** How long we treat a cached page as fresh (5 minutes). */
        const val FRESHNESS_WINDOW_SECONDS: Long = 5 * 60
    }
}
