package com.duna.gitbrowse.ui.detail

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.testing.invoke
import app.cash.turbine.test
import com.duna.gitbrowse.app.RepositoryDetailRoute
import com.duna.gitbrowse.sdk.model.SdkError
import com.duna.gitbrowse.sdk.model.SdkResult
import com.duna.gitbrowse.test.FakeGitBrowseSdk
import com.duna.gitbrowse.test.MainDispatcherRule
import com.duna.gitbrowse.test.sampleRepoDetail
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric is required because navigation-testing's
 * `SavedStateHandle.invoke(route)` ends up calling `android.net.Uri.encode`
 * to serialise the route — that's a real Android API.  We pin to
 * SDK 34 because compileSdk = 36 is newer than what Robolectric ships.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [34])
class RepositoryDetailViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `GIVEN sdk returns details WHEN screen is opened THEN uiState becomes Success`() = runTest {
        val sdk = FakeGitBrowseSdk()
        sdk.details["JetBrains" to "kotlin"] = SdkResult.Success(
            sampleRepoDetail(owner = "JetBrains", name = "kotlin"),
            fromCache = false,
        )

        val viewModel = RepositoryDetailViewModel(
            savedStateHandle = SavedStateHandle(RepositoryDetailRoute("JetBrains", "kotlin")),
            sdk = sdk,
        )

        viewModel.uiState.test {
            assertThat(awaitItem()).isInstanceOf(RepositoryDetailUiState.Loading::class.java)
            advanceUntilIdle()

            val state = awaitItem() as RepositoryDetailUiState.Success
            assertThat(state.detail.name).isEqualTo("kotlin")
            assertThat(state.showingCachedData).isFalse()
        }
    }

    @Test
    fun `GIVEN sdk fails WHEN screen is opened THEN uiState becomes Error`() = runTest {
        val sdk = FakeGitBrowseSdk()
        sdk.details["JetBrains" to "kotlin"] = SdkResult.Failure(SdkError.NotFound("missing"))

        val viewModel = RepositoryDetailViewModel(
            savedStateHandle = SavedStateHandle(RepositoryDetailRoute("JetBrains", "kotlin")),
            sdk = sdk,
        )

        viewModel.uiState.test {
            assertThat(awaitItem()).isInstanceOf(RepositoryDetailUiState.Loading::class.java)
            advanceUntilIdle()

            val state = awaitItem() as RepositoryDetailUiState.Error
            assertThat(state.message).isEqualTo("missing")
        }
    }
}
