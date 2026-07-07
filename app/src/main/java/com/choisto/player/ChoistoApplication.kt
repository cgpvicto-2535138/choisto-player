package com.choisto.player

import android.app.Application
import coil3.SingletonImageLoader

class ChoistoApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // Route all Coil image requests through the authenticated loader.
        SingletonImageLoader.setSafe { container.imageLoader }
    }
}
