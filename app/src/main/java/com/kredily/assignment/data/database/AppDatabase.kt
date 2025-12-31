package com.kredily.assignment.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kredily.assignment.data.dao.LocationDao
import com.kredily.assignment.data.local.LocationEntity

@Database(
    entities = [LocationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun locationDao(): LocationDao
}