package com.attire.wardrobe

import android.app.Application
import com.attire.wardrobe.automation.DailyPreparationCoordinator
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.backup.AndroidKeystoreBackupCredentialStore
import com.attire.wardrobe.data.backup.BackupArchiveManager
import com.attire.wardrobe.data.backup.BackupCredentialStore
import com.attire.wardrobe.data.local.AndroidColorDetector
import com.attire.wardrobe.data.local.AndroidKeystoreApiKeyStore
import com.attire.wardrobe.data.local.ApiKeyStore
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.remote.WeatherApiClient
import com.attire.wardrobe.data.repository.DressScheduleRepository
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.FavouriteOutfitRepository
import com.attire.wardrobe.data.repository.FeedbackRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.MaintenanceRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.RuleCustomizationRepository
import com.attire.wardrobe.data.repository.ScheduleImportRepository
import com.attire.wardrobe.data.repository.SelectedOutfitRepository
import com.attire.wardrobe.data.repository.TripRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.data.repository.WeatherRepository
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.outfit.MultiDayPlannerEngine
import com.attire.wardrobe.domain.outfit.OutfitInteractionEngine
import com.attire.wardrobe.domain.outfit.PackingAssistantEngine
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

    val wearHistoryRepository: WearHistoryRepository by lazy {
        WearHistoryRepository(
            database = database,
            wearRecordDao = database.wearRecordDao()
        )
    }

    val favouriteOutfitRepository: FavouriteOutfitRepository by lazy {
        FavouriteOutfitRepository(
            database = database,
            dao = database.favouriteOutfitDao()
        )
    }

    val feedbackRepository: FeedbackRepository by lazy {
        FeedbackRepository(
            dao = database.outfitFeedbackDao(),
            preferencesRepository = appearancePreferencesRepository
        )
    }

    val laundryRepository: LaundryRepository by lazy {
        LaundryRepository(
            database = database,
            garmentDao = database.garmentDao(),
            availabilityEventDao = database.availabilityEventDao()
        )
    }

    val maintenanceRepository: MaintenanceRepository by lazy {
        MaintenanceRepository(
            dao = database.maintenanceEventDao()
        )
    }

    val outfitPlanRepository: OutfitPlanRepository by lazy {
        OutfitPlanRepository(
            database = database,
            dao = database.outfitPlanDao()
        )
    }

    val dressScheduleRepository: DressScheduleRepository by lazy {
        DressScheduleRepository(
            database = database,
            dao = database.dressScheduleDao()
        )
    }

    val tripRepository: TripRepository by lazy {
        TripRepository(
            database = database,
            tripDao = database.tripDao()
        )
    }

    val ruleCustomizationRepository: RuleCustomizationRepository by lazy {
        RuleCustomizationRepository(
            database = database,
            dao = database.ruleCustomizationDao()
        )
    }

    val scheduleImportRepository: ScheduleImportRepository by lazy {
        ScheduleImportRepository(
            dao = database.importSourceDao()
        )
    }

    val multiDayPlannerEngine: MultiDayPlannerEngine by lazy {
        MultiDayPlannerEngine(recommendationEngine)
    }

    val packingAssistantEngine: PackingAssistantEngine by lazy {
        PackingAssistantEngine(multiDayPlannerEngine)
    }

    val backupCredentialStore: BackupCredentialStore by lazy {
        AndroidKeystoreBackupCredentialStore(application)
    }

    val backupArchiveManager: BackupArchiveManager by lazy {
        BackupArchiveManager(
            context = application,
            database = database,
            preferencesRepository = appearancePreferencesRepository,
            photoStorageManager = photoStorageManager
        )
    }

    val dailyPreparationCoordinator: DailyPreparationCoordinator by lazy {
        DailyPreparationCoordinator(
            wardrobeRepository = wardrobeRepository,
            garmentSetRepository = garmentSetRepository,
            dressTemplateRepository = dressTemplateRepository,
            selectedOutfitRepository = selectedOutfitRepository,
            wearHistoryRepository = wearHistoryRepository,
            outfitPlanRepository = outfitPlanRepository,
            favouriteOutfitRepository = favouriteOutfitRepository,
            feedbackRepository = feedbackRepository,
            weatherRepository = weatherRepository,
            preferencesRepository = appearancePreferencesRepository,
            recommendationEngine = recommendationEngine,
            tripRepository = tripRepository,
            ruleCustomizationRepository = ruleCustomizationRepository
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
