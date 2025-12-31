package com.kredily.assignment.domain.repository

import com.kredily.assignment.domain.model.LocationModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface LocationRepository {

    val isSyncing: StateFlow<Boolean>
    
    val syncProgress: StateFlow<Float>

    suspend fun saveLocation(location: LocationModel)

    fun observePendingCount(): Flow<Int>

    suspend fun syncPendingLocations()
    
    fun observeLocationHistory(): Flow<List<LocationModel>>
}