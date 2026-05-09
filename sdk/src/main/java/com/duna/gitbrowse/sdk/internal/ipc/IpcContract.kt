package com.duna.gitbrowse.sdk.internal.ipc

/**
 * Wire protocol shared between [com.duna.gitbrowse.sdk.internal.client.RepoServiceClient]
 * (UI process) and [com.duna.gitbrowse.sdk.internal.service.RepoService] (`:repo` process).
 *
 * All IPC traffic is plain [android.os.Messenger] messages; the
 * envelope is a [android.os.Bundle] carrying:
 *  - [KEY_REQUEST_ID] to correlate replies with their suspending caller,
 *  - one or more typed Parcelables specific to the message kind.
 *
 * Message kinds are split into two ranges to make the dispatch in
 * `IncomingHandler` easy to read.
 */
internal object IpcContract {

    // --- Requests (client -> service) -----------------------------------

    const val MSG_GET_REPOS_PAGE: Int = 1
    const val MSG_GET_REPO_DETAIL: Int = 2
    const val MSG_REFRESH: Int = 3

    // --- Responses (service -> client) ----------------------------------

    const val MSG_REPOS_PAGE_RESULT: Int = 101
    const val MSG_REPO_DETAIL_RESULT: Int = 102
    const val MSG_REFRESH_DONE: Int = 103

    // --- Bundle keys -----------------------------------------------------

    const val KEY_REQUEST_ID: String = "requestId"
    const val KEY_LANGUAGE: String = "language"
    const val KEY_SORT: String = "sort"
    const val KEY_PAGE: String = "page"
    const val KEY_OWNER: String = "owner"
    const val KEY_NAME: String = "name"
    const val KEY_REPO_PAGE: String = "repoPage"
    const val KEY_REPO_DETAIL: String = "repoDetail"
    const val KEY_FROM_CACHE: String = "fromCache"
    const val KEY_ERROR: String = "error"
}
