package com.kredily.assignment.util

object LocationConfig {
    const val UPDATE_INTERVAL_MS = 10_000L
    
    fun getValidatedUpdateInterval(interval: Long): Long {
        return interval.coerceIn(1_000L, 300_000L)
    }
    
    const val EMPLOYEE_ID = "EMP001"
    const val MAX_SYNC_BATCH_SIZE = 100
    const val MAX_SYNC_RETRY_ATTEMPTS = 10
    const val SYNCED_DATA_RETENTION_DAYS = 30
}

