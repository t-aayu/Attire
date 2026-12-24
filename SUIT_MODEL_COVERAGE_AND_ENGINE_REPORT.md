# Attire — Suit Model Correction, Wardrobe Coverage Redesign and Engine Report

**Application:** Attire (`com.attire.wardrobe`)  
**Debug Package:** `com.attire.wardrobe.debug` (`applicationIdSuffix = ".debug"`)  
**Date:** 2026-12-23  

## 1. Root Causes Confirmed in Existing Code
1. **Incorrect suit representation:** `BuiltInTemplates` allowed `GarmentCategory.SUIT` inside `BLAZER` slots alongside independent `TROUSERS`, while matching-suit templates required separately linked `SUIT_JACKET` + `SUIT_TROUSERS` `GarmentSet` records. Single-entry `SUIT` garments could be treated as blazers or fail matching-suit eligibility.
2. **Incorrect wardrobe coverage:** `WardrobeCoverageEngine` checked matching suits solely via `GarmentSet` membership, ignored `DIRTY` condition and `isEnabled` template flags, deduplicated gaps by display title instead of semantic requirement key, and emitted a misleading `LIMITED_OPTIONS` cold-weather warning for ordinary formal shirts/trousers.
3. **Candidate starvation:** `DeterministicRecommendationEngine.buildOrderedSlotPools` sorted eligible items by `isFavourite` + `id`, capped mandatory pools at 16 and optional pools at 6, and collapsed optional items by `(colour, warmth, pattern)`.
4. **Insufficient template exploration & regeneration:** `recommend()` returned the first template that succeeded; `TodayViewModel` only excluded exact `fingerprint()` on Regenerate, allowing the same tie/shirt/blazer to repeat; `HistoryAndPreferenceEvaluator` averaged rotation across all core roles so a high-scoring tie could win all week.

## 2. Architecture Changes
- Introduced `GarmentRoleResolver` (`domain/wardrobe/GarmentRoleResolver.kt`) as the single source of truth for garment-to-role resolution across recommendation, hard constraints, swaps, coverage, and details.
- Added `OutfitSlotRole.COMPLETE_SUIT` (`core/model/OutfitModels.kt`) so an atomic complete `SUIT` garment fulfils both upper and lower suit requirements as one physical item without violating `R05`.
- Separated debug builds via `applicationIdSuffix = ".debug"` in `app/build.gradle.kts` so debug/instrumentation builds never conflict with or uninstall the release app.

## 3. Complete Suit Handling Implementation
- `GarmentRoleResolver.suitComposition` distinguishes:
  - `COMPLETE_SUIT` (default for `GarmentCategory.SUIT` without component subtype/set role),
  - `SUIT_JACKET_COMPONENT` / `SUIT_TROUSERS_COMPONENT` (via `subtype` or `GarmentSet`),
  - `BLAZER` (upper-body only), and `NEHRU_JACKET` (sleeveless formal layer).
- Removed `GarmentCategory.SUIT` from `BLAZER` slots in `BuiltInTemplates`.
- `HardConstraintEvaluator` validates `COMPLETE_SUIT` (rejecting pairing with separate `TROUSERS`/`SUIT_TROUSERS`), preserves linked `GarmentSet` support (`R04`), and includes `COMPLETE_SUIT` in `R_FORMAL_LAYER`.
- `StyleAndWeatherEvaluator` treats `COMPLETE_SUIT` as `isLinkedMatchingSet = true` (no separates penalty) and evaluates it against shirt, tie, shoes, sweater, and overcoat.
- `ReusabilityEvaluator` and wear history count `COMPLETE_SUIT` once per wear record.

## 4. Wardrobe Coverage Changes
- Refactored `WardrobeCoverageEngine.analyze` to use `GarmentRoleResolver`, evaluate only `!isArchived && isEnabled` templates, support optional `SeasonalClassification` filtering, recognize complete `SUIT` garments alongside linked `GarmentSet`s, and distinguish `INCOMPLETE_MATCHING_SET` from `TEMPORARILY_UNAVAILABLE` (`DIRTY` / `LAUNDRY` / `DRY_CLEANING`).
- Deduplicated gaps by canonical semantic key (`MISSING_ROLE:*`, `UNAVAILABLE_ROLE:*`, `MISSING_MATCHING_SUIT`, `INCOMPLETE_MATCHING_SET`, `UNKNOWN_COLOUR_METADATA`) with `affectedTemplateIds` and `affectedTemplateNames`.
- Removed the misleading cold-weather warning for ordinary formal shirts/trousers.
- Added `WardrobeCoverageEngine.analyzeGarmentCompatibility` and surfaced **Compatible Combinations**, complete-suit supporting description (`"Includes matching jacket and trousers"`), status/restriction diagnostics, and **"Build outfit with this item"** in `GarmentDetailsScreen` + `TodayViewModel`.

## 5. Candidate Selection Improvements
- `buildOrderedSlotPools` now orders candidates by `sessionAvoidRepeatGarmentIds` (not-avoided first), **least recently worn first** (`lastWornDateByGarment`), `isFavourite` soft tie-breaker, and `id`, without dropping distinct garments of identical `(colour, warmth, pattern)`.
- Widened primary caps (`24` mandatory, `12` optional) and added **progressive widening** (`widened = true` across full `eligible` pools) if the initial shortlist produces no valid outfit within `timeBudgetMs`.

## 6. Template Exploration Improvements
- Added `RecommendationRequest.automaticTemplateExploration` (`true` for automatic multi-template exploration across enabled approved templates within a shared `timeBudgetMs`, `false` for strict single-template mode).

