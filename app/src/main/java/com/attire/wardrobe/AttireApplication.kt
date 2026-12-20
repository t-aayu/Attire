package com.attire.wardrobe

import android.app.Application
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.repository.WardrobeRepository

/**
 * Manual dependency injection container for Attire.
 */
class AppContainer(application: Application) {
    val database: AttireDatabase by lazy {
        AttireDatabase.build(application)
    }

    val appearancePreferencesRepository: AppearancePreferencesRepository by lazy {
        AppearancePreferencesRepository(application)
    }

    val wardrobeRepository: WardrobeRepository by lazy {
        WardrobeRepository(database.garmentDao())
    }
}

class AttireApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
