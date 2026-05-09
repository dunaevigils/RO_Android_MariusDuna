package com.duna.gitbrowse.sdk.model

/**
 * Result envelope returned by every suspend method on
 * [com.duna.gitbrowse.sdk.GitBrowseSdk].
 *
 * The shape lets callers distinguish three cases that matter at the UI
 * layer:
 *  - fresh data from the network ([Success] with `fromCache = false`)
 *  - stale-but-usable data from the local cache while offline
 *    ([Success] with `fromCache = true`)
 *  - hard failure with no cache to fall back to ([Failure])
 */
sealed interface SdkResult<out T> {
    data class Success<T>(
        val value: T,
        val fromCache: Boolean,
    ) : SdkResult<T>

    data class Failure(
        val error: SdkError,
    ) : SdkResult<Nothing>
}

/**
 * Coarse-grained taxonomy of failures the SDK reports.  Avoids
 * exposing internal exception types so consumers can render friendly
 * messages without coupling to networking or persistence libraries.
 */
sealed interface SdkError {
    val message: String

    /** No connectivity, DNS failure, socket timeout, etc. */
    data class Network(override val message: String) : SdkError

    /** Reached GitHub's anonymous (or token) rate limit. */
    data class RateLimited(
        val resetEpochSeconds: Long?,
        override val message: String = "GitHub rate limit reached",
    ) : SdkError

    /** Repository doesn't exist or is private. */
    data class NotFound(override val message: String = "Not found") : SdkError

    /** SDK is not yet bound to its backing service (e.g. cold start). */
    data class NotConnected(override val message: String = "SDK not connected") : SdkError

    /** Catch-all for unexpected server-side errors. */
    data class Unknown(override val message: String) : SdkError
}
