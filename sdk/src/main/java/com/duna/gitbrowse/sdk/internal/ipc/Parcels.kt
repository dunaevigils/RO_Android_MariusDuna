package com.duna.gitbrowse.sdk.internal.ipc

import android.os.Parcel
import android.os.Parcelable
import com.duna.gitbrowse.sdk.model.Repo
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SdkError
import java.time.Instant

/**
 * Parcelable mirrors of the SDK's public domain models.  Kept internal
 * so we can evolve the wire format independently of the public API.
 *
 * `Parcelable` is implemented by hand (rather than via `@Parcelize`)
 * to avoid pulling in the kotlin-parcelize compiler plugin under
 * AGP 9's built-in Kotlin path; the surface area is small enough that
 * the bookkeeping is manageable and gives us total control over null
 * handling.
 */

internal data class RepoParcel(
    val id: Long,
    val owner: String,
    val name: String,
    val fullName: String,
    val description: String?,
    val ownerAvatarUrl: String,
    val language: String?,
    val stars: Int,
) : Parcelable {

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeLong(id)
        dest.writeString(owner)
        dest.writeString(name)
        dest.writeString(fullName)
        dest.writeString(description)
        dest.writeString(ownerAvatarUrl)
        dest.writeString(language)
        dest.writeInt(stars)
    }

    fun toDomain(): Repo = Repo(
        id = id,
        owner = owner,
        name = name,
        fullName = fullName,
        description = description,
        ownerAvatarUrl = ownerAvatarUrl,
        language = language,
        stars = stars,
    )

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<RepoParcel> = object : Parcelable.Creator<RepoParcel> {
            override fun createFromParcel(source: Parcel): RepoParcel = RepoParcel(
                id = source.readLong(),
                owner = source.readString().orEmpty(),
                name = source.readString().orEmpty(),
                fullName = source.readString().orEmpty(),
                description = source.readString(),
                ownerAvatarUrl = source.readString().orEmpty(),
                language = source.readString(),
                stars = source.readInt(),
            )

            override fun newArray(size: Int): Array<RepoParcel?> = arrayOfNulls(size)
        }

        fun fromDomain(repo: Repo): RepoParcel = RepoParcel(
            id = repo.id,
            owner = repo.owner,
            name = repo.name,
            fullName = repo.fullName,
            description = repo.description,
            ownerAvatarUrl = repo.ownerAvatarUrl,
            language = repo.language,
            stars = repo.stars,
        )
    }
}

internal data class RepoPageParcel(
    val items: List<RepoParcel>,
    val page: Int,
    val nextPage: Int?,
    val totalCount: Int,
) : Parcelable {

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeTypedList(items)
        dest.writeInt(page)
        dest.writeBoxedInt(nextPage)
        dest.writeInt(totalCount)
    }

    fun toDomain(): RepoPage = RepoPage(
        items = items.map { it.toDomain() },
        page = page,
        nextPage = nextPage,
        totalCount = totalCount,
    )

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<RepoPageParcel> = object : Parcelable.Creator<RepoPageParcel> {
            override fun createFromParcel(source: Parcel): RepoPageParcel = RepoPageParcel(
                items = source.createTypedArrayList(RepoParcel.CREATOR).orEmpty(),
                page = source.readInt(),
                nextPage = source.readBoxedInt(),
                totalCount = source.readInt(),
            )

            override fun newArray(size: Int): Array<RepoPageParcel?> = arrayOfNulls(size)
        }

        fun fromDomain(page: RepoPage): RepoPageParcel = RepoPageParcel(
            items = page.items.map { RepoParcel.fromDomain(it) },
            page = page.page,
            nextPage = page.nextPage,
            totalCount = page.totalCount,
        )
    }
}

