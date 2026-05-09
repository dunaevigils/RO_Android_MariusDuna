package com.duna.gitbrowse.sdk.internal.data.cache

import kotlinx.serialization.Serializable

/**
 * Composite key under which a single page of search results is stored.
 *
 * Encoded as `language|sort|page` so it can be used as a string key in
 * the on-disk JSON map without needing a separate index.
 */
@Serializable
internal data class PageKey(
    val language: String,
    val sort: String,
    val page: Int,
) {
    fun encode(): String = "${language.lowercase()}|$sort|$page"

    companion object {
        const val NO_LANGUAGE: String = ""
    }
}

/**
 * On-disk envelope for a cached page.  We store the cache timestamp so
 * the repository can decide to revalidate against the network.
 */
@Serializable
internal data class CachedPage(
    val items: List<CachedRepo>,
    val nextPage: Int?,
    val totalCount: Int,
    val cachedAtEpochSeconds: Long,
)

@Serializable
internal data class CachedRepo(
    val id: Long,
    val owner: String,
    val name: String,
    val fullName: String,
    val description: String?,
    val ownerAvatarUrl: String,
    val language: String?,
    val stars: Int,
)

@Serializable
internal data class CachedRepoDetail(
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
    val updatedAtEpochSeconds: Long,
    val pushedAtEpochSeconds: Long?,
    val defaultBranch: String?,
    val license: String?,
    val topics: List<String>,
    val cachedAtEpochSeconds: Long,
)

/** Top-level on-disk shape for the cache file. */
@Serializable
internal data class CacheSnapshot(
    val pages: Map<String, CachedPage> = emptyMap(),
    val details: Map<String, CachedRepoDetail> = emptyMap(),
) {
    companion object {
        val EMPTY: CacheSnapshot = CacheSnapshot()
    }
}
