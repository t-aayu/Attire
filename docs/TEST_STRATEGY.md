# Test Strategy

## Phase 0 Automated Tests (Implemented)

- `DomainModelsTest`: Validates all 20 broad `GarmentColor` entries + `OTHER` + `UNKNOWN`, exact hex/RGB anchors, lightness groups, `GarmentPattern`, `GarmentWarmth`, `GarmentCategory` defaults, UUID uniqueness, missing/unknown metadata defaults, and deterministic `Outfit.fingerprint()`.
- `ScoringAndProfileTest`: Validates default `ScoringWeights` (30/15/20/20/10/5), weather-omitted weight renormalization, invalid weight rejection, and `StyleProfile` defaults (`CLASSIC_FORMAL`).
- `AppearancePreferencesRepositoryTest`: Validates DataStore persistence for `ThemeMode` (including `AMOLED`), `useDynamicColor`, and `StyleProfile`.
- `NavigationContractTest`: Validates the 4 primary navigation destinations and `Settings` route.
- `AttireShellTest` (`androidTest`): Compose UI test verifying primary tab navigation and Settings screen navigation.

## Future Test Strategy (Phases 1–4)

- **Phase 1:** On-device colour detection tests (white/black garments, navy vs black, low light, mixed backgrounds, orientation, tap-to-sample, no silent overwrite), Room DAO & photo lifecycle tests.
- **Phase 2:** Executable JUnit fixtures for all 50 reference outfits (Rulebook §8–10), hard constraint enforcement (R01–R07), colour matrix evaluation, diversity selection, and performance benchmarks (100-item wardrobe < 1s P95).
- **Phase 3:** Transactional wear confirmation/undo, same-day multiple outfits, laundry availability transitions, rotation recency, and bounded preference learning.
- **Phase 4:** Backup encryption/decryption, path traversal & wrong-password rejection, merge/replace conflict resolution, interrupted restore recovery, offline/stale weather handling.
