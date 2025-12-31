package com.kredily.assignment.domain.repository

import android.util.Log
import com.kredily.assignment.data.dao.LocationDao
import com.kredily.assignment.data.mappers.toEntity
import com.kredily.assignment.data.mappers.toModel
import com.kredily.assignment.data.remote.firebase.RealtimeDatabaseLocationDataSource
import com.kredily.assignment.domain.model.LocationModel
import com.kredily.assignment.network.NetworkMonitor
import com.kredily.assignment.util.LocationConfig
import com.kredily.assignment.util.LocationValidator
import com.kredily.assignment.util.DuplicateLocationDetector
import com.kredily.assignment.util.DataCleanup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.get

class LocationRepositoryImpl(
    private val locationDao: LocationDao,
    private val networkMonitor: NetworkMonitor,
    private val appScope: CoroutineScope
) : LocationRepository, KoinComponent {

    private val _isSyncing = MutableStateFlow(false)
    override val isSyncing = _isSyncing.asStateFlow()
    
    private val _syncProgress = MutableStateFlow(0f)
    override val syncProgress = _syncProgress.asStateFlow()

    override suspend fun saveLocation(location: LocationModel) {
        if (!LocationValidator.isValid(location)) {
            Log.w("LocationRepository", "Invalid location data, skipping save: lat=${location.latitude}, lng=${location.longitude}")
            return
        }
        
        val lastLocation = locationDao.getLastLocation()
        val lastLocationModel = lastLocation?.let { entity ->
            LocationModel(
                latitude = entity.latitude,
                longitude = entity.longitude,
                accuracy = entity.accuracy,
                speed = entity.speed,
                timestamp = entity.timestamp
            )
        }
        
        if (DuplicateLocationDetector.isDuplicate(location, lastLocationModel)) {
            Log.d("LocationRepository", "Duplicate location detected, skipping save")
            return
        }
        
        try {
            val entity = location.toEntity()
            val insertedId = locationDao.insertLocation(entity)
            val entityWithId = entity.copy(id = insertedId)
            
            if (networkMonitor.isOnline.first()) {
                appScope.launch {
                    try {
                        syncSingleLocation(entityWithId)
                    } catch (e: Exception) {
                        Log.d("Sync", "Immediate sync failed, will retry later: ${e.message}")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("LocationRepository", "Failed to save location to database", e)
        }
    }
    
    private suspend fun syncSingleLocation(entity: com.kredily.assignment.data.local.LocationEntity) {
        val firebaseDataSource: RealtimeDatabaseLocationDataSource = get()
        try {
            firebaseDataSource.uploadLocations(
                employeeId = LocationConfig.EMPLOYEE_ID,
                locations = listOf(entity)
            )
            locationDao.markAsSynced(listOf(entity.id))
            Log.d("Sync", "Successfully synced location: ${entity.id}")
        } catch (e: Exception) {
            Log.e("Sync", "Failed to sync single location: ${entity.id}", e)
            throw e
        }
    }

    override suspend fun syncPendingLocations() {
        _isSyncing.value = true
        _syncProgress.value = 0f
        try {
            val batchSize = LocationConfig.MAX_SYNC_BATCH_SIZE
            val firebaseDataSource: RealtimeDatabaseLocationDataSource = get()
            val totalPending = locationDao.observePendingCount().first()
            var syncedCount = 0
            
            while (true) {
                val pending = locationDao.getPendingLocation(limit = batchSize)
                
                if (pending.isEmpty()) {
                    Log.d("Sync", "No more pending locations to sync")
                    break
                }
                
                Log.d("Sync", "Syncing batch: ${pending.size} locations (${syncedCount}/$totalPending)")
                
                try {
                    firebaseDataSource.uploadLocations(
                        employeeId = LocationConfig.EMPLOYEE_ID,
                        locations = pending
                    )
                    
                    val idsToMark = pending.map { it.id }
                    locationDao.markAsSynced(idsToMark)
                    syncedCount += pending.size
                    
                    if (totalPending > 0) {
                        val progress = (syncedCount.toFloat() / totalPending.toFloat()).coerceIn(0f, 1f)
                        _syncProgress.value = progress
                    }
                    
                    Log.d("Sync", "Successfully synced ${pending.size} locations (progress: ${(_syncProgress.value * 100).toInt()}%)")
                    
                    if (pending.size >= LocationConfig.MAX_SYNC_BATCH_SIZE) {
                        cleanupOldData()
                    }
                    
                    if (pending.size < batchSize) {
                        break
                    }
                } catch (e: Exception) {
                    Log.e("Sync", "Failed to sync batch of ${pending.size} locations", e)
                    syncIndividualRecords(pending, firebaseDataSource)
                    throw e
                }
            }
            
            _syncProgress.value = 1f
        } finally {
            _isSyncing.value = false
            kotlinx.coroutines.delay(1000)
            _syncProgress.value = 0f
        }
    }
    
    private suspend fun syncIndividualRecords(
        records: List<com.kredily.assignment.data.local.LocationEntity>,
        firebaseDataSource: RealtimeDatabaseLocationDataSource
    ) {
        val successfullySynced = mutableListOf<Long>()
        
        for (record in records) {
            try {
                firebaseDataSource.uploadLocations(
                    employeeId = LocationConfig.EMPLOYEE_ID,
                    locations = listOf(record)
                )
                successfullySynced.add(record.id)
                Log.d("Sync", "Successfully synced individual record: ${record.id}")
            } catch (e: Exception) {
                Log.e("Sync", "Failed to sync individual record: ${record.id}", e)
            }
        }
        
        if (successfullySynced.isNotEmpty()) {
            locationDao.markAsSynced(successfullySynced)
            Log.d("Sync", "Marked ${successfullySynced.size} records as synced after partial failure")
        }
    }

    override fun observePendingCount(): Flow<Int> = locationDao.observePendingCount()
    
    override fun observeLocationHistory(): Flow<List<LocationModel>> {
        return locationDao.observeLocationHistory().map { entities ->
            entities.map { it.toModel() }
        }
    }
    
    suspend fun cleanupOldData() {
        try {
            val deletedCount = DataCleanup.cleanupOldSyncedData(locationDao)
            if (deletedCount > 0) {
                Log.d("LocationRepository", "Cleaned up $deletedCount old synced records")
            }
        } catch (e: Exception) {
            Log.e("LocationRepository", "Failed to cleanup old data", e)
        }
    }
}