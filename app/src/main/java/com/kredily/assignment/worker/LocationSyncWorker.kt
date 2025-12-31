package com.kredily.assignment.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kredily.assignment.domain.usecase.SyncPendingLocationsUseCase
import com.kredily.assignment.util.FirebaseInitializer
import com.kredily.assignment.util.LocationConfig
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class LocationSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {
    private val syncUseCase: SyncPendingLocationsUseCase by inject()

    override suspend fun doWork(): Result {
        Log.d("LocationSyncWorker", "Worker starting (run attempt: ${runAttemptCount})")
        
        if (runAttemptCount >= LocationConfig.MAX_SYNC_RETRY_ATTEMPTS) {
            Log.e("LocationSyncWorker", "Max retry attempts (${LocationConfig.MAX_SYNC_RETRY_ATTEMPTS}) reached, marking as failed")
            return Result.failure()
        }
        
        try {
            FirebaseInitializer.initialize(applicationContext)
            syncUseCase()
            Log.d("LocationSyncWorker", "Worker finished successfully")
            return Result.success()
        } catch (e: Exception) {
            Log.e("LocationSyncWorker", "Worker failed (attempt ${runAttemptCount + 1}/${LocationConfig.MAX_SYNC_RETRY_ATTEMPTS})", e)
            
            if (isPermanentFailure(e)) {
                Log.e("LocationSyncWorker", "Permanent failure detected, not retrying", e)
                return Result.failure()
            }
            
            return Result.retry()
        }
    }
    
    private fun isPermanentFailure(e: Exception): Boolean {
        return e is IllegalArgumentException
    }
}
