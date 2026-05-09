package com.duna.gitbrowse.app

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.duna.gitbrowse.sdk.GitBrowseSdk
import com.duna.gitbrowse.sdk.model.ConnectionState
import com.duna.gitbrowse.ui.theme.GitBrowseTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * App entry point.  Hilt provides [GitBrowseSdk] via field injection
 * (per agents/dependency-injection.md: in `@AndroidEntryPoint`
 * activities, non-ViewModel deps use `@Inject` field injection).
 *
 * Splash behaviour: keep the system splash visible until either
 *  - the SDK reports `Connected`, or
 *  - [SPLASH_TIMEOUT_MS] elapses.
 *
 * The grace period prevents a hung bind from blocking the UI forever;
 * the list screen will surface its own `Error` state if the SDK then
 * isn't actually ready.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var sdk: GitBrowseSdk

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()

        val splashStart = SystemClock.elapsedRealtime()
        splash.setKeepOnScreenCondition {
            val connected = sdk.connectionState.value == ConnectionState.Connected
            val timedOut = SystemClock.elapsedRealtime() - splashStart >= SPLASH_TIMEOUT_MS
            !connected && !timedOut
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GitBrowseTheme {
                GitBrowseNavGraph()
            }
        }
    }

    private companion object {
        const val SPLASH_TIMEOUT_MS: Long = 3_000L
    }
}
