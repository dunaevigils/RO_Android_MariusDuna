package com.duna.gitbrowse.sdk.internal.di

import com.duna.gitbrowse.sdk.internal.data.cache.RepoCacheDataStore
import com.duna.gitbrowse.sdk.internal.data.remote.GithubApi
import com.duna.gitbrowse.sdk.internal.data.repository.GithubRepositoryImpl
import com.duna.gitbrowse.sdk.internal.domain.GithubRepository
import com.duna.gitbrowse.sdk.internal.domain.usecase.GetRepoDetailUseCase
import com.duna.gitbrowse.sdk.internal.domain.usecase.GetReposPageUseCase
import com.duna.gitbrowse.sdk.internal.domain.usecase.RefreshFirstPageUseCase
import com.duna.gitbrowse.sdk.internal.service.RequestDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object DomainModule {

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemUTC()

    @Provides
    @Singleton
    fun provideGithubRepository(
        api: GithubApi,
        cache: RepoCacheDataStore,
        clock: Clock,
    ): GithubRepository = GithubRepositoryImpl(api, cache, clock)

    @Provides
    @Singleton
    fun provideGetReposPageUseCase(repository: GithubRepository): GetReposPageUseCase =
        GetReposPageUseCase(repository)

    @Provides
    @Singleton
    fun provideGetRepoDetailUseCase(repository: GithubRepository): GetRepoDetailUseCase =
        GetRepoDetailUseCase(repository)

    @Provides
    @Singleton
    fun provideRefreshFirstPageUseCase(repository: GithubRepository): RefreshFirstPageUseCase =
        RefreshFirstPageUseCase(repository)

    @Provides
    @Singleton
    fun provideRequestDispatcher(
        getReposPage: GetReposPageUseCase,
        getRepoDetail: GetRepoDetailUseCase,
        refreshFirstPage: RefreshFirstPageUseCase,
    ): RequestDispatcher = RequestDispatcher(getReposPage, getRepoDetail, refreshFirstPage)
}
