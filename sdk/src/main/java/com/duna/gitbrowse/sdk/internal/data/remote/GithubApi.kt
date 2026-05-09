package com.duna.gitbrowse.sdk.internal.data.remote

import com.duna.gitbrowse.sdk.internal.data.remote.dto.RepoDetailDto
import com.duna.gitbrowse.sdk.internal.data.remote.dto.SearchReposResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit binding for the (small) subset of the GitHub REST API the
 * SDK consumes.  All endpoints are read-only and work without
 * authentication, but rate limits are dramatically more generous when
 * a token is provided via [com.duna.gitbrowse.sdk.BuildConfig.GITHUB_TOKEN].
 */
internal interface GithubApi {

    /**
     * Search public repositories.
     *
     * @param q         GitHub search qualifier string, e.g. `language:kotlin`.
     * @param sort      `stars`, `forks` or `updated`.
     * @param order     `desc` (default) or `asc`.
     * @param page      1-based page index.
     * @param perPage   Page size (max 100; we use 30 by default).
     */
    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") q: String,
        @Query("sort") sort: String,
        @Query("order") order: String = "desc",
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = DEFAULT_PAGE_SIZE,
    ): SearchReposResponseDto

    @GET("repos/{owner}/{repo}")
    suspend fun getRepository(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): RepoDetailDto

    companion object {
        const val DEFAULT_PAGE_SIZE: Int = 30

        /** Search API ceiling: GitHub returns at most 1 000 results. */
        const val MAX_SEARCH_RESULTS: Int = 1_000
    }
}
