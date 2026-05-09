package com.duna.gitbrowse.sdk.internal.domain

/**
 * Builds the `q=` parameter for the GitHub Search API based on the
 * SDK's user-facing inputs.
 *
 * Rules:
 *  - When the user supplies a `language` we narrow to that language.
 *  - When they don't, we fall back to a sensible default (Kotlin) so
 *    the screen is never empty on first launch.
 *  - We always include `stars:>0` to filter out the long tail of
 *    empty/abandoned repos that pollute the unfiltered search.
 */
internal object QueryBuilder {

    const val DEFAULT_LANGUAGE: String = "kotlin"

    fun build(language: String?): String {
        val lang = language?.trim()?.takeIf { it.isNotEmpty() } ?: DEFAULT_LANGUAGE
        return "language:$lang stars:>0"
    }
}
