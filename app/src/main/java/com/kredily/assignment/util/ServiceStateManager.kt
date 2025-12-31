package com.kredily.assignment.util

import android.content.Context
import android.content.SharedPreferences

object ServiceStateManager {
    private const val PREFS_NAME = "location_tracking_prefs"
    private const val KEY_IS_TRACKING = "is_tracking"
    
    fun saveTrackingState(context: Context, isTracking: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_IS_TRACKING, isTracking)
            .apply()
    }
    
    fun getTrackingState(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_IS_TRACKING, false)
    }
    
    fun clearTrackingState(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_IS_TRACKING)
            .apply()
    }
}

