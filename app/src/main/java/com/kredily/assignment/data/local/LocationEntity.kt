package com.kredily.assignment.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "locations")
data class LocationEntity (
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val speed: Float?,
    val timestamp: Long,
    val isSynced: Boolean = false

)