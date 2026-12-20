# Architecture

## Overview

Attire uses a single-module (`:app`), feature-oriented MVVM architecture with unidirectional data flow, immutable UI state, manual dependency injection (`AppContainer`), and pure Kotlin domain logic.

## Package Structure

- `core/common` — Version (`0.4.0-phase3`, Rulebook `1.0`) and shared constants.
- `core/model` — Pure Kotlin domain models (`Garment`, `DressCodeTemplate`, `Outfit`, `OutfitContext`, `WeatherContext`, `WearRecord`, `FavouriteOutfit`, `OutfitFeedback`, `AvailabilityEvent`, `OutfitPlan`, `RotationConfig`, `StyleProfile`, `ScoringWeights`).
- `core/database` — Room database (`AttireDatabase` v5 with `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`) and DAOs.
- `core/preferences` — Jetpack DataStore (`AppearancePreferencesRepository`).
- `core/design` — Material 3 theme (`AttireTheme`) and shared UI components.
- `core/navigation` — Navigation routes (`Today`, `Wardrobe`, `Planner`, `History`, `Settings`, `WeatherSettings`, `Templates`, `ManualBuilder`, `GarmentAdd/Edit/Details`, `GarmentSets`, `Laundry`, `FavouriteOutfits`).
- `data/local`, `data/remote`, `data/repository` — Room mappers, `PhotoStorageManager`, `AndroidColorDetector`, `AndroidKeystoreApiKeyStore`, `WeatherApiClient`, `WeatherRepository`, `WardrobeRepository`, `GarmentSetRepository`, `DressTemplateRepository`, `SelectedOutfitRepository`, `WearHistoryRepository`, `FavouriteOutfitRepository`, `FeedbackRepository`, `LaundryRepository`, `OutfitPlanRepository`.
- `domain/compatibility` — Pure Kotlin recommendation engine (`RulebookCatalog`, `CompatibilityMatrices`, `HardConstraintEvaluator`, `StyleAndWeatherEvaluator`, `HistoryAndPreferenceEvaluator`, `DeterministicRecommendationEngine`).
- `domain/outfit` — `BuiltInTemplates` (9 configurable templates) and `OutfitInteractionEngine` (swap & manual builder validation).
- `domain/weather` — Pure Kotlin `HourlyWeatherAggregator` (timezone-aware period aggregation & elapsed-hour filtering).
- `domain/wardrobe` — `ColorAnalyzer`, `GarmentNameGenerator`.
- `feature/*` — Compose screens and ViewModels (`today`, `wardrobe`, `planner`, `history`, `settings`).
