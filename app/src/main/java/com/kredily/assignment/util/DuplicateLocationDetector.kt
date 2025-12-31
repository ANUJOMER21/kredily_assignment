package com.kredily.assignment.util

import com.kredily.assignment.domain.model.LocationModel

object DuplicateLocationDetector {
    private const val MAX_DISTANCE_METERS = 10.0
    private const val MAX_TIME_DIFFERENCE_MS = 30_000L
    
    private fun calculateDistance(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val earthRadius = 6371000.0
        
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        
        return earthRadius * c
    }
    
    fun isDuplicate(
        newLocation: LocationModel,
        lastLocation: LocationModel?
    ): Boolean {
        if (lastLocation == null) {
            return false
        }
        
        val timeDifference = Math.abs(newLocation.timestamp - lastLocation.timestamp)
        if (timeDifference > MAX_TIME_DIFFERENCE_MS) {
            return false
        }
        
        val distance = calculateDistance(
            lastLocation.latitude, lastLocation.longitude,
            newLocation.latitude, newLocation.longitude
        )
        
        return distance < MAX_DISTANCE_METERS
    }
}

