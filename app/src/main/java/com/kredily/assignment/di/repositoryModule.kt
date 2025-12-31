package com.kredily.assignment.di

import com.kredily.assignment.domain.repository.LocationRepository
import com.kredily.assignment.domain.repository.LocationRepositoryImpl
import org.koin.dsl.module

val repositoryModule = module {
    single<LocationRepository> {
        LocationRepositoryImpl(get(), get(), get())
    }
}