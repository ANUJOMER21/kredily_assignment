package com.kredily.assignment.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kredily.assignment.data.local.LocationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao{
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLocation(location: LocationEntity): Long

    @Query("""
        SELECT * FROM locations 
        WHERE isSynced = 0 
        ORDER BY timestamp ASC
        LIMIT :limit
    """)
    suspend fun getPendingLocation(limit: Int = 1000): List<LocationEntity>

    @Query("""
        UPDATE locations 
        SET isSynced = 1 
        WHERE id IN (:ids)
    """)
    suspend fun markAsSynced(ids: List<Long>)

    @Query("""
        DELETE FROM locations 
        WHERE id IN (:ids)
    """)
    suspend fun deleteLocations(ids: List<Long>)

    @Query("""
        DELETE FROM locations 
        WHERE id = :id
    """)
    suspend fun deleteLocation(id: Long)

    @Query("""
        SELECT COUNT(*) 
        FROM locations 
        WHERE isSynced = 0
    """)
    fun observePendingCount(): Flow<Int>

    @Query("""
        DELETE FROM locations 
        WHERE isSynced = 1
    """)
    suspend fun clearSynced(): Int
    
    @Query("""
        DELETE FROM locations 
        WHERE isSynced = 1 AND timestamp < :cutoffTimestamp
    """)
    suspend fun deleteOldSyncedLocations(cutoffTimestamp: Long): Int
    
    @Query("""
        SELECT * FROM locations 
        ORDER BY timestamp DESC 
        LIMIT 1
    """)
    suspend fun getLastLocation(): LocationEntity?
    
    @Query("""
        SELECT * FROM locations 
        ORDER BY timestamp DESC 
        LIMIT :limit
    """)
    suspend fun getLocationHistory(limit: Int = 1000): List<LocationEntity>
    
    @Query("""
        SELECT * FROM locations 
        ORDER BY timestamp DESC
    """)
    fun observeLocationHistory(): Flow<List<LocationEntity>>
}
