# Test Strategy

## Phase 0–4 Automated Tests (Implemented)

### Unit Tests (`app/src/test` — 52/52 passing)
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
- `Phase4BackupCryptoAndRetentionTest` (3 tests): AES-256-GCM + PBKDF2 round-trip/tampering/wrong-password, 7d/4w retention + manual file preservation, and widget state & privacy modes.

### Instrumentation & Database Tests (`app/src/androidTest` — 18/18 passing on `nexus_test` AVD)
- `AttireDatabaseTest`: Room CRUD, sets, archive/restore, duplicate, `MIGRATION_1_2` -> `MIGRATION_5_6`, and built-in template seeding.
- `PhotoStorageManagerTest`: JPEG file URI & `FileProvider` `content://` URI import, thumbnail generation, colour detection.
- `WeatherKeyStoreAndMigrationTest`: `AndroidKeystoreApiKeyStore` AES-GCM encrypt/read/replace/clear and Room `3 -> 6` migration + cache retention.
- `Phase3PersistenceAndE2ETest`: duplicate confirmation prevention, multiple outfits/day, deleted garment snapshot preservation, laundry exclusion/return, favourite/feedback/reset, and plan persistence.
- `Phase4BackupAndAutomationTest`: encrypted `.attirebackup` round-trip, merge idempotency, full replacement + safety backup, ZIP slip rejection, crash recovery journal, `DailyPreparationCoordinator` preservation, and `WorkScheduler` unique work tests.
- `AttireShellTest`: Tab & Settings navigation, Phase 1–4 UI & E2E flows.
