package com.kredily.assignment.domain.model

data class LocationModel(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val speed: Float?,
    val timestamp: Long
)