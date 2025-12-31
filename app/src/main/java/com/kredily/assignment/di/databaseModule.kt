package com.kredily.assignment.di

import androidx.room.Room
import com.kredily.assignment.data.database.AppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {

    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "app_database"
        )
        .fallbackToDestructiveMigration()
        .build()
    }

    single { get<AppDatabase>().locationDao() }
}
