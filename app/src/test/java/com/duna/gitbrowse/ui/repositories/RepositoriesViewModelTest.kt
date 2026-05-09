package com.duna.gitbrowse.ui.repositories

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import app.cash.turbine.test
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SdkError
import com.duna.gitbrowse.sdk.model.SdkResult
import com.duna.gitbrowse.sdk.model.SortOption
import com.duna.gitbrowse.test.FakeGitBrowseSdk
import com.duna.gitbrowse.test.MainDispatcherRule
import com.duna.gitbrowse.test.sampleRepo
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/**
 * Behavioural tests for [RepositoriesViewModel].
 *
 * Per agents/testing.md these test through the ViewModel's public
 * `StateFlow<RepositoriesUiState>` API; the SDK is replaced with an
 * in-memory [FakeGitBrowseSdk].  No mocking of internal classes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RepositoriesViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `GIVEN sdk returns a page WHEN screen is opened THEN uiState becomes Success with that page`() = runTest {
        val sdk = FakeGitBrowseSdk()
        sdk.pages[FakeGitBrowseSdk.PageKey(language = null, sort = SortOption.Stars, page = 1)] =
            SdkResult.Success(
                RepoPage(items = listOf(sampleRepo(1L), sampleRepo(2L)), page = 1, nextPage = 2, totalCount = 100),
                fromCache = false,
            )

        val viewModel = RepositoriesViewModel(sdk)

        viewModel.uiState.test {
            assertThat(awaitItem()).isInstanceOf(RepositoriesUiState.Loading::class.java)

            advanceUntilIdle()

            val success = awaitItem() as RepositoriesUiState.Success
            assertThat(success.items).hasSize(2)
            assertThat(success.hasMore).isTrue()
            assertThat(success.showingCachedData).isFalse()
        }
    }

    @Test
    fun `GIVEN sdk fails WHEN screen is opened THEN uiState becomes Error with the message`() = runTest {
        val sdk = FakeGitBrowseSdk()
        sdk.pages[FakeGitBrowseSdk.PageKey(language = null, sort = SortOption.Stars, page = 1)] =
            SdkResult.Failure(SdkError.Network("offline"))

        val viewModel = RepositoriesViewModel(sdk)

        viewModel.uiState.test {
            assertThat(awaitItem()).isInstanceOf(RepositoriesUiState.Loading::class.java)
            advanceUntilIdle()

            val state = awaitItem() as RepositoriesUiState.Error
            assertThat(state.message).isEqualTo("offline")
        }
    }

    @Test
    fun `GIVEN cached page WHEN sdk returns fromCache THEN Success carries showingCachedData true`() = runTest {
        val sdk = FakeGitBrowseSdk()
        sdk.pages[FakeGitBrowseSdk.PageKey(language = null, sort = SortOption.Stars, page = 1)] =
            SdkResult.Success(
                RepoPage(items = listOf(sampleRepo(1L)), page = 1, nextPage = null, totalCount = 1),
                fromCache = true,
            )

        val viewModel = RepositoriesViewModel(sdk)

        viewModel.uiState.test {
            awaitItem() // initial Loading
            advanceUntilIdle()

            val success = awaitItem() as RepositoriesUiState.Success
            assertThat(success.showingCachedData).isTrue()
            assertThat(success.hasMore).isFalse()
        }
    }

    @Test
    fun `GIVEN Success state WHEN onLoadMore THEN appends next page`() = runTest {
        val sdk = FakeGitBrowseSdk()
        sdk.pages[FakeGitBrowseSdk.PageKey(language = null, sort = SortOption.Stars, page = 1)] =
            SdkResult.Success(
                RepoPage(items = (1L..30L).map(::sampleRepo), page = 1, nextPage = 2, totalCount = 60),
                fromCache = false,
            )
        sdk.pages[FakeGitBrowseSdk.PageKey(language = null, sort = SortOption.Stars, page = 2)] =
            SdkResult.Success(
                RepoPage(items = (31L..60L).map(::sampleRepo), page = 2, nextPage = null, totalCount = 60),
                fromCache = false,
            )

        val viewModel = RepositoriesViewModel(sdk)

        viewModel.uiState.test {
            awaitItem() // initial Loading
            advanceUntilIdle()
            val firstPage = awaitItem() as RepositoriesUiState.Success
            assertThat(firstPage.items).hasSize(30)

            viewModel.onLoadMore()
            advanceUntilIdle()

            // skipIntermediate state: scheduler will collapse the
            // loadingMore=true emission with the final result when
            // both happen before the next Turbine read.
            val finalState = awaitItem() as RepositoriesUiState.Success
            // We may receive either the "loadingMore" intermediate or
            // the final state first depending on conflation; tolerate both.
            val confirmed = if (finalState.loadingMore) {
                awaitItem() as RepositoriesUiState.Success
            } else {
                finalState
            }
            assertThat(confirmed.items).hasSize(60)
            assertThat(confirmed.loadingMore).isFalse()
            assertThat(confirmed.hasMore).isFalse()
        }
    }

    @Test
    fun `GIVEN Success state WHEN onSortChanged THEN drops back to Loading and reloads`() = runTest {
        val sdk = FakeGitBrowseSdk()
        sdk.pages[FakeGitBrowseSdk.PageKey(language = null, sort = SortOption.Stars, page = 1)] =
            SdkResult.Success(RepoPage(listOf(sampleRepo(1L)), 1, null, 1), fromCache = false)
        sdk.pages[FakeGitBrowseSdk.PageKey(language = null, sort = SortOption.Forks, page = 1)] =
            SdkResult.Success(RepoPage(listOf(sampleRepo(2L)), 1, null, 1), fromCache = false)

        val viewModel = RepositoriesViewModel(sdk)

        viewModel.uiState.test {
            awaitItem() // initial Loading
            advanceUntilIdle()
            awaitItem() // first Success

            viewModel.onSortChanged(SortOption.Forks)
            advanceUntilIdle()

            // After the sort change we get a Loading then a Success;
            // collapse to the final emission for a stable assertion.
            val final = expectMostRecentItem() as RepositoriesUiState.Success
            assertThat(final.sort).isEqualTo(SortOption.Forks)
            assertThat(final.items.first().id).isEqualTo(2L)
        }
    }
}
