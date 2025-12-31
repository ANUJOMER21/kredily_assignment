package com.kredily.assignment.ui.Screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kredily.assignment.domain.model.LocationModel
import com.kredily.assignment.domain.repository.LocationRepository
import com.kredily.assignment.network.NetworkMonitor
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class TrackingViewModel(
    repository: LocationRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {
    val pendingCount: StateFlow<Int> =
        repository.observePendingCount()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = 0
            )

    val isOnline: StateFlow<Boolean> =
        networkMonitor.isOnline
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = false
            )

    val isSyncing: StateFlow<Boolean> = repository.isSyncing
    
    val syncProgress: StateFlow<Float> = repository.syncProgress
    
    val locationHistory: StateFlow<List<LocationModel>> =
        repository.observeLocationHistory()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )
}