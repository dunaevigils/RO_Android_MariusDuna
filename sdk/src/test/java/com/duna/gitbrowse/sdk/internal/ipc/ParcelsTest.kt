package com.duna.gitbrowse.sdk.internal.ipc

import android.os.Parcel
import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SdkError
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

/**
 * Round-trip tests for the Parcelable wire types.  Robolectric gives
 * us a real `android.os.Parcel` on the JVM.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class ParcelsTest {

    @Test
    fun `GIVEN RepoParcel WHEN round-tripped through Parcel THEN equal to original`() {
        val original = RepoParcel.fromDomain(
            Repo(
                id = 7,
                owner = "JetBrains",
                name = "kotlin",
                fullName = "JetBrains/kotlin",
                description = "language",
                ownerAvatarUrl = "url",
                language = "Kotlin",
                stars = 47800,
            ),
        )

        val parcel = Parcel.obtain()
        original.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)
        val restored = RepoParcel.CREATOR.createFromParcel(parcel)
        parcel.recycle()

        assertThat(restored).isEqualTo(original)
    }

    @Test
    fun `GIVEN RepoPageParcel with null nextPage WHEN round-tripped THEN preserves null`() {
        val original = RepoPageParcel.fromDomain(
            RepoPage(items = emptyList(), page = 1, nextPage = null, totalCount = 0),
        )

        val parcel = Parcel.obtain()
        original.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)
        val restored = RepoPageParcel.CREATOR.createFromParcel(parcel)
        parcel.recycle()

        assertThat(restored.nextPage).isNull()
    }

    @Test
    fun `GIVEN RepoDetailParcel WHEN round-tripped THEN preserves Instant fields`() {
        val now = Instant.parse("2026-05-05T09:00:00Z")
        val original = RepoDetailParcel.fromDomain(
            RepoDetail(
                id = 7, owner = "JetBrains", name = "kotlin", fullName = "JetBrains/kotlin",
                description = null, ownerAvatarUrl = "", htmlUrl = "",
                language = "Kotlin", stars = 1, forks = 1, watchers = 1, openIssues = 0,
                updatedAt = now, pushedAt = null,
                defaultBranch = "master", license = null, topics = listOf("a", "b"),
            ),
        )

        val parcel = Parcel.obtain()
        original.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)
        val restored = RepoDetailParcel.CREATOR.createFromParcel(parcel)
        parcel.recycle()

        assertThat(restored).isEqualTo(original)
        assertThat(restored.toDomain().updatedAt).isEqualTo(now)
    }

    @Test
    fun `GIVEN SdkErrorParcel WHEN round-tripped THEN preserves kind and resetEpochSeconds`() {
        val original = SdkErrorParcel.fromDomain(
            SdkError.RateLimited(resetEpochSeconds = 1_700_000_000L),
        )

        val parcel = Parcel.obtain()
        original.writeToParcel(parcel, 0)
        parcel.setDataPosition(0)
        val restored = SdkErrorParcel.CREATOR.createFromParcel(parcel)
        parcel.recycle()

        assertThat(restored).isEqualTo(original)
        assertThat(restored.toDomain()).isInstanceOf(SdkError.RateLimited::class.java)
    }
}
