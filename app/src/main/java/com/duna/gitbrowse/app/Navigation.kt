package com.duna.gitbrowse.app

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.duna.gitbrowse.ui.detail.RepositoryDetailScreen
import com.duna.gitbrowse.ui.repositories.RepositoriesScreen
import kotlinx.serialization.Serializable

/**
 * Type-safe routes (Compose Navigation 2.8+).
 */
@Serializable
data object RepositoriesRoute

@Serializable
data class RepositoryDetailRoute(
    val owner: String,
    val name: String,
)

/**
 * Single navigation graph for the whole app.  Wired from
 * [MainActivity]; kept short on purpose so it stays easy to scan.
 */
@Composable
fun GitBrowseNavGraph(
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = RepositoriesRoute,
    ) {
        composable<RepositoriesRoute> {
            RepositoriesScreen(
                onRepoClicked = { repo ->
                    navController.navigate(
                        RepositoryDetailRoute(owner = repo.owner, name = repo.name),
                    )
                },
            )
        }

        composable<RepositoryDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<RepositoryDetailRoute>()
            RepositoryDetailScreen(
                owner = route.owner,
                name = route.name,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
