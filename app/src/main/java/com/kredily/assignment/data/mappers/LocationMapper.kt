package com.kredily.assignment.data.mappers

import com.kredily.assignment.data.local.LocationEntity
import com.kredily.assignment.domain.model.LocationModel

fun LocationModel.toEntity(): LocationEntity {
    return LocationEntity(
        latitude = latitude,
        longitude = longitude,
        accuracy = accuracy,
        speed = speed,
        timestamp = timestamp
    )
}

fun LocationEntity.toModel(): LocationModel {
    return LocationModel(
        latitude = latitude,
        longitude = longitude,
        accuracy = accuracy,
        speed = speed,
        timestamp = timestamp
    )
}