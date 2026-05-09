package com.duna.gitbrowse.sdk.internal.client

import android.annotation.SuppressLint
import android.content.Context
import com.duna.gitbrowse.sdk.GitBrowseSdk
import com.duna.gitbrowse.sdk.model.ConnectionState
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SdkResult
import com.duna.gitbrowse.sdk.model.SortOption
import kotlinx.coroutines.flow.StateFlow

/**
 * Concrete [GitBrowseSdk].  Process-wide singleton; the public
 * [GitBrowseSdk.create] factory delegates here.
 *
 * Construction is intentionally not done through Hilt: consumers must
 * be able to obtain the SDK without participating in our DI graph.
 * App-side Hilt then exposes the instance via a tiny @Provides binding.
 */
internal class GitBrowseSdkImpl private constructor(
    context: Context,
) : GitBrowseSdk {

    private val client = RepoServiceClient(context.applicationContext)

    init {
        client.ensureBound()
    }

    override val connectionState: StateFlow<ConnectionState> = client.connectionState

    override suspend fun getRepositories(
        language: String?,
        sort: SortOption,
        page: Int,
    ): SdkResult<RepoPage> = client.getRepos(language, sort.apiValue, page)

    override suspend fun getRepositoryDetail(
        owner: String,
        name: String,
    ): SdkResult<RepoDetail> = client.getDetail(owner, name)

    override suspend fun refresh(
        language: String?,
        sort: SortOption,
    ): SdkResult<Unit> = client.refresh(language, sort.apiValue)

    override fun shutdown() {
        client.shutdown()
    }

    companion object {

        @SuppressLint("StaticFieldLeak") // We hold the application context only.
        @Volatile
        private var instance: GitBrowseSdkImpl? = null

        fun getInstance(context: Context): GitBrowseSdkImpl {
            return instance ?: synchronized(this) {
                instance ?: GitBrowseSdkImpl(context.applicationContext).also { instance = it }
            }
        }
    }
}
