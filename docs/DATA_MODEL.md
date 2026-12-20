# Data Model

## Implemented in Phase 0

### Domain Models (`core/model`)

- `Garment`, `GarmentCategory`, `GarmentColor` (20 palette colours + `OTHER` + `UNKNOWN`), `ColorSpec`, `ColorSource`, `GarmentPattern`, `GarmentWarmth`, `GarmentAvailability`, `FormalityLevel`
- `GarmentPhoto`, `GarmentSet`, `GarmentSetMember`, `SetType`, `SetStandalonePolicy`
- `Outfit`, `OutfitItem`, `OutfitSlotRole`, `OutfitSource`
- `DressCodeTemplate`, `DressCodeSlot`, `SlotRequirement`
- `OutfitContext`, `TimeSegment`, `ExposureLevel`, `WeatherContext`, `WeatherSource`
- `WearRecord`, `WearItemSnapshot`, `OutfitFeedback`, `FeedbackType`, `FeedbackReason`
- `StyleProfile`, `ScoringWeights`

### Persistence (`core/database` & `core/preferences`)

- `AttireDatabase` (Room v1, `exportSchema = true`):
  - `garments` table (`GarmentEntity`) with indices on `availabilityCode` and `categoryCode`.
- `AppearancePreferencesRepository` (Jetpack DataStore):
  - `theme_mode` (`SYSTEM`, `LIGHT`, `DARK`, `AMOLED`)
  - `use_dynamic_color` (`Boolean`)
  - `default_style_profile` (`CONSERVATIVE_FORMAL`, `CLASSIC_FORMAL`, `RELAXED`)

## Planned Future Tables (Phases 1–4)

- `garment_photos`, `garment_sets`, `garment_set_members`, `availability_events` (Phase 1)
- `dress_templates`, `dress_template_slots`, `outfits`, `outfit_items` (Phase 2)
- `wear_records`, `wear_items`, `outfit_feedback`, `planned_outfits` (Phase 3)
- `weather_snapshots`, `backup_history`, `tombstones` (Phase 4)
