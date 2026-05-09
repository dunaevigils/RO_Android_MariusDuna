package com.duna.gitbrowse.sdk.internal.data.cache

import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class CacheMappersTest {

    @Test
    fun `GIVEN Repo WHEN toCached and back THEN equal to original`() {
        val original = Repo(
            id = 7, owner = "JetBrains", name = "kotlin",
            fullName = "JetBrains/kotlin", description = "language",
            ownerAvatarUrl = "url", language = "Kotlin", stars = 100,
        )

        val roundTripped = original.toCached().toDomain()

        assertThat(roundTripped).isEqualTo(original)
    }

    @Test
    fun `GIVEN RepoDetail WHEN toCached and back THEN preserves Instants`() {
        val now = Instant.parse("2026-05-05T09:00:00Z")
        val original = RepoDetail(
            id = 7, owner = "JetBrains", name = "kotlin", fullName = "JetBrains/kotlin",
            description = "language", ownerAvatarUrl = "", htmlUrl = "",
            language = "Kotlin", stars = 1, forks = 1, watchers = 1, openIssues = 0,
            updatedAt = now, pushedAt = now.minusSeconds(60),
            defaultBranch = "master", license = "Apache-2.0", topics = listOf("kotlin"),
        )

        val roundTripped = original.toCached(now).toDomain()

        assertThat(roundTripped).isEqualTo(original)
    }
}
