# Architecture

## Overview

Attire uses a single-module (`:app`), feature-oriented MVVM architecture with unidirectional data flow, immutable UI state, manual dependency injection (`AppContainer`), and pure Kotlin domain logic.

## Package Structure

- `core/common` — Version and shared constants.
- `core/model` — Pure Kotlin domain models and stable-code enums.
- `core/database` — Room database (`AttireDatabase` v2 with `MIGRATION_1_2`) and DAOs (`GarmentDao`, `GarmentPhotoDao`, `GarmentSetDao`).
- `core/preferences` — Jetpack DataStore (`AppearancePreferencesRepository`, including `ThemeMode`, `useDynamicColor`, `defaultStyleProfile`, `wardrobeViewMode`).
- `core/design` — Material 3 theme (`AttireTheme` with Midnight Teal `#0D4248`, Frosted Mint `#B9DCD1`, Ivory `#E6F3EB`, Champagne Gold `#DCC18A`) and shared UI components (`LocalPhotoImage`, `ColorSwatchOption`).
- `core/navigation` — Navigation routes (`Today`, `Wardrobe`, `Planner`, `History`, `Settings`, `GarmentAdd`, `GarmentEdit`, `GarmentDetails`, `GarmentSets`).
- `data/local`, `data/repository` — Room mappers, `PhotoStorageManager`, `AndroidColorDetector`, `WardrobeRepository`, `GarmentSetRepository`.
- `domain/*` — Pure Kotlin domain logic and contracts (`ColorAnalyzer`, `GarmentNameGenerator`, compatibility contracts).
- `feature/*` — Compose screens and ViewModels (`today`, `wardrobe`, `planner`, `history`, `settings`).

## Key Engineering Decisions

- **Manual DI over Hilt/Dagger:** Keeps build fast and avoids unnecessary abstraction for a single-module personal app.
- **Stable String Codes in Persistence:** Enum `code` strings are stored in Room and DataStore rather than ordinals to keep migrations safe.
- **Bounded Local Bitmap Decoding:** Photos are imported via Android Photo Picker or `FileProvider` camera capture, resized on `Dispatchers.IO` (`1600 px` max edge, `320 px` thumbnails), and decoded off the main thread without external image libraries.
- **System Backup Disabled (`android:allowBackup="false"`):** Prevents unintended cloud/device-transfer export of private wardrobe data; portable encrypted backups will be handled explicitly in Phase 4.
