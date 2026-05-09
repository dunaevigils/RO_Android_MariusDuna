package com.duna.gitbrowse.ui.detail.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.ui.theme.GitBrowseTheme
import java.time.Instant

/**
 * Big "hero" block: avatar, owner / name, language pill and full
 * description.  Sits at the top of the detail screen.
 */
@Composable
fun DetailHeader(
    detail: RepoDetail,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = detail.ownerAvatarUrl,
                contentDescription = "${detail.owner} avatar",
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape),
            )
            Column {
                Text(
                    text = detail.owner,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = detail.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (!detail.language.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    text = detail.language!!,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
        }

        if (!detail.description.isNullOrBlank()) {
            Text(
                text = detail.description!!,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Preview
@Composable
private fun DetailHeaderPreview() {
    GitBrowseTheme(dynamicColor = false) {
        DetailHeader(
            detail = RepoDetail(
                id = 1,
                owner = "JetBrains",
                name = "kotlin",
                fullName = "JetBrains/kotlin",
                description = "The Kotlin Programming Language.",
                ownerAvatarUrl = "",
                htmlUrl = "https://github.com/JetBrains/kotlin",
                language = "Kotlin",
                stars = 47800,
                forks = 5800,
                watchers = 47800,
                openIssues = 290,
                updatedAt = Instant.now(),
                pushedAt = Instant.now(),
                defaultBranch = "master",
                license = "Apache-2.0",
                topics = listOf("kotlin", "language"),
            ),
        )
    }
}
