package com.duna.gitbrowse.sdk.internal.data.cache

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.first

/**
 * Thin wrapper around `DataStore<CacheSnapshot>` that exposes
 * suspending read/write methods over individual keys.  Keeps callers
 * (the repository) free from DataStore-specific knowledge — they
 * always see typed [CachedPage] / [CachedRepoDetail] values.
 */
internal class RepoCacheDataStore(
    private val store: DataStore<CacheSnapshot>,
) {

    suspend fun getPage(key: PageKey): CachedPage? = store.data.first().pages[key.encode()]

    suspend fun putPage(key: PageKey, page: CachedPage) {
        store.updateData { snapshot ->
            snapshot.copy(pages = snapshot.pages + (key.encode() to page))
        }
    }

    suspend fun getDetail(owner: String, name: String): CachedRepoDetail? =
        store.data.first().details[detailKey(owner, name)]

    suspend fun putDetail(owner: String, name: String, detail: CachedRepoDetail) {
        store.updateData { snapshot ->
            snapshot.copy(details = snapshot.details + (detailKey(owner, name) to detail))
        }
    }

    private fun detailKey(owner: String, name: String): String =
        "${owner.lowercase()}/${name.lowercase()}"
}
