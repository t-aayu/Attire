# Data Model

## Implemented in Phase 1 (Room Schema v2)

### Tables (`AttireDatabase` v2, `exportSchema = true`)

- **`garments`** (`GarmentEntity`):
  - Core fields: `id` (UUID), `categoryCode`, `subtype`, `displayName`, `availabilityCode`, `isFavourite`, `patternCode`, `warmthCode`, `setId`, `createdAtEpochMs`, `updatedAtEpochMs`, `archivedAtEpochMs`.
  - Colour fields: `primaryColorCode`, `primaryColorSourceCode`, `primaryColorConfirmed`, `primaryColorSampledRgb`, `primaryColorDetectionVersion`, `secondaryColorCode`, `secondaryColorSourceCode`, `secondaryColorConfirmed`, `secondaryColorSampledRgb`.
  - Optional & status fields (added in `MIGRATION_1_2`): `formalityTagsCsv`, `brand`, `fabricOrTexture`, `seasonTagsCsv`, `fit`, `isWaterproof`, `availabilityUpdatedAtEpochMs`.
  - Indices: `availabilityCode`, `categoryCode`, `primaryColorCode`, `archivedAtEpochMs`, `setId`.
- **`garment_photos`** (`GarmentPhotoEntity`):
  - `id` (UUID), `garmentId` (FK -> `garments.id` `ON DELETE CASCADE`), `relativePath`, `thumbnailRelativePath`, `mimeType`, `widthPx`, `heightPx`, `sha256`, `isPrimary`, `createdAtEpochMs`.
  - Indices: `garmentId`, `(garmentId, isPrimary)`.
- **`garment_sets`** (`GarmentSetEntity`):
  - `id` (UUID), `label`, `typeCode`, `standalonePolicyCode`, `createdAtEpochMs`, `updatedAtEpochMs`.
- **`garment_set_members`** (`GarmentSetMemberEntity`):
  - Composite PK `(setId, garmentId)`, FKs to `garment_sets` and `garments` (`ON DELETE CASCADE`), `roleCode`, `isRequired`.

### Photograph Ownership & Storage

- Managed photos are stored in app-private `files/photos/<garmentId>/<photoId>.jpg` (long edge capped at `1600 px`) and thumbnails in `files/thumbs/<garmentId>/<photoId>.jpg` (`320 px`).
- EXIF orientation is applied during import and nonessential EXIF metadata (such as location) is stripped by re-encoding.
- **Duplicate:** Copies photos to independent files for the new garment.
- **Archive:** Preserves all metadata, photos, and set relationships.
- **Permanent Delete:** Removes DB records and deletes exclusively owned photo directories.

### Preferences (`AppearancePreferencesRepository`)

- `theme_mode` (`SYSTEM`, `LIGHT`, `DARK`, `AMOLED`)
- `use_dynamic_color` (`Boolean`)
- `default_style_profile` (`CONSERVATIVE_FORMAL`, `CLASSIC_FORMAL`, `RELAXED`)
- `wardrobe_view_mode` (`GRID`, `LIST`)

## Planned Future Tables (Phases 2–4)

- `dress_templates`, `dress_template_slots`, `outfits`, `outfit_items` (Phase 2)
- `wear_records`, `wear_items`, `outfit_feedback`, `planned_outfits` (Phase 3)
- `weather_snapshots`, `backup_history`, `tombstones` (Phase 4)
