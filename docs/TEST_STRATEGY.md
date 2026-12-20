# Test Strategy

## Phase 0 & Phase 1 Automated Tests (Implemented)

### Unit Tests (`app/src/test`)
- `DomainModelsTest` (7 tests): Broad colour palette, hex/RGB anchors, lightness groups, patterns, warmth, category defaults, UUIDs, outfit fingerprints.
- `ScoringAndProfileTest` (4 tests): Default scoring weights, weather-omitted renormalization, style profiles.
- `AppearancePreferencesRepositoryTest` (2 tests): DataStore persistence for theme mode, dynamic colour, style profile.
- `NavigationContractTest` (2 tests): Primary tabs and secondary Settings route.
- `ColorAnalyzerTest` (7 tests): All 20 solid palette colours, navy/blue/black/grey distinctions, central 60% background suppression, secondary colour >= 20%, low-confidence `CHECK_COLOR`, transparency/empty inputs, tap-to-sample `samplePatch`.
- `GarmentNameGeneratorTest` (3 tests): Auto-generated names, unknown/solid omissions, collision suffixes.

### Instrumentation & Database Tests (`app/src/androidTest`)
- `AttireDatabaseTest`: Room CRUD, photo & set membership, archive/restore, duplicate, dissolve set, permanent delete, and `MIGRATION_1_2` from an actual v1 SQLite database.
- `AttireShellTest`: Compose UI end-to-end navigation across tabs, Settings, adding a garment without photo, and opening garment details.

## Future Test Strategy (Phases 2–4)

- **Phase 2:** Executable JUnit fixtures for all 50 reference outfits (Rulebook §8–10), hard constraint enforcement (R01–R07), colour matrix evaluation, diversity selection, and performance benchmarks (100-item wardrobe < 1s P95).
- **Phase 3:** Transactional wear confirmation/undo, same-day multiple outfits, laundry availability transitions, rotation recency, and bounded preference learning.
- **Phase 4:** Backup encryption/decryption, path traversal & wrong-password rejection, merge/replace conflict resolution, interrupted restore recovery, offline/stale weather handling.
