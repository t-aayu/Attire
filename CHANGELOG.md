# Changelog

All notable changes to **Attire** (`com.attire.wardrobe`) are documented in this file.

## [1.0.0] — 2026-12-21 (Phase 6 — Hardening & Stable Release)
### Added
- First-launch Welcome dialog (`Add My First Garment` / `Skip`) and version-aware What's New dialog.
- Application Health Centre (`AppHealthScreen`) with storage breakdown, photo integrity check, maintenance utilities (widget refresh, missing thumbnail regeneration, conservative orphan cleanup, background schedule reconfiguration), and sanitised diagnostic report sharing.
- About Attire screen (`AboutAttireScreen`) with WeatherAPI.com attribution, privacy summary, and step-by-step device migration guide.
- R8 code shrinking, resource shrinking, and `proguard-rules.pro` configuration for release builds (`versionCode = 8`, `versionName = "1.0.0"`).
- Phase 6 regression, scenario, and hardening tests (`Phase6ReleaseGateTest`, `Phase6HardeningTest`).

### Changed
- `PhotoStorageManager` hardened with conservative 24-hour grace-period orphan file cleanup and missing thumbnail regeneration.

## [0.6.0-phase5] — 2026-12-21 (Phase 5)
- Weekly outfit planning (`MultiDayPlannerEngine`), reusable weekly dress schedules (`DressScheduleRepository`), lock/unlock & selective regeneration, and conflict detection.
- Travel & Packing Companion (`PackingAssistantEngine`, `TravelScreen`) with deduplicated packing checklists, Sharesheet export, and Active Trip Mode scoping.
- Wardrobe Insights & Coverage (`WardrobeInsightsEngine`, `WardrobeCoverageEngine`, `WardrobeInsightsScreen`).
- Advanced Rule Management (`RuleManagementScreen`, `RulePackValidator`) and optional Sharesheet/JSON/CSV schedule import (`ScheduleImportScreen`).
- Room v7 (`MIGRATION_6_7`) and `.attirebackup` v2 (`phase5.json`, backwards-compatible with v1).

## [0.5.0-phase4] — 2026-12-20 (Phase 4)
- WorkManager daily outfit preparation, background weather refresh, and automatic local backups with 7-day / 4-week retention.
- 5 notification channels with lock-screen privacy modes and `POST_NOTIFICATIONS` permission flow.
- 2×2 & 4×2 Android home screen widgets and static launcher shortcuts.
- Portable AES-256-GCM `.attirebackup` export/verify/preview/merge-first/full-replace restore with crash recovery.

## [0.4.0-phase3] — 2026-12-20 (Phase 3)
- Wear confirmation ("Wore this today"), History timeline & calendar, multi-outfit days, Laundry management, Favourite outfits, basic Outfit Planner, rotation (`R34–R35`), novelty (`R36`), and bounded preference learning (`R37`).

## [0.3.1-phase2.1] — 2026-12-20 (Phase 2.1)
- Optional WeatherAPI.com HTTPS integration, Android Keystore AES-GCM API key storage, manual city search, Room v4 cache, and hourly period aggregation.

## [0.3.0-phase2] — 2026-12-20 (Phase 2)
- Pure Kotlin Rulebook v1.0 (`R01–R40`), 9 built-in dress templates, compatibility matrices, and Today dashboard.

## [0.2.0-phase1] — 2026-12-19 (Phase 1)
- Digital wardrobe, Quick Capture, app-private photo management, on-device CIELAB colour detection, matching suits/sets, and Midnight Teal visual identity.

## [0.1.0-phase0] — 2026-12-19 (Phase 0)
- Project foundation, domain contracts, DataStore preferences, Room v1, and Compose navigation shell.
