package com.duna.gitbrowse.sdk.internal.data.remote

import com.duna.gitbrowse.sdk.internal.data.remote.dto.RepoDetailDto
import com.duna.gitbrowse.sdk.internal.data.remote.dto.RepoSummaryDto
import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.RepoDetail
import java.time.Instant
import java.time.format.DateTimeParseException

/**
 * Pure DTO -> domain conversions.  Kept as top-level functions (and
 * internal) so they can be exercised directly from unit tests without
 * spinning up Retrofit.
 */

internal fun RepoSummaryDto.toDomain(): Repo = Repo(
    id = id,
    owner = owner.login,
    name = name,
    fullName = fullName,
    description = description,
    ownerAvatarUrl = owner.avatarUrl,
    language = language,
    stars = stars,
)

internal fun RepoDetailDto.toDomain(): RepoDetail = RepoDetail(
    id = id,
    owner = owner.login,
    name = name,
    fullName = fullName,
    description = description,
    ownerAvatarUrl = owner.avatarUrl,
    htmlUrl = htmlUrl,
    language = language,
    stars = stars,
    forks = forks,
    watchers = watchers,
    openIssues = openIssues,
    updatedAt = parseInstantOrNow(updatedAt),
    pushedAt = pushedAt?.let(::parseInstantOrNull),
    defaultBranch = defaultBranch,
    license = license?.spdxId ?: license?.name,
    topics = topics,
)

private fun parseInstantOrNow(raw: String): Instant = try {
    Instant.parse(raw)
} catch (_: DateTimeParseException) {
    Instant.EPOCH
}

private fun parseInstantOrNull(raw: String): Instant? = try {
    Instant.parse(raw)
} catch (_: DateTimeParseException) {
    null
}
