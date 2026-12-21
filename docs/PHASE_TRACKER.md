# Phase Tracker

## Current Version: `v1.0.0`

| Phase | Feature IDs / Scope | Status | Verification |
|---|---|---|---|
| Phase 0 | Project baseline, domain models, contracts, DataStore, Room v1, Compose shell | Complete | `assembleDebug`, `testDebugUnitTest` (15/15), `connectedDebugAndroidTest` (1/1), `lintDebug` (0 errors) |
| Phase 1 | F01–F09, F33, F36 (Wardrobe CRUD, photos, CIELAB colour detection, sets, launcher icon & brand theme) | Complete | `assembleDebug`, `testDebugUnitTest` (26/26), `connectedDebugAndroidTest` (5/5), `lintDebug` (0 errors) |
| Phase 2 | F10–F16, F19, F21, F12 (9 templates, manual weather, R01–R40 engine, lock/swap/regenerate, manual builder, Room v3) | Complete | `assembleDebug`, `testDebugUnitTest` (34/34 including 50 fixtures), `connectedDebugAndroidTest` (6/6 passed), `lintDebug` (0 errors) |
| Phase 2.1 | F28 (WeatherAPI.com HTTPS client, Keystore AES-GCM key, manual city search, Room v4 cache, hourly period aggregation, variability/rain scoring, Weather Settings & Details) | Complete | `assembleDebug`, `testDebugUnitTest` (41/41), `connectedDebugAndroidTest` (9/9 on `nexus_test` AVD), `lintDebug` (0 errors) |
| Phase 3 | F17–F18, F20, F22–F23 (Wear confirmation, History timeline & calendar, rotation `R34–R35`, novelty `R36`, preference learning `R37`, pairing blocks, Laundry, Favourites, Planner, Room v5) | Complete | `assembleDebug`, `testDebugUnitTest` (49/49), `connectedDebugAndroidTest` (13/13 on `nexus_test` AVD), `lintDebug` (0 errors) |
| Phase 4 | F24, F29–F32 (WorkManager daily prep, 5 notification channels & privacy, scheduled weather, 2×2 & 4×2 widgets, shortcuts, encrypted `.attirebackup`, merge/replace restore, crash recovery, 7d/4w retention, Room v6) | Complete | `assembleDebug`, `testDebugUnitTest` (52/52), `connectedDebugAndroidTest` (18/18 on `nexus_test` AVD), `lintDebug` (0 errors) |
| Phase 5 | F25–F27, F34–F35 (Weekly planner, reusable schedules, travel & packing, active trip scope, insights & coverage, rule management, schedule import, backup v2, Room v7) | Complete | `assembleDebug`, `testDebugUnitTest` (59/59), `connectedDebugAndroidTest` (20/20 on `nexus_test` AVD), `lintDebug` (0 errors) |
| Phase 6 | Hardening, Welcome/What's New, Health Centre, R8 Release, and v1.0.0 | Complete (pending owner device acceptance) | `assembleDebug`, `assembleRelease` (signed R8), `testDebugUnitTest` (62/62), `lintDebug` (0 errors) |
