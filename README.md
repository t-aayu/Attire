# Attire

**Attire** (`com.attire.wardrobe`) is a personal, offline-first Android wardrobe management and outfit recommendation application.

It is designed first for an IAS Officer Trainee at LBSNAA—where daily formal outfit selection depends on available garments, colour/pattern compatibility, dress codes, weather, wear rotation, and laundry status—and remains useful during district training, postings, travel, and everyday life.

## Current Status

- **Version:** `0.2.0-phase1`
- **Phase:** Phase 1 — Digital Wardrobe, Colour Detection & Visual Identity
- **Authoritative Specs:**
  - `Attire_Product_Design_and_Technical_Specification.docx` (v1.1)
  - `Attire_Fashion_Intelligence_and_Compatibility_Rulebook.docx` (v1.0)
  - `Midnight Teal Lapel and Tie.png` (brand & launcher icon reference)

## Implemented Capabilities

- **Phase 0:** Project foundation, pure Kotlin domain models & contracts, DataStore appearance preferences, Compose navigation shell (`Today`, `Wardrobe`, `Planner`, `History`, `Settings`).
- **Phase 1:**
  - Adaptive launcher icon (vector foreground/background/monochrome + legacy mipmaps) and Midnight Teal / Frosted Mint / Ivory / Champagne Gold brand theme.
  - Digital wardrobe with 2-column adaptive photo grid & persisted compact list view, search, multi-criteria filtering, sorting, and multi-select bulk actions.
  - Unified Add/Edit Garment editor with Quick Capture, Photo Picker & Camera capture (`FileProvider`, zero broad storage/camera permissions), up to 5 app-private photos per garment, and unsaved-changes handling.
  - On-device colour detection (`ColorAnalyzer` + `AndroidColorDetector`) with 20 broad palette colours + `Other` / `Unknown`, secondary colour suggestions, provisional confidence, and zoomable tap-to-sample.
  - Matching suits and coordinated garment sets with standalone-wear policy (`LINKED_ONLY` vs `ALLOW_SEPARATE_USE`).
  - Room database v2 with explicit `MIGRATION_1_2` and schema export.

## Build & Verify

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug connectedDebugAndroidTest --no-daemon
```

See [docs/PHASE_TRACKER.md](docs/PHASE_TRACKER.md), [PHASE_1_TEST_REPORT.md](PHASE_1_TEST_REPORT.md), and [PHASE_1_DEVICE_TEST_CHECKLIST.md](PHASE_1_DEVICE_TEST_CHECKLIST.md).
