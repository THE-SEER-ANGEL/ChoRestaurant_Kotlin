package com.chillrestaurant.app

import android.app.Application
import com.chillrestaurant.app.di.AppContainer

/**
 * Application class for Chill Restaurant.
 * Initializes `AppContainer` once when the app starts so screens and ViewModels
 * can access `sessionDataStore` and `apiService`.
 */
class ChillApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
