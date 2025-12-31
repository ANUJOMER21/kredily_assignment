package com.kredily.assignment.data.remote.firebase

import com.kredily.assignment.data.local.LocationEntity

fun LocationEntity.toFirebaseMap(): Map<String, Any> {
    return mapOf(
        "latitude" to latitude,
        "longitude" to longitude,
        "accuracy" to accuracy,
        "speed" to speed,
        "timestamp" to timestamp
    ) as Map<String, Any>
}
