# Attire — Garment Condition and Layering Update Test Report

**Application:** Attire (`com.attire.wardrobe`)  
**Date:** 2026-12-21  

## 1. Summary of Changes
This update refines the Garment Reusability and Layering Intelligence Update per owner supplementary instructions:

1. **Withdrew Automatic Environment-Based Trouser Reusability:**
   - Removed `WorkingEnvironment`-based trouser wear limits and automatic exhaustion from `ReusabilityEvaluator`, `SettingsScreen`, and `GarmentDetailsScreen`.
   - Trousers remain eligible regardless of wear count unless manually marked `DIRTY` or sent to laundry.
   - Retained `workingEnvironmentCode` column in `wear_records` as a nullable legacy field for non-destructive Room/backup compatibility.
2. **Garment Condition Management (`GarmentCondition`):**
   - Added `READY`, `WORN_REUSABLE`, `NEEDS_IRONING`, and `DIRTY` (`Garment.condition`).
   - `DIRTY` garments are excluded from automatic recommendations (`HardConstraintEvaluator`).
   - `NEEDS_IRONING` and shirt ironing limits act as soft presentation preferences + warnings (preferring fresh/covered shirts, never creating artificial no-valid-outfit failures).
3. **Thermal Innerwear (`THERMAL_INNERWEAR`) & 5-Level Layering:**
   - Added `GarmentCategory.THERMAL_INNERWEAR` (`Upper-body thermal`, `Lower-body thermal`) and `OutfitSlotRole.THERMAL_TOP` / `THERMAL_BOTTOM`.
   - Updated `BuiltInTemplates` (`formalWinter`, `loungeSuit`) and `StyleAndWeatherEvaluator` so concealed thermal innerwear contributes to weather/warmth only, never to visible colour/pattern/accent scores.
   - Simplified ordinary shirt/trouser warmth (`UNKNOWN` shirt warmth defaults neutrally without dominating ranking).
4. **Laundry Screen Organisation (`LaundryScreen`, `LaundryViewModel`):**
   - Added **Dirty** and **Ironing** tabs alongside **Laundry**, **Dry Clean**, and **History**, supporting bulk `Send All to Laundry`, `Mark Ready`, and `Mark All Ironed` without conflating dirty-list placement with laundry-sent events.

## 2. Database Migration & Backup Compatibility
- **Room v9 (`MIGRATION_8_9`):** Adds `conditionCode TEXT NOT NULL DEFAULT 'READY'` and `index_garments_conditionCode` to `garments` (`app/schemas/com.attire.wardrobe.core.database.AttireDatabase/9.json`).
- **Backup v4 (`BackupArchiveModels.CURRENT_FORMAT_VERSION = 4`):** Exports `conditionCode` on `BackupGarment` and `THERMAL_INNERWEAR` / `NEHRU_JACKET` categories, remaining backwards-compatible with v1–v3 backups.

## 3. Automated Test & Verification Results
- **Unit Tests (`.\gradlew.bat testDebugUnitTest --no-daemon`):** **69 / 69 passed** (`0` failed, `0` skipped) — including `GarmentReusabilityAndLayeringTest` (`THERMAL_INNERWEAR`, `DIRTY` exclusion, soft ironing suggestions, `NEHRU_JACKET` sleeve-exposure detection even in `BLAZER` slot).
- **Instrumentation Tests (`.\gradlew.bat connectedDebugAndroidTest --no-daemon` on `nexus_test` AVD, Android 14):** **24 / 24 passed** (`0` failed, `0` skipped) — including `MIGRATION_1_2` through `MIGRATION_8_9`, `ReusabilityMigrationAndBackupTest`, and `Phase6HardeningTest`.
- **Android Lint (`.\gradlew.bat lintDebug --no-daemon`):** **0 errors** (`58` warnings).
- **Signed Release Build (`.\gradlew.bat assembleRelease --no-daemon`):** `BUILD SUCCESSFUL`.

## 4. Physical-Device Acceptance Checklist
- [ ] Verify **Laundry & Dry Cleaning** tabs (`Laundry`, `Dry Clean`, `History`, `Dirty`, `Ironing`).
- [ ] Mark trousers `Dirty`, confirm exclusion from **Today**, send to laundry, return as clean, and confirm eligibility returns.
- [ ] Add an Upper-body **Thermal Innerwear** garment and verify cold-weather recommendations include it without affecting shirt/jacket colour pairing.
- [ ] Test a `Regular Iron` shirt worn once: verify **Today** prefers a Blazer over a Nehru Jacket and shows an ironing suggestion rather than failing if only Nehru Jacket exists.
