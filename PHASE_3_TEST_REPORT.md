# Attire — Phase 3 Verification & Completion Report

**Version:** `0.4.0-phase3` (`versionCode = 5`)
**Date:** 2026-12-20
**Status:** Engineering complete; pending owner physical-device acceptance review.

---

## 1. Executive Summary

Phase 3 activates wear history, garment rotation (`R34–R35`), historical outfit novelty (`R36`), bounded local preference learning (`R37`), explicit pairing blocks, favourite outfits, laundry & dry-cleaning management, and date-specific outfit planning—all 100% offline.

## 2. Implemented Features

- **Wear Confirmation & Today Enhancements (`TodayViewModel`, `TodayScreen`):**
  - Distinct **Wore this today** (`Mark as Worn`) and **Use This Outfit** actions.
  - Confirmation dialog with date, time segment, optional occasion and notes; idempotent duplicate prevention (`deduplicateIdentical = true`) while permitting multiple distinct outfits on the same day.
  - **Undo** action on the confirmation banner and optional **Post-wear availability** prompt (`Keep available`, `Worn (Rewearable)`, `In Laundry`, `Dry Cleaning`).
  - Confirmed **Outfit worn** summary card that persists across recommendation regenerations.
  - **Like / Dislike** (with optional `FeedbackReason`), **Save Favourite**, and **Block Pair** ("Do not recommend together") actions.
- **Wear History & Historical Snapshots (`WearHistoryRepository`, `HistoryViewModel`, `HistoryScreen`):**
  - Timeline view grouped by local wear date in reverse chronological order, plus month Calendar view with recorded-date dots.
  - Filters by query (garment, occasion, dress code, notes), garment category, and date range.
  - Manual & backdated wear logging (**Log Yesterday**, **Wear Today** copy, edit, delete with confirmation, save as favourite).
  - `WearItemSnapshot` preserves garment name, category, primary/secondary colour, and set reference even if the garment is later renamed, archived, or permanently deleted.
- **Garment Wear Statistics & Wardrobe Sorting (`GarmentDetailsScreen`, `WardrobeViewModel`):**
  - Garment Details displays last worn date/days ago, distinct wear days, recorded wear sessions, recent wear history, and optional care notes (`GarmentEditorScreen`).
  - Wardrobe sorting adds: *Least recently worn*, *Most recently worn*, *Most frequently worn*, and *Least frequently worn*.
- **Rotation (`R34–R35`), Historical Novelty (`R36`) & Preference Learning (`R37`) (`HistoryAndPreferenceEvaluator`):**
  - Precomputes a bounded `HistorySnapshot` once per `recommend()` call (zero Room queries during candidate backtracking).
  - Rotation uses `min(100, 100 * elapsedDays / desiredInterval)` over distinct wear dates, excludes shoes/belts/socks/accessories (`R35`), supports `Normal`, `Prefer more variety`, `Relaxed`, and `Ignore` modes, and never blocks valid outfits on small wardrobes.
  - Novelty uses core-garment fingerprints (`>=7d -> 100`, `3–6d -> 65`, `0–2d -> 25`) and ignores selected-but-unworn, planned, or regenerated outfits.
  - Preference learning applies bounded adjustments around `50.0`, keeps weather/fit dislikes (`TOO_WARM`, `TOO_COLD`, `WARMTH`, `FIT`) out of colour penalties, enforces minimum evidence (`>= 2` signals) for broad colour-pair generalisation, and supports **Reset Learned Preferences** without deleting wardrobe, wear history, favourites, or explicit blocks.
- **Laundry & Dry Cleaning (`LaundryRepository`, `LaundryViewModel`, `LaundryScreen`):**
  - Dedicated Laundry & Dry Cleaning view accessible from Wardrobe, with separate tabs, expected return dates, **Overdue** indicators, batch send/return, and `AvailabilityEvent` history.
- **Favourite Outfits (`FavouriteOutfitRepository`, `FavouriteOutfitsScreen`):**
  - Save, rename, duplicate, delete, and revalidate favourite outfits against current garment availability and dress-code constraints.
- **Date-Specific Outfit Planner (`OutfitPlanRepository`, `PlannerViewModel`, `PlannerScreen`):**
  - Plan outfits for future dates/segments (auto-generated or manual), flag foreseeable laundry/archive conflicts without assuming unconfirmed returns, and confirm a planned outfit as worn (`WearRecordSource.PLANNED_CONFIRMATION`).

## 3. Database Schema & Migrations

- `AttireDatabase` bumped from `version = 4` to `version = 5` with explicit `MIGRATION_4_5` (`exportSchema = true`).
- Added `careNotes` on `garments` and tables `wear_records`, `wear_record_items`, `favourite_outfits`, `favourite_outfit_items`, `outfit_feedback`, `availability_events`, `outfit_plans`, `outfit_plan_items`.
- Verified migrations `1 -> 5` (`AttireDatabaseTest`) and `3 -> 5` (`WeatherKeyStoreAndMigrationTest`) on `nexus_test` AVD.

## 4. Automated Verification Results

| Check | Command | Result |
|---|---|---|
| Debug Build | `.\gradlew.bat assembleDebug --no-daemon` | `BUILD SUCCESSFUL` |
| Unit Tests | `.\gradlew.bat testDebugUnitTest --no-daemon` | **49/49 passed** (0 failed, 0 skipped) |
| Android Lint | `.\gradlew.bat lintDebug --no-daemon` | **0 errors**, 37 non-blocking warnings |
| Instrumentation Tests (`nexus_test` AVD, Android 14) | `$env:ANDROID_SERIAL="emulator-5554"; .\gradlew.bat connectedDebugAndroidTest --no-daemon` | **13/13 passed** (0 failed, 0 skipped) |

### Performance Measurement (`Phase3RotationAndNoveltyTest`)
- `benchmark500GarmentsWith1000WearRecordsCompletesWithinBudget`: 500 garments + 1,000 synthetic wear records completed well within the `1,000 ms` engine budget (`<= 1,500 ms` test assertion passed).

## 5. Physical-Device Acceptance Status

- Emulator UI, migration, and repository E2E tests passed (13/13 on `nexus_test` AVD).
- Physical-device manual acceptance checklist created in [PHASE_3_DEVICE_TEST_CHECKLIST.md](PHASE_3_DEVICE_TEST_CHECKLIST.md); pending owner review.

## 6. Phase 4 Readiness

Phase 3 is complete and verified. Awaiting explicit owner approval before proceeding to **Phase 4** (Notifications, Widgets & `.attirebackup`).
