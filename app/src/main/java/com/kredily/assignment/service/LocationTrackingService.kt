package com.kredily.assignment.service

import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.kredily.assignment.domain.model.LocationModel
import com.kredily.assignment.domain.usecase.SaveLocationUseCase
import com.kredily.assignment.util.LocationConfig
import com.kredily.assignment.util.LocationNotification
import com.kredily.assignment.util.ServiceStateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

class LocationTrackingService: Service() {

    companion object {
        private val _isRunning = MutableStateFlow(false)
        val isRunning = _isRunning.asStateFlow()

        const val ACTION_START = "com.kredily.assignment.service.START"
        const val ACTION_STOP = "com.kredily.assignment.service.STOP"
    }

    private val saveLocationUseCase: SaveLocationUseCase by inject()

    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var callback: LocationCallback
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        LocationNotification.createChannel(this)
        fusedClient = LocationServices.getFusedLocationProviderClient(this)

        callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                if (!hasLocationPermission()) {
                    Log.w("LocationService", "Location permission revoked, stopping service")
                    stopSelf()
                    return
                }
                
                result.locations.forEach { location ->
                    Log.d("LocationService", "Location received: ${location.latitude}, ${location.longitude}, accuracy=${location.accuracy}m")

                    val model = LocationModel(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracy = location.accuracy,
                        speed = location.speed,
                        timestamp = location.time
                    )

                    serviceScope.launch {
                        try {
                            saveLocationUseCase(model)
                        } catch (e: Exception) {
                            Log.e("LocationService", "Failed to save location", e)
                        }
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        when (intent?.action) {
            ACTION_START -> {
                if (_isRunning.value) return START_STICKY
                
                if (!hasLocationPermission()) {
                    Log.e("LocationService", "Location permission not granted, cannot start service")
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForeground(
                    1001,
                    LocationNotification.build(this)
                )
                requestUpdates()
                _isRunning.value = true
                ServiceStateManager.saveTrackingState(this, true)
            }
            ACTION_STOP -> {
                stopSelf()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        try {
            fusedClient.removeLocationUpdates(callback)
        } catch (e: Exception) {
            Log.e("LocationService", "Error removing location updates", e)
        }
        serviceScope.cancel()
        _isRunning.value = false
        ServiceStateManager.saveTrackingState(this, false)
        super.onDestroy()
    }
    
    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            this,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestUpdates() {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            LocationConfig.UPDATE_INTERVAL_MS
        ).build()

        try {
            fusedClient.requestLocationUpdates(
                request,
                callback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Log.e("LocationService", "Location permission not granted", e)
            stopSelf()
        } catch (e: Exception) {
            Log.e("LocationService", "Failed to request location updates", e)
            stopSelf()
        }
    }
}