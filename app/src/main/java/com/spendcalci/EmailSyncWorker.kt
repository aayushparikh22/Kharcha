package com.spendcalci

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class EmailSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): androidx.work.ListenableWorker.Result = withContext(Dispatchers.IO) {
        if (!Sources.isOn(AppDb.get(applicationContext).settings(), Sources.EMAIL, default = false)) {
            return@withContext androidx.work.ListenableWorker.Result.success()
        }
        EmailSync.sync(applicationContext)
        androidx.work.ListenableWorker.Result.success()
    }
}
