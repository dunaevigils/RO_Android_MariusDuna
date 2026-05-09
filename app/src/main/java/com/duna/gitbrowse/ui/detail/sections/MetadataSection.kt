package com.duna.gitbrowse.ui.detail.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.ui.theme.GitBrowseTheme
import java.time.Duration
import java.time.Instant

/**
 * Secondary metadata block: relative-time updates, default branch,
 * license, topics.
 */
@Composable
fun MetadataSection(
    detail: RepoDetail,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider()

        MetadataRow(label = "Updated", value = relativeTime(detail.updatedAt))
        if (detail.pushedAt != null) {
            MetadataRow(label = "Last push", value = relativeTime(detail.pushedAt!!))
        }
        if (!detail.defaultBranch.isNullOrBlank()) {
            MetadataRow(label = "Default branch", value = detail.defaultBranch!!)
        }
        if (!detail.license.isNullOrBlank()) {
            MetadataRow(label = "License", value = detail.license!!)
        }
        if (detail.topics.isNotEmpty()) {
            MetadataRow(label = "Topics", value = detail.topics.joinToString(separator = " • "))
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun relativeTime(instant: Instant, now: Instant = Instant.now()): String {
    val duration = Duration.between(instant, now)
    val seconds = duration.seconds.coerceAtLeast(0)
    return when {
        seconds < 60 -> "just now"
        seconds < 3_600 -> "${seconds / 60} min ago"
        seconds < 86_400 -> "${seconds / 3_600} h ago"
        seconds < 86_400L * 30 -> "${seconds / 86_400} days ago"
        seconds < 86_400L * 365 -> "${seconds / (86_400L * 30)} months ago"
        else -> "${seconds / (86_400L * 365)} years ago"
    }
}

@Preview
@Composable
private fun MetadataSectionPreview() {
    GitBrowseTheme(dynamicColor = false) {
        MetadataSection(
            detail = RepoDetail(
                id = 1,
                owner = "JetBrains",
                name = "kotlin",
                fullName = "JetBrains/kotlin",
                description = null,
                ownerAvatarUrl = "",
                htmlUrl = "",
                language = "Kotlin",
                stars = 0,
                forks = 0,
                watchers = 0,
                openIssues = 0,
                updatedAt = Instant.now().minusSeconds(3600 * 5),
                pushedAt = Instant.now().minusSeconds(60),
                defaultBranch = "master",
                license = "Apache-2.0",
                topics = listOf("kotlin", "language", "compiler"),
            ),
        )
    }
}
