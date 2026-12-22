# Attire — Simplified Template-Based Outfit Recommendation & Quick Outfit Check Report

**Application:** Attire (`com.attire.wardrobe`)  
**Date:** 2026-12-22  

## 1. Authoritative Reference Materials Reviewed
1. `Attire_Fashion_Intelligence_and_Compatibility_Rulebook.docx.docx`
2. `5_Executive_dressing_for_OTS_101_FC-FINAL_1796738927.pdf` (visual slides & text inspected for pages 20, 24, 25, 27, 28, 34–36, 41, 58–59).

## 2. Summary of Architectural & Functional Changes

### 2.1 User-Approved Outfit Templates & Seasonal Classifications
- Extended `DressCodeTemplate` (`core/model/OutfitModels.kt`) with `dressCodeKind` (`DressCodeKind`), `associatedDressCodes`, `suitableSeasons` (`SeasonalClassification`: `SUMMER`, `LIGHT_SUMMER`, `LIGHT_WINTER`, `WINTER`), `requiresFormalOuterLayer`, `isEnabled`, `isBandhgalaCeremonial`, and `approvedWeatherLayers`.
- Updated `BuiltInTemplates` (`domain/outfit/BuiltInTemplates.kt`) to:
  - Preserve all 9 existing built-in template IDs for backward compatibility.
  - Add **Academy Formal (LBSNAA)**, **Academy Ceremonial (Bandhgala)**, and **Academy Informal (Mess / Library)** templates.
  - Add the **10 editable starting personal combination templates** (Shirt + Trousers + Nehru Jacket; Shirt + Trousers + Blazer + Tie; Shirt + Matching Suit + Tie; Sweater & Overcoat combinations).
- Updated `TemplatesScreen` (`feature/today/TemplatesScreen.kt`) with visual controls for `Nehru Jacket`, `Thermal Top`, `Thermal Bottom`, `Socks`, `Suitable seasons`, `Dress code profile`, `Require formal upper layer`, and `Enabled for recommendations`.

### 2.2 Simplified Weather & Layering Intelligence (`WeatherLayerEvaluator`)
- Added `WeatherLayerEvaluator` (`domain/compatibility/WeatherLayerEvaluator.kt`) and `WeatherLayerPreferences` (`OPTIONAL`, `RECOMMENDED`, `REQUIRED` modes per layer + configurable temperature bands: `>= 24°C` Summer, `18–24°C` Light Summer, `12–18°C` Light Winter, `< 12°C` Winter).
- `DeterministicRecommendationEngine` evaluates weather/layer preferences first, filters and orders enabled approved templates via `WeatherLayerEvaluator.rankTemplatesForContext`, enforces `requiredWeatherLayers` (`W_LAYER`), and attributes every generated outfit to an approved template.

### 2.3 Formal Upper-Layer Requirement & Academy Dress Profile
- **Formal Upper-Layer Requirement (`HardConstraintEvaluator`):** Templates with `requiresFormalOuterLayer = true` (or `ACADEMY_FORMAL` / `ACADEMY_CEREMONIAL`) reject shirt-only or sweater-only combinations. When `overcoatRemovedIndoors = true`, the underlying outfit is validated independently for a formal jacket (`BLAZER`, `SUIT_JACKET`, `NEHRU_JACKET`, `TRADITIONAL_JACKET`).
- **Academy Formal (LBSNAA — PDF pp. 24, 27, 34–36):** Enforces light-coloured collared formal shirt (with optional owner confirmation for unknown colours), tie requirement, formal shoes, no checks + stripes together (`ACADEMY_PATTERN`), black-with-black / brown-with-brown belt-shoe coordination (`ACADEMY_BELT_SHOE`), and excludes white socks. Soft preferences reward ties darker than shirts and dark socks; concise `appearanceReminders` (Academy ID card, ironed clothes, polished shoes, dark socks) are surfaced without becoming scoring dimensions.
- **Academy Ceremonial (PDF p. 20):** Requires a black or white matching Bandhgala suit set with formal shoes.
- **Academy Informal (PDF pp. 41, 59):** Prohibits `PT_WEAR` (tracksuits) and `CASUAL`.

### 2.4 Quick Outfit Check & Contextual Adjustments
- Extended `OutfitContext` with `dailyThermalPreference` (`COLDER_THAN_USUAL`, `NORMAL`, `WARMER_THAN_USUAL`), `layeringPreference` (`MINIMAL`, `REMOVABLE`, `WARMTH_PRIORITY`), `manualSeasonOverride`, `confirmUncertainAcademyAttributes`, and `adviseAcademyMuffler`.
- Added `OutfitAdjustmentEngine` (`domain/outfit/OutfitAdjustmentEngine.kt`) to propose minimal layer additions/removals on an existing outfit when preferences change, preserving locked garments and mandatory dress requirements.
- Updated `TodayScreen` and `TodayViewModel` with:
  - Compact **Today's Preferences** summary row.
  - **Quick Outfit Check** bottom sheet (4 quick chip questions + `Generate Outfit` / `Use Defaults` / `Skip`).
  - **Quick Generate** and **Customise & Generate** buttons.
  - **Suggested Outfit Adjustments** preview dialog (`Retained`, `Add`, `Remove`, `Replace`, reasons, `Apply Changes` / `Keep Original` / `Regenerate`).
- Updated `SettingsScreen` / `SettingsViewModel` / `AppearancePreferences` with **Weather & Layering Preferences** (`Ask daily outfit questions before generation`, default layering preference, and `Optional`/`Recommended`/`Required` layer rules).
- Updated `Phase5Models` & `MultiDayPlannerEngine` to support per-day `exposure`, `dailyThermalPreference`, and `layeringPreference` overrides.

### 2.5 Database & Backup Compatibility
- **Room v10 (`MIGRATION_9_10` in `AttireDatabase.kt`):** Adds template metadata columns to `dress_templates` and temporary context columns to `selected_outfits` (`app/schemas/com.attire.wardrobe.core.database.AttireDatabase/10.json`).
- **Backup v5 (`BackupArchiveModels.CURRENT_FORMAT_VERSION = 5`):** Exports the new template and selected-outfit fields while remaining backwards-compatible with v1–v4 backups.

## 3. Automated Verification Results
- **Unit Tests (`.\gradlew.bat testDebugUnitTest --no-daemon`):** **77 / 77 passed** (`0` failed, `0` skipped), including 8 new tests in `SimplifiedTemplateEngineAndQuickCheckTest`.
- **Android Lint (`.\gradlew.bat lintDebug --no-daemon`):** **0 errors** (`58` warnings).
- **Instrumentation Tests (`connectedDebugAndroidTest`):** Not executed in this session because no Android emulator or physical device was attached (`adb devices` returned empty). `AttireDatabaseTest` was updated with `MIGRATION_9_10` and awaits device/emulator execution.

## 4. Physical-Device Acceptance Checklist
- [ ] Run `.\gradlew.bat connectedDebugAndroidTest --no-daemon` on emulator/device to verify `MIGRATION_9_10` and UI flows.
- [ ] Open **Today**, tap **Today's Preferences**, test **Quick Outfit Check** (`Colder than usual` / `Mostly outdoors`) on an existing outfit, and verify **Suggested Outfit Adjustments** (`Apply Changes` / `Keep Original` / `Regenerate`).
- [ ] Open **Dress Code Templates**, create/edit a template with specific `Suitable seasons`, and verify `Today` respects enabled templates and seasons.
- [ ] Test **Academy Formal (LBSNAA)** and **Academy Ceremonial (Bandhgala)** templates and confirm appearance reminders appear on **Today**.
