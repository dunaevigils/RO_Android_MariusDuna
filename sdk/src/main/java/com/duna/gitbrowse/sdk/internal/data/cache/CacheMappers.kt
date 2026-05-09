package com.duna.gitbrowse.sdk.internal.data.cache

import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.RepoDetail
import java.time.Instant

internal fun Repo.toCached(): CachedRepo = CachedRepo(
    id = id,
    owner = owner,
    name = name,
    fullName = fullName,
    description = description,
    ownerAvatarUrl = ownerAvatarUrl,
    language = language,
    stars = stars,
)

internal fun CachedRepo.toDomain(): Repo = Repo(
    id = id,
    owner = owner,
    name = name,
    fullName = fullName,
    description = description,
    ownerAvatarUrl = ownerAvatarUrl,
    language = language,
    stars = stars,
)

internal fun RepoDetail.toCached(cachedAt: Instant): CachedRepoDetail = CachedRepoDetail(
    id = id,
    owner = owner,
    name = name,
    fullName = fullName,
    description = description,
    ownerAvatarUrl = ownerAvatarUrl,
    htmlUrl = htmlUrl,
    language = language,
    stars = stars,
    forks = forks,
    watchers = watchers,
    openIssues = openIssues,
    updatedAtEpochSeconds = updatedAt.epochSecond,
    pushedAtEpochSeconds = pushedAt?.epochSecond,
    defaultBranch = defaultBranch,
    license = license,
    topics = topics,
    cachedAtEpochSeconds = cachedAt.epochSecond,
)

internal fun CachedRepoDetail.toDomain(): RepoDetail = RepoDetail(
    id = id,
    owner = owner,
    name = name,
    fullName = fullName,
    description = description,
    ownerAvatarUrl = ownerAvatarUrl,
    htmlUrl = htmlUrl,
    language = language,
    stars = stars,
    forks = forks,
    watchers = watchers,
    openIssues = openIssues,
    updatedAt = Instant.ofEpochSecond(updatedAtEpochSeconds),
    pushedAt = pushedAtEpochSeconds?.let { Instant.ofEpochSecond(it) },
    defaultBranch = defaultBranch,
    license = license,
    topics = topics,
)
