package com.kredily.assignment.util

import com.kredily.assignment.domain.model.LocationModel
import android.util.Log

object LocationValidator {
    private const val TAG = "LocationValidator"
    private const val MIN_LATITUDE = -90.0
    private const val MAX_LATITUDE = 90.0
    private const val MIN_LONGITUDE = -180.0
    private const val MAX_LONGITUDE = 180.0
    private const val MAX_ACCEPTABLE_ACCURACY = 1000.0f
    private const val MAX_ACCEPTABLE_SPEED = 200.0f
    private const val MAX_FUTURE_TIMESTAMP_MS = 3_600_000L
    
    fun isValid(location: LocationModel): Boolean {
        if (location.latitude.isNaN() || location.latitude.isInfinite()) {
            Log.w(TAG, "Invalid latitude: ${location.latitude}")
            return false
        }
        
        if (location.longitude.isNaN() || location.longitude.isInfinite()) {
            Log.w(TAG, "Invalid longitude: ${location.longitude}")
            return false
        }
        
        if (location.latitude < MIN_LATITUDE || location.latitude > MAX_LATITUDE) {
            Log.w(TAG, "Latitude out of range: ${location.latitude}")
            return false
        }
        
        if (location.longitude < MIN_LONGITUDE || location.longitude > MAX_LONGITUDE) {
            Log.w(TAG, "Longitude out of range: ${location.longitude}")
            return false
        }
        
        if (location.accuracy < 0) {
            Log.w(TAG, "Negative accuracy: ${location.accuracy}")
            return false
        }
        
        if (location.accuracy > MAX_ACCEPTABLE_ACCURACY) {
            Log.w(TAG, "Accuracy too poor: ${location.accuracy}m")
            return false
        }
        
        location.speed?.let { speed ->
            if (speed < 0) {
                Log.w(TAG, "Negative speed: $speed")
                return false
            }
            if (speed > MAX_ACCEPTABLE_SPEED) {
                Log.w(TAG, "Speed too high: ${speed}m/s")
                return false
            }
        }
        
        val currentTime = System.currentTimeMillis()
        if (location.timestamp < 0) {
            Log.w(TAG, "Negative timestamp: ${location.timestamp}")
            return false
        }
        
        if (location.timestamp > currentTime + MAX_FUTURE_TIMESTAMP_MS) {
            Log.w(TAG, "Timestamp too far in future: ${location.timestamp}")
            return false
        }
        
        return true
    }
}

