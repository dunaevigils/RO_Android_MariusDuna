package com.duna.gitbrowse.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.ui.common.ErrorMessage
import com.duna.gitbrowse.ui.common.LoadingIndicator
import com.duna.gitbrowse.ui.detail.sections.DetailHeader
import com.duna.gitbrowse.ui.detail.sections.MetadataSection
import com.duna.gitbrowse.ui.detail.sections.StatsRow
import com.duna.gitbrowse.ui.repositories.components.OfflineBanner
import com.duna.gitbrowse.ui.theme.GitBrowseTheme
import java.time.Instant

/**
 * Detail screen for a single repository.
 *
 * @param owner Carried in via the typed nav route; the ViewModel reads
 *   it from `SavedStateHandle.toRoute<RepositoryDetailRoute>()`.
 * @param name  Same.
 * @param onBack Navigation callback wired by the host nav graph.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepositoryDetailScreen(
    owner: String,
    name: String,
    onBack: () -> Unit,
    viewModel: RepositoryDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    val title = (state as? RepositoryDetailUiState.Success)?.detail?.name
                        ?: name
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        RepositoryDetailContent(
            state = state,
            owner = owner,
            onRetry = viewModel::onRetry,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        )
    }
}

@Composable
private fun RepositoryDetailContent(
    state: RepositoryDetailUiState,
    owner: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        RepositoryDetailUiState.Loading -> LoadingIndicator(modifier = modifier)
        is RepositoryDetailUiState.Error -> ErrorMessage(
            message = state.message,
            onRetry = onRetry,
            modifier = modifier,
        )
        is RepositoryDetailUiState.Success -> Column(
            modifier = modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.showingCachedData) {
                OfflineBanner()
            }
            DetailHeader(detail = state.detail)
            StatsRow(detail = state.detail)
            MetadataSection(detail = state.detail)
        }
    }
    @Suppress("UNUSED_VARIABLE") val _ignored = owner
}

@Preview
@Composable
private fun RepositoryDetailContentLoadingPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoryDetailContent(
            state = RepositoryDetailUiState.Loading,
            owner = "JetBrains",
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun RepositoryDetailContentSuccessPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoryDetailContent(
            state = RepositoryDetailUiState.Success(
                detail = RepoDetail(
                    id = 1,
                    owner = "JetBrains",
                    name = "kotlin",
                    fullName = "JetBrains/kotlin",
                    description = "The Kotlin Programming Language. Concise. Modern. Safe.",
                    ownerAvatarUrl = "",
                    htmlUrl = "https://github.com/JetBrains/kotlin",
                    language = "Kotlin",
                    stars = 47800,
                    forks = 5800,
                    watchers = 47800,
                    openIssues = 290,
                    updatedAt = Instant.now().minusSeconds(60 * 12),
                    pushedAt = Instant.now().minusSeconds(60 * 5),
                    defaultBranch = "master",
                    license = "Apache-2.0",
                    topics = listOf("kotlin", "compiler", "language"),
                ),
                showingCachedData = false,
            ),
            owner = "JetBrains",
            onRetry = {},
        )
    }
}

@Preview
@Composable
private fun RepositoryDetailContentErrorPreview() {
    GitBrowseTheme(dynamicColor = false) {
        RepositoryDetailContent(
            state = RepositoryDetailUiState.Error(message = "Repository not found"),
            owner = "JetBrains",
            onRetry = {},
        )
    }
}
