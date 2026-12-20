# Attire

**Attire** (`com.attire.wardrobe`) is a personal, offline-first Android wardrobe management and outfit recommendation application.

It is designed first for an IAS Officer Trainee at LBSNAA—where daily formal outfit selection depends on available garments, colour/pattern compatibility, dress codes, weather, wear rotation, and laundry status—and remains useful during district training, postings, travel, and everyday life.

## Current Status

- **Version:** `0.1.0-phase0`
- **Phase:** Phase 0 — Product and Engineering Foundation
- **Authoritative Specs:**
  - `Attire_Product_Design_and_Technical_Specification.docx` (v1.1)
  - `Attire_Fashion_Intelligence_and_Compatibility_Rulebook.docx` (v1.0)

## What Is Implemented in Phase 0

- Native Android Gradle project (Kotlin, Jetpack Compose, Material 3, Min SDK 29, Compile/Target SDK 36, JDK 21).
- Core domain models (`core.model`) and pure Kotlin contracts (`domain.*`) for wardrobe, colour detection, outfit recommendation, weather, and preference learning.
- Foundational Room database (`AttireDatabase` v1 with `GarmentEntity`) and DataStore appearance preferences (`ThemeMode` including System/Light/Dark/AMOLED, Dynamic Colour, Default Style Profile).
- Compose application shell with 4 primary tabs (`Today`, `Wardrobe`, `Planner`, `History`) and `Settings`.
- Automated unit tests and instrumentation test compilation.

## Build & Verify

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
```

See [docs/PHASE_TRACKER.md](docs/PHASE_TRACKER.md) and [PHASE_0_TEST_REPORT.md](PHASE_0_TEST_REPORT.md) for details.
