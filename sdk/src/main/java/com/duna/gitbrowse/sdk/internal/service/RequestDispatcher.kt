package com.duna.gitbrowse.sdk.internal.service

import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.DomainError
import com.duna.gitbrowse.sdk.internal.domain.usecase.GetRepoDetailUseCase
import com.duna.gitbrowse.sdk.internal.domain.usecase.GetReposPageUseCase
import com.duna.gitbrowse.sdk.internal.domain.usecase.RefreshFirstPageUseCase
import com.duna.gitbrowse.sdk.internal.ipc.RepoDetailParcel
import com.duna.gitbrowse.sdk.internal.ipc.RepoPageParcel
import com.duna.gitbrowse.sdk.internal.ipc.SdkErrorParcel
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SortOption

/**
 * Pure dispatcher between IPC requests and use cases.  Lifted out of
 * [RepoService] so it can be unit-tested without an Android Service.
 */
internal class RequestDispatcher(
    private val getReposPage: GetReposPageUseCase,
    private val getRepoDetail: GetRepoDetailUseCase,
    private val refreshFirstPage: RefreshFirstPageUseCase,
) {

    suspend fun handleGetReposPage(
        language: String?,
        sort: String,
        page: Int,
    ): IpcResult<RepoPageParcel> {
        val sortOption = SortOption.entries.firstOrNull { it.apiValue == sort } ?: SortOption.Stars
        return getReposPage(language, sortOption, page)
            .toIpcResult { RepoPageParcel.fromDomain(it) }
    }

    suspend fun handleGetRepoDetail(
        owner: String,
        name: String,
    ): IpcResult<RepoDetailParcel> = getRepoDetail(owner, name)
        .toIpcResult { RepoDetailParcel.fromDomain(it) }

    suspend fun handleRefresh(
        language: String?,
        sort: String,
    ): IpcResult<Unit> {
        val sortOption = SortOption.entries.firstOrNull { it.apiValue == sort } ?: SortOption.Stars
        return refreshFirstPage(language, sortOption)
            .toIpcResult { it }
    }
}

/**
 * Internal envelope returned by the dispatcher; carries either a
 * Parcelable success payload (with a `fromCache` flag) or a typed
 * [SdkErrorParcel].  The IncomingHandler turns this into a Bundle.
 */
internal sealed interface IpcResult<out T> {
    data class Success<T>(val value: T, val fromCache: Boolean) : IpcResult<T>
    data class Failure(val error: SdkErrorParcel) : IpcResult<Nothing>
}

private inline fun <T, R> DataResult<T>.toIpcResult(transform: (T) -> R): IpcResult<R> = when (this) {
    is DataResult.Success -> IpcResult.Success(transform(value), fromCache)
    is DataResult.Failure -> IpcResult.Failure(error.toParcel())
}

private fun DomainError.toParcel(): SdkErrorParcel = when (this) {
    is DomainError.Network -> SdkErrorParcel(SdkErrorParcel.Kind.Network, message)
    is DomainError.RateLimited -> SdkErrorParcel(SdkErrorParcel.Kind.RateLimited, message, resetEpochSeconds)
    is DomainError.NotFound -> SdkErrorParcel(SdkErrorParcel.Kind.NotFound, message)
    is DomainError.Unknown -> SdkErrorParcel(SdkErrorParcel.Kind.Unknown, message)
}

/** Convenience for `RepoDetail` (only used by tests). */
@Suppress("unused")
internal fun RepoDetail.signature(): String = "$owner/$name"

/** Convenience for `RepoPage` (only used by tests). */
@Suppress("unused")
internal fun RepoPage.signature(): String = "page=$page,size=${items.size}"
