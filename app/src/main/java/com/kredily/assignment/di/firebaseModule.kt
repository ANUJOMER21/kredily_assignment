package com.kredily.assignment.di

import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import com.kredily.assignment.data.remote.firebase.RealtimeDatabaseLocationDataSource
import org.koin.dsl.module

val firebaseModule = module {
    single<FirebaseDatabase> {
        Firebase.database
    }

    single {
        RealtimeDatabaseLocationDataSource(get())
    }
}
