package com.kredily.assignment.data.remote.firebase

import android.util.Log
import com.google.firebase.database.FirebaseDatabase
import com.kredily.assignment.data.local.LocationEntity
import kotlinx.coroutines.tasks.await

class RealtimeDatabaseLocationDataSource(private val database: FirebaseDatabase) {

    suspend fun uploadLocations(employeeId: String, locations: List<LocationEntity>) {
        if (locations.isEmpty()) {
            Log.w("RealtimeDB", "Empty locations list, nothing to upload")
            return
        }
        
        if (employeeId.isBlank()) {
            throw IllegalArgumentException("Employee ID cannot be blank")
        }
        
        if (!employeeId.matches(Regex("^[A-Z0-9]+$"))) {
            throw IllegalArgumentException("Employee ID must contain only uppercase letters and numbers")
        }
        
        Log.d("RealtimeDB", "Uploading ${locations.size} locations for employee $employeeId")
        val ref = database.getReference("locations").child(employeeId)
        val updates = locations.associate {
            val entryRef = ref.push()
            val key = entryRef.key
            if (key == null) {
                throw IllegalStateException("Firebase push() returned null key")
            }
            key to it.toFirebaseMap()
        }
        ref.updateChildren(updates).await()
        Log.d("RealtimeDB", "Upload successful for ${locations.size} locations")
    }
}
