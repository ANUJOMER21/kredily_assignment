package com.kredily.assignment.di

import com.kredily.assignment.ui.Screen.TrackingViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel {
        TrackingViewModel(
            repository = get(),
            networkMonitor = get()
        )
    }
}