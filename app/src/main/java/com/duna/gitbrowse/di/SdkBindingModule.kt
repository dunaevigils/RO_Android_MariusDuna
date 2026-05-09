package com.duna.gitbrowse.di

import android.content.Context
import com.duna.gitbrowse.sdk.GitBrowseSdk
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Bridge between the app's Hilt graph and the SDK singleton.
 *
 * The SDK intentionally does not expose a Hilt module of its own —
 * consumers obtain it via `GitBrowseSdk.create(context)`.  Here we
 * wrap that factory in a `@Provides` so the rest of the app can
 * `@Inject GitBrowseSdk`.
 *
 * Per agents/dependency-injection.md, SingletonComponent objects are
 * always assembled in a Hilt module — never via `@Inject` constructors.
 */
@Module
@InstallIn(SingletonComponent::class)
object SdkBindingModule {

    @Provides
    @Singleton
    fun provideGitBrowseSdk(@ApplicationContext context: Context): GitBrowseSdk =
        GitBrowseSdk.create(context)
}
