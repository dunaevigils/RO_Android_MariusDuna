package com.duna.gitbrowse.sdk.internal.data.cache

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory `DataStore<CacheSnapshot>` for tests.  Replaces the real
 * file-backed store; lets repository tests run in milliseconds without
 * Robolectric or temp directories.
 */
internal class FakeCacheDataStore(initial: CacheSnapshot = CacheSnapshot.EMPTY) : DataStore<CacheSnapshot> {

    private val state = MutableStateFlow(initial)

    override val data = state

    override suspend fun updateData(transform: suspend (CacheSnapshot) -> CacheSnapshot): CacheSnapshot {
        val newValue = transform(state.value)
        state.value = newValue
        return newValue
    }
}

/** Convenience wrapper used by repository tests. */
internal fun fakeRepoCacheDataStore(initial: CacheSnapshot = CacheSnapshot.EMPTY): RepoCacheDataStore =
    RepoCacheDataStore(FakeCacheDataStore(initial))
