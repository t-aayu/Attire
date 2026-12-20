# Architecture

## Overview

Attire uses a single-module (`:app`), feature-oriented MVVM architecture with unidirectional data flow, immutable UI state, manual dependency injection (`AppContainer`), and pure Kotlin domain contracts.

## Package Structure

- `core/common` — Version and shared constants.
- `core/model` — Pure Kotlin domain models and stable-code enums.
- `core/database` — Room database (`AttireDatabase`) and DAOs.
- `core/preferences` — Jetpack DataStore (`AppearancePreferencesRepository`).
- `core/design` — Material 3 theme (`AttireTheme` supporting System, Light, Dark, AMOLED, Dynamic Colour) and shared UI components.
- `core/navigation` — Navigation routes and primary bottom destinations.
- `data/local`, `data/repository` — Room-to-domain mappers and repositories.
- `domain/*` — Pure Kotlin contracts (`compatibility`, `wardrobe`, `outfit`, `weather`, `preference`) independent of Android UI, Room, and network.
- `feature/*` — Compose screens and ViewModels (`today`, `wardrobe`, `planner`, `history`, `settings`, `onboarding`).

## Key Engineering Decisions (Phase 0)

- **Manual DI over Hilt/Dagger:** Keeps build fast and avoids unnecessary abstraction for a single-module personal app.
- **Stable String Codes in Persistence:** Enum `code` strings are stored in Room and DataStore rather than ordinals to keep migrations safe.
- **System Backup Disabled (`android:allowBackup="false"`):** Prevents unintended cloud/device-transfer export of private wardrobe data; portable encrypted backups will be handled explicitly in Phase 4.
- **AGP 9.0.1 + Kotlin 2.3.20 + KSP 2.3.6:** Verified compatible with Room 2.7.1 and Compose BOM 2026.03.01.
