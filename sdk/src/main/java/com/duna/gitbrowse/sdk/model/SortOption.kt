package com.duna.gitbrowse.sdk.model

/**
 * Sort orders supported by the GitHub Search Repositories API and
 * exposed through [com.duna.gitbrowse.sdk.GitBrowseSdk.getRepositories].
 *
 * Each entry maps 1:1 to the value of the `sort` query parameter.
 */
enum class SortOption(val apiValue: String) {
    Stars("stars"),
    Updated("updated"),
    Forks("forks"),
}
