package com.kredily.assignment.util

import android.content.Context
import com.google.firebase.FirebaseApp
import com.kredily.assignment.di.firebaseModule
import org.koin.core.context.loadKoinModules

object FirebaseInitializer {

    private var isFirebaseInitialized = false

    fun initialize(context: Context) {
        if (isFirebaseInitialized) return
        FirebaseApp.initializeApp(context)
        loadKoinModules(firebaseModule)
        isFirebaseInitialized = true
    }
}
