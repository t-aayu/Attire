# Attire — Garment Reusability and Layering Intelligence Update Test Report

**Application:** Attire (`com.attire.wardrobe`)  
**Date:** 2026-12-21  

## 1. Implemented Features
- **Nehru Jacket Category (`NEHRU_JACKET`):** Replaced `WAISTCOAT` in `GarmentCategory.activeEntries` and `OutfitSlotRole`, while retaining `WAISTCOAT` as a legacy/historical value for backwards compatibility and adding `WardrobeRepository.convertWaistcoatsToNehruJackets()` (also exposed in Settings). Updated `BuiltInTemplates` (`formalWinter`, `formalSummer`, `loungeSuit`, `traditionalFormal`).
- **Shirt Ironing Type (`ShirtIroningType`):** Added `PERMAPRESS_NON_IRON`, `REGULAR_IRON`, and `UNKNOWN` for shirt garments (`GarmentEditorScreen`, `WardrobeRepository.bulkSetShirtIroningType`). Never inferred from photographs; existing shirts default to `UNKNOWN`.
- **Contextual Shirt Reusability (`ReusabilityEvaluator`):**
  - `PERMAPRESS_NON_IRON`: `2` wears with Nehru Jacket / exposed sleeves; `3` wears with Blazer, Suit Jacket, or non-removable Overcoat.
  - `REGULAR_IRON`: `1` wear with Nehru Jacket / exposed sleeves; `2` wears with Blazer, Suit Jacket, or non-removable Overcoat.
  - Bare shirt (no sleeve-covering layer): `1` wear. `UNKNOWN`: conservative `1` exposed / `2` covered.
  - Removable Overcoat (`overcoatRemovedIndoors = true`): evaluates underlying combination (e.g. Shirt + Nehru Jacket + removable Overcoat uses Nehru Jacket limit).
- **Working Environment & Trouser Reusability (`WorkingEnvironment`):**
  - `CLEAN_INDOOR` (`3` wears), `NORMAL_MIXED` (`2` wears), `DUSTY_FIELD` (`1` wear), `CUSTOM` (configurable).
  - Conservative mixed-environment rule: any `DUSTY_FIELD` wear since last cleaning caps trouser clean-wear allowance at the dusty limit until marked clean or `INSPECTED_REUSABLE`.
- **Maintenance Actions & Derived Counters (`MaintenanceRepository`, `GarmentMaintenanceEventEntity`):**
  - Counters (`lifetimeWears`, `lastWornDateIso`, `wearsSinceCleaning`, `wearsSinceIroning`) derived from confirmed `WearRecord`s (deduplicating continuous same-day sessions) and `GarmentMaintenanceEvent`s (`IRONED`, `CLEANED`, `INSPECTED_REUSABLE`).
  - `GarmentDetailsScreen` displays shirt/trouser reusability and quick actions (`Mark as Ironed`, `Mark as Clean`, `Mark Reusable`).
- **Multi-Day Planning & Recommendation Integration:**
  - `DeterministicRecommendationEngine` evaluates candidate-specific reusability while keeping the 6 scoring weights unchanged and preserving laundry/archive/dress-code precedence.
  - `MultiDayPlannerEngine` simulates `wearsSinceCleaning` and `wearsSinceIroning` across planned days without mutating actual counters.

## 2. Database Migration & Backup Compatibility
- **Room v8 (`MIGRATION_7_8`):** Adds `shirtIroningTypeCode`, `customMaxWearsSinceCleaning`, `customMaxWearsSinceIroning` to `garments`; `workingEnvironmentCode` to `wear_records`; and creates `garment_maintenance_events` (`app/schemas/com.attire.wardrobe.core.database.AttireDatabase/8.json`).
- **Backup v3 (`BackupArchiveModels.CURRENT_FORMAT_VERSION = 3`):** Exports `maintenanceEvents`, shirt ironing types, custom limits, `workingEnvironmentCode`, and reusability settings, remaining backwards-compatible with v1 and v2 backups.

## 3. Automated Test & Build Verification
- **Unit Tests (`.\gradlew.bat testDebugUnitTest --no-daemon`):** **68 / 68 passed** (`0` failed, `0` skipped) — including `GarmentReusabilityAndLayeringTest`.
- **Instrumentation Tests (`.\gradlew.bat connectedDebugAndroidTest --no-daemon` on `nexus_test` AVD, Android 14):** **24 / 24 passed** (`0` failed, `0` skipped) — including `ReusabilityMigrationAndBackupTest` (`MIGRATION_7_8`, Waistcoat conversion, bulk ironing type, v3 backup round-trip) and `1 -> 8` / `3 -> 8` migrations.
- **Android Lint (`.\gradlew.bat lintDebug --no-daemon`):** **0 errors** (`58` warnings).
- **Debug & Signed Release Builds (`assembleDebug`, `assembleRelease`):** Both succeeded.

## 4. Known Limitations & Physical-Device Checklist
- Bulk shirt ironing-type selection is exposed in `WardrobeRepository.bulkSetShirtIroningType`; multi-select toolbar wiring in `WardrobeScreen` can be expanded if desired, while individual editing is available in `GarmentEditorScreen`.
- Physical-device checks:
  - [ ] Create a Nehru Jacket garment and convert any legacy Waistcoat in Settings.
  - [ ] Set a shirt to Regular Iron, log 1 wear, and verify Garment Details shows `Needs ironing` for Nehru Jacket and `1 wear remaining` for Blazer/Suit.
  - [ ] Verify Today recommends Blazer over Nehru Jacket for that shirt, and test `Mark as Ironed` / `Mark as Clean` / `Mark Reusable`.
  - [ ] Test Dusty / Field Intensive vs Clean / Mostly Indoor trouser limits and backup/restore v3.
