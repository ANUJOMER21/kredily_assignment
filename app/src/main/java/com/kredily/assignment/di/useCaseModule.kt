package com.kredily.assignment.di

import com.kredily.assignment.domain.usecase.SaveLocationUseCase
import com.kredily.assignment.domain.usecase.SyncPendingLocationsUseCase
import org.koin.dsl.module

val useCaseModule = module {
    factory { SaveLocationUseCase(get()) }
    factory { SyncPendingLocationsUseCase(get()) }
}