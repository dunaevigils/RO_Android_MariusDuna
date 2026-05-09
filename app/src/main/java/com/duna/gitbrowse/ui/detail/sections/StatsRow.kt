package com.duna.gitbrowse.ui.detail.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.ui.detail.components.StatTile
import com.duna.gitbrowse.ui.theme.GitBrowseTheme
import java.time.Instant

@Composable
fun StatsRow(
    detail: RepoDetail,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatTile(label = "Stars", value = formatCount(detail.stars), modifier = Modifier.weight(1f))
        StatTile(label = "Forks", value = formatCount(detail.forks), modifier = Modifier.weight(1f))
        StatTile(label = "Watchers", value = formatCount(detail.watchers), modifier = Modifier.weight(1f))
        StatTile(label = "Issues", value = formatCount(detail.openIssues), modifier = Modifier.weight(1f))
    }
}

private fun formatCount(value: Int): String = when {
    value >= 1_000_000 -> "${"%.1f".format(value / 1_000_000.0)}M"
    value >= 1_000 -> "${"%.1f".format(value / 1_000.0)}k"
    else -> value.toString()
}

@Preview
@Composable
private fun StatsRowPreview() {
    GitBrowseTheme(dynamicColor = false) {
        StatsRow(
            detail = RepoDetail(
                id = 1,
                owner = "JetBrains",
                name = "kotlin",
                fullName = "JetBrains/kotlin",
                description = null,
                ownerAvatarUrl = "",
                htmlUrl = "",
                language = "Kotlin",
                stars = 47800,
                forks = 5800,
                watchers = 47800,
                openIssues = 290,
                updatedAt = Instant.now(),
                pushedAt = null,
                defaultBranch = "master",
                license = null,
                topics = emptyList(),
            ),
        )
    }
}
