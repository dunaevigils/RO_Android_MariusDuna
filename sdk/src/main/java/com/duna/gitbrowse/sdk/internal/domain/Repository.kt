package com.duna.gitbrowse.sdk.internal.domain

import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage

/**
 * Domain-facing contract over the data layer.  Use cases depend on
 * this interface, not on the concrete `GithubRepositoryImpl`, so they
 * can be unit tested with a fake.
 *
 * All methods return [DataResult] rather than throwing, so callers can
 * branch on cache vs network without unwrapping exceptions.
 */
internal interface GithubRepository {

    suspend fun getReposPage(
        language: String?,
        sort: String,
        page: Int,
    ): DataResult<RepoPage>

    suspend fun getRepoDetail(
        owner: String,
        name: String,
    ): DataResult<RepoDetail>

    suspend fun refreshFirstPage(
        language: String?,
        sort: String,
    ): DataResult<Unit>
}

/**
 * Internal counterpart to the public [com.duna.gitbrowse.sdk.model.SdkResult].
 * Lives in the domain layer so the data layer can build it without
 * depending on the SDK's public package; the service then maps it
 * across the IPC boundary into [com.duna.gitbrowse.sdk.model.SdkResult].
 */
internal sealed interface DataResult<out T> {

    data class Success<T>(
        val value: T,
        val fromCache: Boolean,
    ) : DataResult<T>

    data class Failure(
        val error: DomainError,
    ) : DataResult<Nothing>
}

internal sealed interface DomainError {
    val message: String

    data class Network(override val message: String) : DomainError
    data class RateLimited(
        val resetEpochSeconds: Long?,
        override val message: String = "GitHub rate limit reached",
    ) : DomainError

    data class NotFound(override val message: String = "Not found") : DomainError
    data class Unknown(override val message: String) : DomainError
}
