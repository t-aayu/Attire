# Attire — Natural Outfit Diversity, Recommendation Quality, and Transparent Fashion Rulebook Report

## 1. Summary

Implemented the **Natural Outfit Diversity, Recommendation Quality, and Transparent Fashion Rulebook** addendum on top of the Suit Model Correction and Wardrobe Coverage Redesign baseline.

## 2. Quality-Controlled Recommendation Diversity

- **Quality Bands & Centralised Thresholds (`RulebookContracts.kt`):**
  - Added `OutfitQualityBand`:
    - `PREFERRED` (`"Recommended"`): `totalScore >= 75.0`, `colour >= 55.0`, `patternAndStyle >= 55.0`.
    - `ACCEPTABLE` (`"Good alternative"`): `totalScore >= 60.0`, `colour >= 50.0`, `patternAndStyle >= 50.0`.
    - `LOW_CONFIDENCE` (`"Less preferred"`): below `ACCEPTABLE` thresholds or failing component guards.
  - Centralised all thresholds in `QualityThresholds.classify(...)` so a high total score cannot conceal poor colour or pattern compatibility.
- **Recommendation Style (`RecommendationStyle`):**
  - Added `CONSISTENT`, `BALANCED` (default), and `VARIED` options persisted in `AppearancePreferences` (`recommendation_style`) and configurable in `SettingsScreen`.
- **Selection Engine (`DeterministicRecommendationEngine.kt`):**
  - `finalizeRankedSelection` & `selectQualityControlledPrimary`:
    - Preserves all hard constraints (`R01–R07`), locks, exclusions, and blocked pairings (`PAIRING_BLOCK`).
    - Explores `PREFERRED` and `ACCEPTABLE` outfits before failing; when only `LOW_CONFIDENCE` combinations exist and `allowLowConfidenceFallback == false`, returns `primaryOutfit = null` with `hasOnlyLowConfidenceOutfits = true` and a plain-language diagnostic.
    - Deduplicates optional-layer/accessory variants per core outfit before diversity selection so recommended thermal layers, belts, and socks are not dropped.
    - Uses deterministic seeded selection (`diversitySeed`, date, and regeneration count) within style-dependent score windows (`CONSISTENT`, `BALANCED`, `VARIED`) and adds a rotation/variety explanation when a varied pick is selected.
    - Regeneration (`TodayViewModel.generateOutfit(isRegenerate = true)`) only updates session-level `sessionExcludedFingerprints` / `sessionAvoidRepeatGarmentIds` and never records negative feedback, wear records, or cleanliness changes.

## 3. Transparent Offline Attire Rulebook & Plain-Language Diagnostics

- **Enriched `RulebookCatalog` (`RulebookCatalog.kt`):**
  - Enriched all 44 rules (`R01–R40`, `R_FORMAL_LAYER`, `W_LAYER`, `ACADEMY_PATTERN`, `ACADEMY_BELT_SHOE`) with `title`, `explanation`, `reason`, `example`, `ruleType` (`Required` / `Recommended` / `Personal preference`), `section`, `isConfigurable`, and `applicableContext`.
  - Added `RulebookCatalog.humanReadableDiagnostic(diagnostic)` to translate internal rule codes into plain-language titles and messages.
- **In-App Rulebook Screen (`AttireRulebookScreen.kt`, `AttireDestination.kt`, `MainActivity.kt`):**
  - Accessible from `SettingsScreen` (`"Attire Rulebook (Fashion & Outfit Rules)"`) and directly from diagnostic `"Rule <ID> · View explanation"` links on `TodayScreen`.
  - Supports keyword search, section filtering, rule-type filtering, expandable rule cards, and direct `"Customise"` navigation to `RuleManagementScreen`.

## 4. Today Screen Simplification (`TodayScreen.kt`, `TodayViewModel.kt`)

- Displays quality labels (`Recommended`, `Good alternative`, `Less preferred`) on the primary outfit and alternatives.
- Shows a `"Why this outfit?"` explanation section with an optional expandable `"View recommendation details"` toggle for numerical/component scores.
- Surfaces `"Show less preferred combinations"` when `uiState.hasOnlyLowConfidenceOutfits` is true, and renders plain-language diagnostics with tap-to-open Rulebook links.

## 5. Verification Results

Executed `.\gradlew.bat assembleDebug testDebugUnitTest lintDebug compileDebugAndroidTestKotlin --no-daemon`:

- **Build (`assembleDebug`):** `BUILD SUCCESSFUL`
- **Unit Tests (`testDebugUnitTest`):** `106` tests completed, `0` failed (including 17 new tests in `DiversityAndRulebookTest.kt` and all existing Phase 0–6, Reusability, Simplified Template, Brand/Naming, and Suit Coverage tests).
- **Android Lint (`lintDebug`):** `BUILD SUCCESSFUL` (`app/build/reports/lint-results-debug.html`)
- **Instrumentation Test Compilation (`compileDebugAndroidTestKotlin`):** `BUILD SUCCESSFUL`
- **Physical Device / Emulator Tests:** Not executed in this session (no device install/run performed).
