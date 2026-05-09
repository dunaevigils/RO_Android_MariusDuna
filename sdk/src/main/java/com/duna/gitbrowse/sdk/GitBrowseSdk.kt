package com.duna.gitbrowse.sdk

import android.content.Context
import com.duna.gitbrowse.sdk.internal.client.GitBrowseSdkImpl
import com.duna.gitbrowse.sdk.model.ConnectionState
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SdkResult
import com.duna.gitbrowse.sdk.model.SortOption
import kotlinx.coroutines.flow.StateFlow

/**
 * Public entry point of the GitBrowse SDK.
 *
 * The SDK isolates the entire data pipeline (Retrofit, DataStore,
 * WorkManager) behind a single suspending interface.  Internally the
 * implementation binds to a [Service] in a separate process so that:
 *  - the UI process never loads heavy data libraries,
 *  - a crash in the data pipeline does not take the UI down,
 *  - the business layer can be reused or replaced without touching
 *    consumer code.
 *
 * Obtain an instance through [create]; the returned object is a
 * process-wide singleton tied to `Context.applicationContext`.
 */
interface GitBrowseSdk {

    /**
     * Live state of the underlying bound service.  The UI should wait
     * for [ConnectionState.Connected] before issuing requests; calls
     * made earlier will return [com.duna.gitbrowse.sdk.model.SdkError.NotConnected].
     */
    val connectionState: StateFlow<ConnectionState>

    /**
     * Fetch a page of public repositories.
     *
     * @param language Optional GitHub language filter (case-insensitive,
     *   e.g. `"kotlin"`).  When null a default seed query is used so the
     *   user always sees something on first launch.
     * @param sort     Sort field; see [SortOption].
     * @param page     1-based page number.  GitHub Search caps at page 34
     *   (≈1 000 results); the SDK reports `nextPage = null` once that
     *   ceiling is reached.
     */
    suspend fun getRepositories(
        language: String? = null,
        sort: SortOption = SortOption.Stars,
        page: Int = 1,
    ): SdkResult<RepoPage>

    /**
     * Fetch the full details for a single repository.  Returns cached
     * data first if available; if the network fetch then succeeds the
     * cache is silently refreshed in the background for next time.
     */
    suspend fun getRepositoryDetail(
        owner: String,
        name: String,
    ): SdkResult<RepoDetail>

    /**
     * Force-refresh the first page of the given query, bypassing the
     * freshness check.  Used by pull-to-refresh.
     */
    suspend fun refresh(
        language: String? = null,
        sort: SortOption = SortOption.Stars,
    ): SdkResult<Unit>

    /**
     * Tear down the SDK and unbind from its backing service.  Optional
     * — the SDK also unbinds itself when the host process exits.
     */
    fun shutdown()

    companion object {
        /**
         * Returns the process-wide SDK singleton.  Safe to call from any
         * thread; backed by a double-checked-locked instance keyed on
         * `context.applicationContext`.
         */
        @JvmStatic
        fun create(context: Context): GitBrowseSdk = GitBrowseSdkImpl.getInstance(context)
    }
}
