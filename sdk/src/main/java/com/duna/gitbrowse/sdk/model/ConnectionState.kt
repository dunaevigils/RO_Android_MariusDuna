package com.duna.gitbrowse.sdk.model

/**
 * Lifecycle state of the SDK's bound service.  Exposed through
 * [com.duna.gitbrowse.sdk.GitBrowseSdk.connectionState] so the UI
 * (e.g. the splash screen) can wait until the data pipeline is ready
 * before making its first request.
 */
enum class ConnectionState {
    /** Not bound yet, or actively reconnecting after a disconnect. */
    Disconnected,

    /** `bindService` returned true; waiting for `onServiceConnected`. */
    Connecting,

    /** Bound and ready to accept calls. */
    Connected,
}
