package io.appfactory.kerfcraft

import android.app.Application

class KerfCraftApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
