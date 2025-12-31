package com.kredily.assignment.domain.usecase

import com.kredily.assignment.domain.repository.LocationRepository

class SyncPendingLocationsUseCase(private val repository: LocationRepository) {

    suspend operator fun invoke(){
        repository.syncPendingLocations()

    }
}