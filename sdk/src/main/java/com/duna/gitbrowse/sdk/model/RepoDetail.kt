package com.duna.gitbrowse.sdk.model

import java.time.Instant

/**
 * Full repository payload shown on the details screen.  Includes the
 * statistics the brief calls for plus a few extras that come for free
 * from the GET /repos/{owner}/{repo} endpoint.
 */
data class RepoDetail(
    val id: Long,
    val owner: String,
    val name: String,
    val fullName: String,
    val description: String?,
    val ownerAvatarUrl: String,
    val htmlUrl: String,
    val language: String?,
    val stars: Int,
    val forks: Int,
    val watchers: Int,
    val openIssues: Int,
    val updatedAt: Instant,
    val pushedAt: Instant?,
    val defaultBranch: String?,
    val license: String?,
    val topics: List<String>,
)
