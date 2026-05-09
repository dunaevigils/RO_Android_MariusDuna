package com.duna.gitbrowse.sdk.internal.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.duna.gitbrowse.sdk.internal.domain.DataResult
import com.duna.gitbrowse.sdk.internal.domain.usecase.RefreshFirstPageUseCase
import com.duna.gitbrowse.sdk.model.SortOption
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Periodic worker (~30 min) that revalidates the first page of the
 * default search query.  This is what makes the app feel "instant" on
 * second launch: the cache is always warm with recent data.
 */
@HiltWorker
internal class RefreshFirstPageWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val refresh: RefreshFirstPageUseCase,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val language = inputData.getString(KEY_LANGUAGE)
        val sortName = inputData.getString(KEY_SORT)
        val sort = SortOption.entries.firstOrNull { it.name == sortName } ?: SortOption.Stars

        return when (val result = refresh(language, sort)) {
            is DataResult.Success -> Result.success()
            is DataResult.Failure -> Result.retry()
        }
    }

    companion object {
        const val UNIQUE_NAME: String = "refresh_first_page"
        const val KEY_LANGUAGE: String = "language"
        const val KEY_SORT: String = "sort"
    }
}