internal data class RepoDetailParcel(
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
) : Parcelable {

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeLong(id)
        dest.writeString(owner)
        dest.writeString(name)
        dest.writeString(fullName)
        dest.writeString(description)
        dest.writeString(ownerAvatarUrl)
        dest.writeString(htmlUrl)
        dest.writeString(language)
        dest.writeInt(stars)
        dest.writeInt(forks)
        dest.writeInt(watchers)
        dest.writeInt(openIssues)
        dest.writeLong(updatedAtEpochSeconds)
        dest.writeBoxedLong(pushedAtEpochSeconds)
        dest.writeString(defaultBranch)
        dest.writeString(license)
        dest.writeStringList(topics)
    }

    fun toDomain(): RepoDetail = RepoDetail(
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

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<RepoDetailParcel> = object : Parcelable.Creator<RepoDetailParcel> {
            override fun createFromParcel(source: Parcel): RepoDetailParcel = RepoDetailParcel(
                id = source.readLong(),
                owner = source.readString().orEmpty(),
                name = source.readString().orEmpty(),
                fullName = source.readString().orEmpty(),
                description = source.readString(),
                ownerAvatarUrl = source.readString().orEmpty(),
                htmlUrl = source.readString().orEmpty(),
                language = source.readString(),
                stars = source.readInt(),
                forks = source.readInt(),
                watchers = source.readInt(),
                openIssues = source.readInt(),
                updatedAtEpochSeconds = source.readLong(),
                pushedAtEpochSeconds = source.readBoxedLong(),
                defaultBranch = source.readString(),
                license = source.readString(),
                topics = source.createStringArrayList().orEmpty(),
            )

            override fun newArray(size: Int): Array<RepoDetailParcel?> = arrayOfNulls(size)
        }

        fun fromDomain(detail: RepoDetail): RepoDetailParcel = RepoDetailParcel(
            id = detail.id,
            owner = detail.owner,
            name = detail.name,
            fullName = detail.fullName,
            description = detail.description,
            ownerAvatarUrl = detail.ownerAvatarUrl,
            htmlUrl = detail.htmlUrl,
            language = detail.language,
            stars = detail.stars,
            forks = detail.forks,
            watchers = detail.watchers,
            openIssues = detail.openIssues,
            updatedAtEpochSeconds = detail.updatedAt.epochSecond,
            pushedAtEpochSeconds = detail.pushedAt?.epochSecond,
            defaultBranch = detail.defaultBranch,
            license = detail.license,
            topics = detail.topics,
        )
    }
}

/**
 * Parcelable representation of [SdkError].  We tag the kind so the
 * client can rebuild the original sealed subtype after IPC.
 */
internal data class SdkErrorParcel(
    val kind: Kind,
    val message: String,
    val resetEpochSeconds: Long? = null,
) : Parcelable {

    enum class Kind { Network, RateLimited, NotFound, NotConnected, Unknown }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeInt(kind.ordinal)
        dest.writeString(message)
        dest.writeBoxedLong(resetEpochSeconds)
    }

    fun toDomain(): SdkError = when (kind) {
        Kind.Network -> SdkError.Network(message)
        Kind.RateLimited -> SdkError.RateLimited(resetEpochSeconds, message)
        Kind.NotFound -> SdkError.NotFound(message)
        Kind.NotConnected -> SdkError.NotConnected(message)
        Kind.Unknown -> SdkError.Unknown(message)
    }

    companion object {
        @JvmField
        val CREATOR: Parcelable.Creator<SdkErrorParcel> = object : Parcelable.Creator<SdkErrorParcel> {
            override fun createFromParcel(source: Parcel): SdkErrorParcel {
                val ordinal = source.readInt()
                val kind = Kind.entries[ordinal.coerceIn(0, Kind.entries.lastIndex)]
                return SdkErrorParcel(
                    kind = kind,
                    message = source.readString().orEmpty(),
                    resetEpochSeconds = source.readBoxedLong(),
                )
            }

            override fun newArray(size: Int): Array<SdkErrorParcel?> = arrayOfNulls(size)
        }

        fun fromDomain(error: SdkError): SdkErrorParcel = when (error) {
            is SdkError.Network -> SdkErrorParcel(Kind.Network, error.message)
            is SdkError.RateLimited -> SdkErrorParcel(Kind.RateLimited, error.message, error.resetEpochSeconds)
            is SdkError.NotFound -> SdkErrorParcel(Kind.NotFound, error.message)
            is SdkError.NotConnected -> SdkErrorParcel(Kind.NotConnected, error.message)
            is SdkError.Unknown -> SdkErrorParcel(Kind.Unknown, error.message)
        }
    }
}

// --- Tiny helpers for nullable boxed primitives via a presence flag ---

private fun Parcel.writeBoxedInt(value: Int?) {
    writeByte(if (value == null) 0 else 1)
    if (value != null) writeInt(value)
}

private fun Parcel.readBoxedInt(): Int? = if (readByte().toInt() == 0) null else readInt()

private fun Parcel.writeBoxedLong(value: Long?) {
    writeByte(if (value == null) 0 else 1)
    if (value != null) writeLong(value)
}

private fun Parcel.readBoxedLong(): Long? = if (readByte().toInt() == 0) null else readLong()
