package com.kredily.assignment.di

import com.kredily.assignment.network.NetworkMonitor
import org.koin.dsl.module

val networkModule = module {
    single { NetworkMonitor(get()) }
}