## 7. Regeneration Behaviour
- `TodayViewModel` adds core garments (`SHIRT`, `TROUSERS`, `SUIT_TROUSERS`, `BLAZER`, `SUIT_JACKET`, `NEHRU_JACKET`, `TIE`) from the previous outfit to `sessionAvoidRepeatGarmentIds` on Regenerate (respecting locked garments).
- `HistoryAndPreferenceEvaluator` blends `0.65 * average + 0.35 * minRecency` so consecutive-day repeats are meaningfully penalised across weekly plans.
- `RecommendationResult.exhaustedAllAlternatives` distinguishes having cycled all valid alternatives from hitting `timeBudgetMs`.

## 8. Data Migration and Compatibility Details
- Zero destructive schema changes: `OutfitSlotRole.COMPLETE_SUIT` is stored as a string role code in existing Room and backup schemas (Room v10, Backup v5).
- Existing garments, sets, photos, wear records, and user-edited templates remain intact.

## 9. Automated Test Results
Executed `.\gradlew.bat assembleDebug testDebugUnitTest lintDebug compileDebugAndroidTestKotlin --no-daemon`:
- **Unit Tests:** **89 / 89 passed** (`0` failed, `0` skipped) — including `SuitCoverageAndFairnessTest`, `SimplifiedTemplateEngineAndQuickCheckTest`, `BrandAndNamingTest`, `GarmentReusabilityAndLayeringTest`, `Rulebook50FixturesTest`, `Phase5EnginesAndPerformanceTest`.
- **Android Lint:** **0 errors** (`58` warnings).
- **Debug & AndroidTest Compilation:** `assembleDebug` and `compileDebugAndroidTestKotlin` succeeded.
- **Instrumentation Tests (`connectedDebugAndroidTest`):** Not run in this verification pass because no device/emulator was connected.

## 10. Measured Performance Results
Measured in `SuitCoverageAndFairnessTest.performanceBenchmark_50_100_250_500_garments` (JVM unit test with `automaticTemplateExploration = true` across all enabled built-in templates):
- **50 garments:** `recommend = 1243.18 ms`, `coverage = 53.48 ms`
- **100 garments:** `recommend = 1196.18 ms`, `coverage = 9.67 ms`
- **250 garments:** `recommend = 1273.40 ms`, `coverage = 24.83 ms`
- **500 garments:** `recommend = 1428.41 ms`, `coverage = 22.64 ms`

*(Note: Recommendation operates within a bounded `timeBudgetMs` and `maxEvaluatedCandidates` budget rather than exhaustive Cartesian enumeration.)*

## 11. Remaining Limitations
- Physical-device UI verification of the redesigned `WardrobeInsightsScreen`, `GarmentDetailsScreen` ("Build outfit with this item"), and `TodayScreen` automatic/specific template toggle has not yet been executed in this session.
- `connectedDebugAndroidTest` awaits an attached emulator or device (now safely isolated as `com.attire.wardrobe.debug`).

## 12. Physical-Device Testing Checklist
- [ ] Verify `com.attire.wardrobe.debug` installs alongside release `com.attire.wardrobe` without uninstalling or overwriting release data.
- [ ] Add a complete `Suit` garment without separate jacket/trouser entries; confirm **Wardrobe Insights** shows no missing-suit gap and **Today** recommends it as one atomic `Complete Suit` item.
- [ ] Tap **Regenerate** repeatedly on **Today** and verify shirts, trousers, jackets, and ties rotate across valid alternatives.
- [ ] Open a garment in **Wardrobe → Details**, inspect **Compatible Combinations**, and tap **Build outfit with this item**.

## 13. Important Modified Files
- `app/build.gradle.kts`
- `app/src/main/java/com/attire/wardrobe/core/model/OutfitModels.kt`
- `app/src/main/java/com/attire/wardrobe/core/model/Phase5Models.kt`
- `app/src/main/java/com/attire/wardrobe/domain/wardrobe/GarmentRoleResolver.kt`
- `app/src/main/java/com/attire/wardrobe/domain/wardrobe/WardrobeCoverageEngine.kt`
- `app/src/main/java/com/attire/wardrobe/domain/outfit/BuiltInTemplates.kt`
- `app/src/main/java/com/attire/wardrobe/domain/outfit/OutfitInteractionEngine.kt`
- `app/src/main/java/com/attire/wardrobe/domain/compatibility/RulebookContracts.kt`
- `app/src/main/java/com/attire/wardrobe/domain/compatibility/HardConstraintEvaluator.kt`
- `app/src/main/java/com/attire/wardrobe/domain/compatibility/StyleAndWeatherEvaluator.kt`
- `app/src/main/java/com/attire/wardrobe/domain/compatibility/HistoryAndPreferenceEvaluator.kt`
- `app/src/main/java/com/attire/wardrobe/domain/compatibility/DeterministicRecommendationEngine.kt`
- `app/src/main/java/com/attire/wardrobe/feature/today/TodayViewModel.kt`
- `app/src/main/java/com/attire/wardrobe/feature/insights/WardrobeInsightsViewModel.kt`
- `app/src/main/java/com/attire/wardrobe/feature/insights/WardrobeInsightsScreen.kt`
- `app/src/main/java/com/attire/wardrobe/feature/wardrobe/GarmentDetailsScreen.kt`
- `app/src/main/java/com/attire/wardrobe/MainActivity.kt`
- `app/src/test/java/com/attire/wardrobe/SuitCoverageAndFairnessTest.kt`
- `app/src/test/java/com/attire/wardrobe/Phase5EnginesAndPerformanceTest.kt`
