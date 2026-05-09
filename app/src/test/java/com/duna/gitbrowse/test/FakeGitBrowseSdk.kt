package com.duna.gitbrowse.test

import com.duna.gitbrowse.sdk.GitBrowseSdk
import com.duna.gitbrowse.sdk.model.ConnectionState
import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SdkError
import com.duna.gitbrowse.sdk.model.SdkResult
import com.duna.gitbrowse.sdk.model.SortOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

/**
 * In-memory fake of [GitBrowseSdk] for ViewModel tests.
 *
 * Tests script behaviour by setting [pages] / [details] before invoking
 * a ViewModel action.  Per agents/testing.md we use a fake (not a
 * mock) for our own SDK interface; only external boundaries inside the
 * SDK itself were mocked in the SDK-side tests.
 */
class FakeGitBrowseSdk : GitBrowseSdk {

    private val _connection = MutableStateFlow(ConnectionState.Connected)
    override val connectionState: StateFlow<ConnectionState> = _connection.asStateFlow()

    val pages: MutableMap<PageKey, SdkResult<RepoPage>> = mutableMapOf()
    val details: MutableMap<Pair<String, String>, SdkResult<RepoDetail>> = mutableMapOf()
    var refreshResult: SdkResult<Unit> = SdkResult.Success(Unit, fromCache = false)

    var getRepositoriesCalls: Int = 0
        private set
    var refreshCalls: Int = 0
        private set
    var getRepositoryDetailCalls: Int = 0
        private set

    override suspend fun getRepositories(
        language: String?,
        sort: SortOption,
        page: Int,
    ): SdkResult<RepoPage> {
        getRepositoriesCalls += 1
        return pages[PageKey(language, sort, page)]
            ?: SdkResult.Failure(SdkError.Unknown("no fake page for $language/$sort/$page"))
    }

    override suspend fun getRepositoryDetail(owner: String, name: String): SdkResult<RepoDetail> {
        getRepositoryDetailCalls += 1
        return details[owner to name]
            ?: SdkResult.Failure(SdkError.NotFound())
    }

    override suspend fun refresh(language: String?, sort: SortOption): SdkResult<Unit> {
        refreshCalls += 1
        return refreshResult
    }

    override fun shutdown() = Unit

    fun setConnectionState(state: ConnectionState) {
        _connection.value = state
    }

    data class PageKey(val language: String?, val sort: SortOption, val page: Int)
}

// --- Convenience constructors used by tests --------------------------

internal fun sampleRepo(id: Long, name: String = "repo-$id"): Repo = Repo(
    id = id,
    owner = "octocat",
    name = name,
    fullName = "octocat/$name",
    description = "sample $id",
    ownerAvatarUrl = "",
    language = "Kotlin",
    stars = 100 * id.toInt(),
)

internal fun sampleRepoDetail(owner: String = "octocat", name: String = "kotlin"): RepoDetail = RepoDetail(
    id = 1L,
    owner = owner,
    name = name,
    fullName = "$owner/$name",
    description = "sample",
    ownerAvatarUrl = "",
    htmlUrl = "",
    language = "Kotlin",
    stars = 1, forks = 1, watchers = 1, openIssues = 0,
    updatedAt = Instant.now(),
    pushedAt = null,
    defaultBranch = "main",
    license = null,
    topics = emptyList(),
)
