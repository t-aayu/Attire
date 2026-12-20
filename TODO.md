# Attire — TODO

## Phase 0 & Phase 1
- [x] Project baseline, Room v2, PhotoStorageManager, on-device CIELAB colour detection, Wardrobe UI, Midnight Teal brand identity

## Phase 2
- [x] 9 configurable built-in dress code templates + Template Manager UI (`DressTemplateRepository`, `TemplatesScreen`)
- [x] Manual weather context + Cold Tolerance (`TodayViewModel`, `SettingsScreen`)
- [x] Pure Kotlin Rulebook v1.0 (`R01–R40`, all 3 matrices, 3 style profiles)
- [x] Lazy backtracking candidate generator, diversity selection, lock/swap/regenerate, Manual Outfit Builder
- [x] Room v3 schema (`dress_templates`, `dress_template_slots`, `selected_outfits`, `selected_outfit_items`) + `MIGRATION_2_3`
- [x] 50 reference outfit fixtures (`Rulebook50FixturesTest`), 100/500-garment benchmarks, DB migration & E2E Compose tests
- [x] `PHASE_2_DEVICE_TEST_CHECKLIST.md` & `PHASE_2_TEST_REPORT.md`

## Phase 2.1
- [x] WeatherAPI.com HTTPS client (`WeatherApiClient`), `AndroidKeystoreApiKeyStore` (AES-GCM), Room v4 (`weather_locations`, `weather_cache`, `MIGRATION_3_4`)
- [x] `WeatherRepository` with foreground refresh, in-flight deduplication, `Retry-After` throttling, and Mussoorie default suggestion
- [x] `HourlyWeatherAggregator` & `StyleAndWeatherEvaluator` variability/rain enhancements
- [x] `WeatherSettingsScreen`, `WeatherDetailsSheet`, and Today weather override/period wiring
- [x] `PHASE_2_1_DEVICE_TEST_CHECKLIST.md` & `PHASE_2_1_TEST_REPORT.md`

## Phase 3 (Awaiting Owner Approval)
- [ ] Confirm wear & wear history (F17–F18)
- [ ] Outfit feedback & bounded preference learning (F20)
- [ ] Laundry tracking & wear rotation activation (F21–F22)
- [ ] Future outfit planning (F23)
