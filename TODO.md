# Attire — TODO

## Phase 0
- [x] Gradle Kotlin DSL + Version Catalog + AGP 9.0.1 / Kotlin 2.3.20 / KSP 2.3.6 / Room 2.7.1 / Compose BOM 2026.03.01
- [x] Core domain models and contracts (`core.model`, `domain.*`)
- [x] Room v1 scaffold & DataStore appearance preferences
- [x] Compose shell (`Today`, `Wardrobe`, `Planner`, `History`, `Settings`)
- [x] Unit & instrumentation test suite + `PHASE_0_TEST_REPORT.md`

## Phase 1
- [x] Adaptive launcher icon (`Midnight Teal Lapel and Tie.png`) & brand palette theme
- [x] Room v2 schema (`garments` v2, `garment_photos`, `garment_sets`, `garment_set_members`) + `MIGRATION_1_2`
- [x] App-private photo storage (`PhotoStorageManager`) & Photo Picker / Camera capture (`FileProvider`)
- [x] On-device colour detection (`ColorAnalyzer` + `AndroidColorDetector`) & tap-to-sample
- [x] Wardrobe grid/list, Quick Capture / Unified Editor, Garment Details, Garment Sets, Today readiness
- [x] Phase 1 unit, database migration, and UI tests
- [x] `PHASE_1_DEVICE_TEST_CHECKLIST.md` & `PHASE_1_TEST_REPORT.md`

## Phase 2 (Awaiting Owner Approval)
- [ ] Dress code templates & context (F10–F12)
- [ ] Fashion rules R01–R40 & 50 reference fixtures
- [ ] Lazy backtracking outfit generator, lock & replace, diversity (F13–F16, F19, F21)
