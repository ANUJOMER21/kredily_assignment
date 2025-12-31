package com.kredily.assignment.util

import android.util.Log
import com.kredily.assignment.data.dao.LocationDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DataCleanup {
    private const val TAG = "DataCleanup"
    
    suspend fun cleanupOldSyncedData(locationDao: LocationDao): Int = withContext(Dispatchers.IO) {
        try {
            val retentionPeriodMs = LocationConfig.SYNCED_DATA_RETENTION_DAYS * 24 * 60 * 60 * 1000L
            val cutoffTimestamp = System.currentTimeMillis() - retentionPeriodMs
            
            val deletedCount = locationDao.deleteOldSyncedLocations(cutoffTimestamp)
            Log.d(TAG, "Cleaned up $deletedCount old synced location records")
            deletedCount
        } catch (e: Exception) {
            Log.e(TAG, "Failed to cleanup old synced data", e)
            0
        }
    }
}

