package com.kredily.assignment.domain.usecase

import com.kredily.assignment.domain.model.LocationModel
import com.kredily.assignment.domain.repository.LocationRepository

class SaveLocationUseCase(private val locationRepository: LocationRepository) {
    suspend operator fun invoke(location: LocationModel) {
        locationRepository.saveLocation(location)
    }
}