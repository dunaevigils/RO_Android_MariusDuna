package com.duna.gitbrowse.sdk.model

/**
 * Compact representation of a public GitHub repository as used by the
 * repositories grid.  Designed to be cheap to render: only the fields
 * needed for the card are present.
 */
data class Repo(
    val id: Long,
    val owner: String,
    val name: String,
    val fullName: String,
    val description: String?,
    val ownerAvatarUrl: String,
    val language: String?,
    val stars: Int,
)
