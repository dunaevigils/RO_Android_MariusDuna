package com.duna.gitbrowse.sdk.internal.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * GitHub repository (subset) returned by GET /repos/{owner}/{repo}.
 * https://docs.github.com/en/rest/repos/repos#get-a-repository
 */
@Serializable
internal data class RepoDetailDto(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val description: String? = null,
    val owner: OwnerDto,
    @SerialName("html_url") val htmlUrl: String,
    val language: String? = null,
    @SerialName("stargazers_count") val stars: Int = 0,
    @SerialName("forks_count") val forks: Int = 0,
    @SerialName("watchers_count") val watchers: Int = 0,
    @SerialName("open_issues_count") val openIssues: Int = 0,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("pushed_at") val pushedAt: String? = null,
    @SerialName("default_branch") val defaultBranch: String? = null,
    val license: LicenseDto? = null,
    val topics: List<String> = emptyList(),
)

@Serializable
internal data class LicenseDto(
    val name: String? = null,
    @SerialName("spdx_id") val spdxId: String? = null,
)
