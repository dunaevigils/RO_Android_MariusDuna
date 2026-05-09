package com.duna.gitbrowse.sdk.internal.client

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_ERROR
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_FROM_CACHE
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_LANGUAGE
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_NAME
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_OWNER
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_PAGE
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_REPO_DETAIL
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_REPO_PAGE
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_REQUEST_ID
import com.duna.gitbrowse.sdk.internal.ipc.IpcContract.KEY_SORT
import com.duna.gitbrowse.sdk.internal.ipc.RepoDetailParcel
import com.duna.gitbrowse.sdk.internal.ipc.RepoPageParcel
import com.duna.gitbrowse.sdk.internal.ipc.SdkErrorParcel
import com.duna.gitbrowse.sdk.internal.service.RepoService
import com.duna.gitbrowse.sdk.model.ConnectionState
import com.duna.gitbrowse.sdk.model.RepoDetail
import com.duna.gitbrowse.sdk.model.RepoPage
import com.duna.gitbrowse.sdk.model.SdkError
import com.duna.gitbrowse.sdk.model.SdkResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Lives in the UI process.  Owns the Messenger connection to
 * [RepoService] (in `:repo`) and exposes typed suspending operations
 * to [GitBrowseSdkImpl].
 *
 * Responsibilities:
 *  - Bind / unbind the service and surface the current
 *    [ConnectionState].
 *  - Auto-rebind on disconnect with a small delay.
 *  - Generate request ids, register a [CompletableDeferred] per id,
 *    and complete it from the reply Messenger.
 *  - Apply a per-call timeout so a stuck service can't deadlock the UI.
 */
