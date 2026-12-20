# Test Strategy

## Phase 0–3 Automated Tests (Implemented)

### Unit Tests (`app/src/test` — 49/49 passing)
- `DomainModelsTest` (7 tests) & `ScoringAndProfileTest` (4 tests)
- `NavigationContractTest` (2 tests) & `AppearancePreferencesRepositoryTest` (2 tests)
- `ColorAnalyzerTest` (8 tests) & `GarmentNameGeneratorTest` (3 tests)
- `Rulebook50FixturesTest` (1 suite executing all 50 reference outfit fixtures from Rulebook §8–10)
- `CompatibilityMatricesAndRulesTest` (4 tests): all 3 matrices, missing-weather renormalisation, weather warmth + cold tolerance + exposure, style profiles.
- `RecommendationEngineAndBenchmarkTest` (3 tests): empty/incomplete diagnostics, deterministic lock/regenerate/swap, 100-garment and 500-garment synthetic benchmarks.
- `WeatherApiClientTest` (3 tests): forecast/search parsing, 401 invalid-key & 429 `Retry-After` handling without key leakage.
- `HourlyWeatherAggregatorTest` (2 tests): Mussoorie morning-to-afternoon range + elapsed-hour filtering and daily summary fallback.
- `WeatherRecommendationIntegrationTest` (2 tests): temperature variability favouring removable sweater layer and rain advisory propagation.
- `Phase3RotationAndNoveltyTest` (4 tests): category rotation (`R34–R35`), disabled rotation & small wardrobe, novelty tiers (`R36`), 500-garment + 1,000-wear-record benchmark.
- `Phase3PreferenceAndPlanningTest` (4 tests): blocked pairing hard rejection, bounded preference learning & weather-dislike isolation, distinct wear days vs sessions, planned outfit conflict detection.

### Instrumentation & Database Tests (`app/src/androidTest` — 13/13 passing on `nexus_test` AVD)
- `AttireDatabaseTest`: Room CRUD, sets, archive/restore, duplicate, `MIGRATION_1_2` -> `MIGRATION_2_3` -> `MIGRATION_3_4` -> `MIGRATION_4_5`, and built-in template seeding.
- `PhotoStorageManagerTest`: JPEG file URI & `FileProvider` `content://` URI import, thumbnail generation, colour detection.
- `WeatherKeyStoreAndMigrationTest`: `AndroidKeystoreApiKeyStore` AES-GCM encrypt/read/replace/clear and Room `3 -> 5` migration + cache retention.
- `Phase3PersistenceAndE2ETest`: duplicate confirmation prevention, multiple outfits/day, deleted garment snapshot preservation, laundry exclusion/return, favourite/feedback/reset, and plan persistence.
- `AttireShellTest`: Tab & Settings navigation, garment creation/details, Phase 2 E2E, Phase 2.1 Weather Settings, and Phase 3 wear confirmation -> History -> Planner -> Laundry E2E.
