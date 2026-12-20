package com.attire.wardrobe

import android.app.Application
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.local.AndroidColorDetector
import com.attire.wardrobe.data.local.AndroidKeystoreApiKeyStore
import com.attire.wardrobe.data.local.ApiKeyStore
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.remote.WeatherApiClient
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.SelectedOutfitRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WeatherRepository
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.outfit.OutfitInteractionEngine
import com.attire.wardrobe.domain.wardrobe.ColorDetector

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

    val photoStorageManager: PhotoStorageManager by lazy {
        PhotoStorageManager(application)
    }

    val colorDetector: ColorDetector by lazy {
        AndroidColorDetector(photoStorageManager)
    }

    val wardrobeRepository: WardrobeRepository by lazy {
        WardrobeRepository(
            database = database,
            garmentDao = database.garmentDao(),
            photoDao = database.garmentPhotoDao(),
            photoStorageManager = photoStorageManager
        )
    }

    val garmentSetRepository: GarmentSetRepository by lazy {
        GarmentSetRepository(
            database = database,
            garmentDao = database.garmentDao(),
            garmentSetDao = database.garmentSetDao()
        )
    }

    val dressTemplateRepository: DressTemplateRepository by lazy {
        DressTemplateRepository(
            database = database,
            dao = database.dressTemplateDao()
        )
    }

    val selectedOutfitRepository: SelectedOutfitRepository by lazy {
        SelectedOutfitRepository(
            database = database,
            dao = database.selectedOutfitDao()
        )
    }

    val recommendationEngine: OutfitRecommendationEngine by lazy {
        DeterministicRecommendationEngine()
    }

    val outfitInteractionEngine: OutfitInteractionEngine by lazy {
        OutfitInteractionEngine()
    }

    val weatherApiKeyStore: ApiKeyStore by lazy {
        AndroidKeystoreApiKeyStore(application)
    }

    val weatherApiClient: WeatherApiClient by lazy {
        WeatherApiClient()
    }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(
            database = database,
            weatherDao = database.weatherDao(),
            apiKeyStore = weatherApiKeyStore,
            apiClient = weatherApiClient,
            preferencesRepository = appearancePreferencesRepository
        )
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
