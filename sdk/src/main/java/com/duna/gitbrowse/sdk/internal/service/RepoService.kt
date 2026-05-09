package com.duna.gitbrowse.sdk.internal.service

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.duna.gitbrowse.sdk.internal.data.work.RefreshFirstPageWorker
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
import com.duna.gitbrowse.sdk.internal.ipc.SdkErrorParcel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@AndroidEntryPoint
internal class RepoService : Service(), Configuration.Provider {

    @Inject lateinit var dispatcher: RequestDispatcher
    @Inject lateinit var workerFactory: HiltWorkerFactory

    private val supervisor = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + supervisor)

    private val messenger: Messenger by lazy {
        Messenger(IncomingHandler(Looper.getMainLooper(), ::handleRequest))
    }

    override fun onCreate() {
        super.onCreate()
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(applicationContext, workManagerConfiguration)
        }
        scheduleBackgroundRefresh()
    }

    override fun onBind(intent: Intent?): IBinder? = messenger.binder

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun scheduleBackgroundRefresh() {
        val request = PeriodicWorkRequestBuilder<RefreshFirstPageWorker>(
            repeatInterval = 30,
            repeatIntervalTimeUnit = TimeUnit.MINUTES,
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setInputData(
                workDataOf(
                    RefreshFirstPageWorker.KEY_LANGUAGE to null,
                    RefreshFirstPageWorker.KEY_SORT to "Stars",
                ),
            )
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            RefreshFirstPageWorker.UNIQUE_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .setWorkerFactory(workerFactory)
            .build()

    private fun handleRequest(msg: Message, replyTo: Messenger?, requestId: Long): Job? {
        val data = msg.data ?: Bundle().also { it.classLoader = javaClass.classLoader }
        data.classLoader = javaClass.classLoader

        return when (msg.what) {
            IpcContract.MSG_GET_REPOS_PAGE -> scope.launch {
                val language = data.getString(KEY_LANGUAGE)
                val sort = data.getString(KEY_SORT) ?: "stars"
                val page = data.getInt(KEY_PAGE, 1)
                val result = dispatcher.handleGetReposPage(language, sort, page)
                replyTo?.sendReposPageResult(requestId, result)
            }

            IpcContract.MSG_GET_REPO_DETAIL -> scope.launch {
                val owner = data.getString(KEY_OWNER).orEmpty()
                val name = data.getString(KEY_NAME).orEmpty()
                val result = dispatcher.handleGetRepoDetail(owner, name)
                replyTo?.sendRepoDetailResult(requestId, result)
            }

            IpcContract.MSG_REFRESH -> scope.launch {
                val language = data.getString(KEY_LANGUAGE)
                val sort = data.getString(KEY_SORT) ?: "stars"
                val result = dispatcher.handleRefresh(language, sort)
                replyTo?.sendRefreshDone(requestId, result)
            }

            else -> null
        }
    }

    private fun Messenger.sendReposPageResult(requestId: Long, result: IpcResult<*>) {
        val reply = Message.obtain().apply {
            what = IpcContract.MSG_REPOS_PAGE_RESULT
            data = Bundle().apply {
                putLong(KEY_REQUEST_ID, requestId)
                when (result) {
                    is IpcResult.Success<*> -> {
                        putParcelable(KEY_REPO_PAGE, result.value as android.os.Parcelable)
                        putBoolean(KEY_FROM_CACHE, result.fromCache)
                    }
                    is IpcResult.Failure -> putParcelable(KEY_ERROR, result.error)
                }
            }
        }
        sendQuietly(reply)
    }

    private fun Messenger.sendRepoDetailResult(requestId: Long, result: IpcResult<*>) {
        val reply = Message.obtain().apply {
            what = IpcContract.MSG_REPO_DETAIL_RESULT
            data = Bundle().apply {
                putLong(KEY_REQUEST_ID, requestId)
                when (result) {
                    is IpcResult.Success<*> -> {
                        putParcelable(KEY_REPO_DETAIL, result.value as android.os.Parcelable)
                        putBoolean(KEY_FROM_CACHE, result.fromCache)
                    }
                    is IpcResult.Failure -> putParcelable(KEY_ERROR, result.error)
                }
            }
        }
        sendQuietly(reply)
    }

    private fun Messenger.sendRefreshDone(requestId: Long, result: IpcResult<Unit>) {
        val reply = Message.obtain().apply {
            what = IpcContract.MSG_REFRESH_DONE
            data = Bundle().apply {
                putLong(KEY_REQUEST_ID, requestId)
                if (result is IpcResult.Failure) {
                    putParcelable(KEY_ERROR, result.error)
                }
            }
        }
        sendQuietly(reply)
    }

    private fun Messenger.sendQuietly(message: Message) {
        try {
            send(message)
        } catch (e: android.os.RemoteException) {
            Log.w(TAG, "Failed to deliver IPC reply", e)
        }
    }

    private companion object {
        const val TAG = "RepoService"
    }
}

private class IncomingHandler(
    looper: Looper,
    private val handler: (Message, Messenger?, Long) -> Job?,
) : Handler(looper) {

    override fun handleMessage(msg: Message) {
        val data = msg.data
        val requestId = data?.getLong(KEY_REQUEST_ID, -1L) ?: -1L
        if (requestId < 0L) return
        val copy = Message.obtain(msg)
        handler(copy, msg.replyTo, requestId)
    }
}
