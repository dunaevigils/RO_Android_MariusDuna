package com.duna.gitbrowse.sdk.internal.data.remote

import com.duna.gitbrowse.sdk.internal.data.remote.dto.LicenseDto
import com.duna.gitbrowse.sdk.internal.data.remote.dto.OwnerDto
import com.duna.gitbrowse.sdk.internal.data.remote.dto.RepoDetailDto
import com.duna.gitbrowse.sdk.internal.data.remote.dto.RepoSummaryDto
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant

class RemoteMappersTest {

    @Test
    fun `GIVEN RepoSummaryDto WHEN toDomain THEN copies all fields`() {
        val dto = RepoSummaryDto(
            id = 7,
            name = "kotlin",
            fullName = "JetBrains/kotlin",
            description = "language",
            owner = OwnerDto(login = "JetBrains", avatarUrl = "https://example.com/avatar.png"),
            language = "Kotlin",
            stars = 47800,
        )

        val domain = dto.toDomain()

        assertThat(domain.id).isEqualTo(7L)
        assertThat(domain.owner).isEqualTo("JetBrains")
        assertThat(domain.fullName).isEqualTo("JetBrains/kotlin")
        assertThat(domain.ownerAvatarUrl).isEqualTo("https://example.com/avatar.png")
        assertThat(domain.stars).isEqualTo(47800)
    }

    @Test
    fun `GIVEN RepoDetailDto with valid timestamps WHEN toDomain THEN parses Instants`() {
        val dto = RepoDetailDto(
            id = 7,
            name = "kotlin",
            fullName = "JetBrains/kotlin",
            owner = OwnerDto(login = "JetBrains", avatarUrl = ""),
            htmlUrl = "https://github.com/JetBrains/kotlin",
            updatedAt = "2026-01-01T00:00:00Z",
            pushedAt = "2026-02-02T03:04:05Z",
            license = LicenseDto(name = "Apache 2.0", spdxId = "Apache-2.0"),
            topics = listOf("kotlin", "compiler"),
        )

        val domain = dto.toDomain()

        assertThat(domain.updatedAt).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"))
        assertThat(domain.pushedAt).isEqualTo(Instant.parse("2026-02-02T03:04:05Z"))
        assertThat(domain.license).isEqualTo("Apache-2.0")
        assertThat(domain.topics).containsExactly("kotlin", "compiler")
    }

    @Test
    fun `GIVEN RepoDetailDto with garbage timestamp WHEN toDomain THEN falls back to EPOCH`() {
        val dto = RepoDetailDto(
            id = 7, name = "kotlin", fullName = "JetBrains/kotlin",
            owner = OwnerDto(login = "JetBrains", avatarUrl = ""),
            htmlUrl = "", updatedAt = "not-a-date",
        )

        val domain = dto.toDomain()

        assertThat(domain.updatedAt).isEqualTo(Instant.EPOCH)
        assertThat(domain.pushedAt).isNull()
    }
}
