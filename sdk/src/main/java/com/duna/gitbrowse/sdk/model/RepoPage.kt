package com.duna.gitbrowse.sdk.model

/**
 * One page of repositories returned by [com.duna.gitbrowse.sdk.GitBrowseSdk.getRepositories].
 *
 * `nextPage` is `null` when the SDK can guarantee the user has reached
 * the end of the result set (either because GitHub returned fewer than
 * a full page or because we've hit the search API's 1 000 result cap).
 */
data class RepoPage(
    val items: List<Repo>,
    val page: Int,
    val nextPage: Int?,
    val totalCount: Int,
)
