package com.duna.gitbrowse.sdk.internal.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * GitHub Search Repositories response (subset).
 * https://docs.github.com/en/rest/search/search#search-repositories
 */
@Serializable
internal data class SearchReposResponseDto(
    @SerialName("total_count") val totalCount: Int,
    @SerialName("incomplete_results") val incompleteResults: Boolean = false,
    val items: List<RepoSummaryDto>,
)

@Serializable
internal data class RepoSummaryDto(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val description: String? = null,
    val owner: OwnerDto,
    val language: String? = null,
    @SerialName("stargazers_count") val stars: Int = 0,
)

@Serializable
internal data class OwnerDto(
    val login: String,
    @SerialName("avatar_url") val avatarUrl: String,
)
