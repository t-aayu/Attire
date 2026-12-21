# Attire

**Attire** (`com.attire.wardrobe`) is a personal, offline-first Android wardrobe management and outfit recommendation application.

It is designed first for an IAS Officer Trainee at LBSNAA—where daily formal outfit selection depends on available garments, colour/pattern compatibility, dress codes, weather, wear rotation, and laundry status—and remains useful during district training, postings, travel, and everyday life.

## Current Status

- **Version:** `0.6.0-phase5`
- **Phase:** Phase 5 — Weekly Planning, Travel Packing & Wardrobe Insights
- **Authoritative Specs:**
  - `Attire_Product_Design_and_Technical_Specification.docx` (v1.1)
  - `Attire_Fashion_Intelligence_and_Compatibility_Rulebook.docx` (v1.0)
  - `Midnight Teal Lapel and Tie.png` (brand & launcher icon reference)

## Implemented Capabilities

- **Phase 0:** Project foundation, pure Kotlin domain models & contracts, DataStore appearance preferences, Compose navigation shell.
- **Phase 1:** Adaptive launcher icon & Midnight Teal brand theme, digital wardrobe grid/list, Quick Capture, Photo Picker & Camera capture (`FileProvider`), app-private photos, on-device CIELAB colour detection & tap-to-sample, matching suits/sets.
- **Phase 2:**
  - Configurable dress code templates (9 built-in templates + custom/clone/archive/restore defaults).
  - Manual weather context (temperature °C, rain, wind, exposure, and cold tolerance) with weight renormalisation when weather is unavailable.
  - Pure Kotlin deterministic recommendation engine (`DeterministicRecommendationEngine`, Rulebook v1.0 `R01–R40`, all 3 colour matrices, 3 style profiles).
  - Today recommendation dashboard with Generate, Regenerate, Lock/Unlock, Swap, Alternatives, Manual Outfit Builder, and persisted daily selection (`SelectedOutfitRepository`).
  - Room database v3 with explicit `MIGRATION_2_3` and verified `1 -> 2 -> 3` path.
- **Phase 2.1:**
  - Optional WeatherAPI.com HTTPS integration (`/v1/forecast.json`, `/v1/search.json`, `/v1/current.json`) with user-supplied API key encrypted via Android Keystore AES-GCM (`AndroidKeystoreApiKeyStore`).
  - Manual city search (500 ms debounce), manual coordinates, multiple saved locations (suggesting `Mussoorie, Uttarakhand, India` when unconfigured), zero location permissions.
  - Persistent Room v4 weather cache (`MIGRATION_3_4`), foreground auto-refresh with in-flight deduplication, and `Retry-After` throttling.
  - Timezone-aware hourly weather aggregation (`HourlyWeatherAggregator`) for Morning / Daytime / Evening / Full Day periods, temperature variability & removable-layer scoring, and rain advisories.
- **Phase 5:**
  - Weekly outfit planning (`MultiDayPlannerEngine`) with reusable dress schedules, lock/unlock & selective regeneration, simulated inter-day rotation, and conflict detection.
  - Travel & Packing Companion (`PackingAssistantEngine`, `TravelScreen`) with deduplicated packing checklists, Sharesheet export, and Active Trip Mode scoping.
  - Wardrobe Insights & Coverage (`WardrobeInsightsEngine`, `WardrobeCoverageEngine`), Advanced Rule Management (`RuleManagementScreen`), Optional Schedule Import (`ScheduleImportScreen`), Room v7 (`MIGRATION_6_7`), and `.attirebackup` v2 compatibility.
  - Weather Settings screen, Today weather summary card, `WeatherDetailsSheet`, and manual weather override precedence.

## Build & Verify

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon
```

See [docs/PHASE_TRACKER.md](docs/PHASE_TRACKER.md), [docs/WEATHER_INTEGRATION.md](docs/WEATHER_INTEGRATION.md), [PHASE_2_1_TEST_REPORT.md](PHASE_2_1_TEST_REPORT.md), and [PHASE_2_1_DEVICE_TEST_CHECKLIST.md](PHASE_2_1_DEVICE_TEST_CHECKLIST.md).
