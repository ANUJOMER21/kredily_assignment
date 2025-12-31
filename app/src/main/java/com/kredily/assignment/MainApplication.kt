package com.kredily.assignment

import android.app.Application
import com.kredily.assignment.di.databaseModule
import com.kredily.assignment.di.firebaseModule
import com.kredily.assignment.di.networkModule
import com.kredily.assignment.di.repositoryModule
import com.kredily.assignment.di.useCaseModule
import com.kredily.assignment.di.viewModelModule
import com.kredily.assignment.network.NetworkMonitor
import com.kredily.assignment.util.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module

class MainApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val networkMonitor: NetworkMonitor by inject()

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MainApplication)
            modules(
                module { single { appScope } },
                databaseModule,
                networkModule,
                firebaseModule,
                repositoryModule,
                useCaseModule,
                viewModelModule,
            )
        }

        observeNetworkChanges()
    }

    private fun observeNetworkChanges() {
        networkMonitor.start()
        
        val initialOnlineState = networkMonitor.isOnline.value
        android.util.Log.d("MainApplication", "Initial network state: isOnline=$initialOnlineState")
        if (initialOnlineState) {
            android.util.Log.d("MainApplication", "Initial state is online, scheduling sync")
            SyncScheduler.schedule(this)
        }
        
      
        networkMonitor.isOnline
        
            .onEach { isOnline ->
                android.util.Log.d("MainApplication", "Network state changed: isOnline=$isOnline")
                if (isOnline) {
                    android.util.Log.d("MainApplication", "Network came online, scheduling sync")
                    SyncScheduler.schedule(this)
                }
            }
            .launchIn(appScope)
    }
}