internal class RepoServiceClient(
    private val context: Context,
) {

    private val appContext: Context = context.applicationContext

    private val _connectionState = MutableStateFlow(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val nextId = AtomicLong(1L)
    private val pending = ConcurrentHashMap<Long, CompletableDeferred<Bundle>>()

    private val replyMessenger = Messenger(IncomingReplyHandler(Looper.getMainLooper(), ::onReply))

    @Volatile private var service: Messenger? = null
    @Volatile private var bindRequested: Boolean = false

    private val mainHandler = Handler(Looper.getMainLooper())

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = binder?.let(::Messenger)
            _connectionState.value = ConnectionState.Connected
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            _connectionState.value = ConnectionState.Disconnected
            failAllPending(SdkError.NotConnected("Service disconnected"))
            // Try again after a short backoff; the system rebinds the
            // service automatically but only if we're still bound.
            mainHandler.postDelayed({ ensureBound() }, REBIND_DELAY_MS)
        }

        override fun onBindingDied(name: ComponentName?) {
            unbindQuietly()
            mainHandler.postDelayed({ ensureBound() }, REBIND_DELAY_MS)
        }

        override fun onNullBinding(name: ComponentName?) {
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    /** Idempotent; safe to call from anywhere. */
    fun ensureBound() {
        if (service != null) {
            _connectionState.value = ConnectionState.Connected
            return
        }
        if (bindRequested) return
        _connectionState.value = ConnectionState.Connecting
        val intent = Intent(appContext, RepoService::class.java)
        bindRequested = appContext.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        if (!bindRequested) {
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    fun shutdown() {
        unbindQuietly()
        failAllPending(SdkError.NotConnected("SDK shutdown"))
    }

    suspend fun getRepos(language: String?, sortApi: String, page: Int): SdkResult<RepoPage> =
        callForBundle(IpcContract.MSG_GET_REPOS_PAGE) {
            language?.let { putString(KEY_LANGUAGE, it) }
            putString(KEY_SORT, sortApi)
            putInt(KEY_PAGE, page)
        }.toReposResult()

    suspend fun getDetail(owner: String, name: String): SdkResult<RepoDetail> =
        callForBundle(IpcContract.MSG_GET_REPO_DETAIL) {
            putString(KEY_OWNER, owner)
            putString(KEY_NAME, name)
        }.toDetailResult()

    suspend fun refresh(language: String?, sortApi: String): SdkResult<Unit> =
        callForBundle(IpcContract.MSG_REFRESH) {
            language?.let { putString(KEY_LANGUAGE, it) }
            putString(KEY_SORT, sortApi)
        }.toRefreshResult()

    private suspend fun callForBundle(
        what: Int,
        fillData: Bundle.() -> Unit,
    ): Result<Bundle> {
        val current = service
        if (current == null) {
            ensureBound()
            // Wait briefly for the binding to complete.
            val ready = withTimeoutOrNull(BIND_WAIT_MS) {
                while (service == null) {
                    kotlinx.coroutines.delay(50)
                }
                true
            }
            if (ready != true) return Result.failure(NotConnectedException)
        }
        val messenger = service ?: return Result.failure(NotConnectedException)

        val requestId = nextId.getAndIncrement()
        val deferred = CompletableDeferred<Bundle>()
        pending[requestId] = deferred

        val message = Message.obtain().apply {
            this.what = what
            replyTo = replyMessenger
            data = Bundle().apply {
                putLong(KEY_REQUEST_ID, requestId)
                fillData()
            }
        }

        return try {
            messenger.send(message)
            val reply = withTimeoutOrNull(CALL_TIMEOUT_MS) { deferred.await() }
            if (reply == null) {
                pending.remove(requestId)
                Result.failure(TimeoutException)
            } else {
                Result.success(reply)
            }
        } catch (e: RemoteException) {
            pending.remove(requestId)
            Result.failure(e)
        }
    }

    private fun onReply(msg: Message) {
        val data = msg.data ?: return
        data.classLoader = javaClass.classLoader
        val requestId = data.getLong(KEY_REQUEST_ID, -1L)
        if (requestId < 0L) return
        pending.remove(requestId)?.complete(data)
    }

    private fun unbindQuietly() {
        if (bindRequested) {
            try {
                appContext.unbindService(connection)
            } catch (_: IllegalArgumentException) {
                // Already unbound.
            }
            bindRequested = false
        }
        service = null
        _connectionState.value = ConnectionState.Disconnected
    }

    private fun failAllPending(error: SdkError) {
        val snapshot = pending.toMap()
        pending.clear()
        snapshot.values.forEach { it.cancel() }
        // We don't surface the error directly here; in-flight callers
        // will receive cancellation through their `await` and map it
        // to NotConnected upstream.
        @Suppress("UNUSED_VARIABLE") val ignored = error
    }

    private fun Result<Bundle>.toReposResult(): SdkResult<RepoPage> = fold(
        onSuccess = { bundle ->
            bundle.error()?.let { return SdkResult.Failure(it) }
            val page: RepoPageParcel? = parcelable(bundle, KEY_REPO_PAGE)
                ?: return SdkResult.Failure(SdkError.Unknown("Empty page reply"))
            SdkResult.Success(page!!.toDomain(), bundle.getBoolean(KEY_FROM_CACHE))
        },
        onFailure = { SdkResult.Failure(it.toSdkError()) },
    )

    private fun Result<Bundle>.toDetailResult(): SdkResult<RepoDetail> = fold(
        onSuccess = { bundle ->
            bundle.error()?.let { return SdkResult.Failure(it) }
            val detail: RepoDetailParcel? = parcelable(bundle, KEY_REPO_DETAIL)
                ?: return SdkResult.Failure(SdkError.Unknown("Empty detail reply"))
            SdkResult.Success(detail!!.toDomain(), bundle.getBoolean(KEY_FROM_CACHE))
        },
        onFailure = { SdkResult.Failure(it.toSdkError()) },
    )

    private fun Result<Bundle>.toRefreshResult(): SdkResult<Unit> = fold(
        onSuccess = { bundle ->
            bundle.error()?.let { return SdkResult.Failure(it) }
            SdkResult.Success(Unit, fromCache = false)
        },
        onFailure = { SdkResult.Failure(it.toSdkError()) },
    )

    private fun Bundle.error(): SdkError? {
        val parcel: SdkErrorParcel? = parcelable(this, KEY_ERROR)
        return parcel?.toDomain()
    }

    private inline fun <reified T : android.os.Parcelable> parcelable(bundle: Bundle, key: String): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            bundle.getParcelable(key, T::class.java)
        } else {
            @Suppress("DEPRECATION")
            bundle.getParcelable(key)
        }
    }

    private fun Throwable.toSdkError(): SdkError = when (this) {
        NotConnectedException -> SdkError.NotConnected()
        TimeoutException -> SdkError.Network("Request timed out")
        is RemoteException -> SdkError.Network("Service died: ${message ?: "remote"}")
        else -> SdkError.Unknown(message ?: javaClass.simpleName)
    }

    private companion object {
        const val CALL_TIMEOUT_MS: Long = 15_000
        const val BIND_WAIT_MS: Long = 3_000
        const val REBIND_DELAY_MS: Long = 1_000
    }

    private object NotConnectedException : RuntimeException("SDK not connected")
    private object TimeoutException : RuntimeException("Call timed out")
}

private class IncomingReplyHandler(
    looper: Looper,
    private val onReply: (Message) -> Unit,
) : Handler(looper) {
    override fun handleMessage(msg: Message) {
        onReply(Message.obtain(msg))
    }
}
