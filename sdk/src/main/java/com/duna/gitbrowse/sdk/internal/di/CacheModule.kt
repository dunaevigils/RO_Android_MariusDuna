package com.duna.gitbrowse.sdk.internal.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import com.duna.gitbrowse.sdk.internal.data.cache.CacheSnapshot
import com.duna.gitbrowse.sdk.internal.data.cache.CacheSnapshotSerializer
import com.duna.gitbrowse.sdk.internal.data.cache.RepoCacheDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object CacheModule {

    @Provides
    @Singleton
    fun provideCacheStore(
        @ApplicationContext context: Context,
    ): DataStore<CacheSnapshot> = DataStoreFactory.create(
        serializer = CacheSnapshotSerializer(),
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { context.dataStoreFile(FILE_NAME) },
    )

    @Provides
    @Singleton
    fun provideRepoCacheDataStore(store: DataStore<CacheSnapshot>): RepoCacheDataStore =
        RepoCacheDataStore(store)

    private const val FILE_NAME: String = "repo_cache.json"
}

private fun Context.dataStoreFile(name: String): java.io.File =
    java.io.File(filesDir, "datastore/$name")
