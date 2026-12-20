# Data Model

## Implemented in Phase 4 (Room Schema v6)

### Phase 1–3 Tables (Preserved via `MIGRATION_1_2` -> `MIGRATION_4_5`)
- `garments`, `garment_photos`, `garment_sets`, `garment_set_members`, `dress_templates`, `dress_template_slots`, `selected_outfits`, `selected_outfit_items`, `weather_locations`, `weather_cache`, `wear_records`, `wear_record_items`, `favourite_outfits`, `favourite_outfit_items`, `outfit_feedback`, `availability_events`, `outfit_plans`, `outfit_plan_items`

### Phase 4 Tables & Secure Storage (Added via `MIGRATION_5_6`)
- **`backup_history`** (`BackupHistoryEntity`):
  - `id`, `operationTypeCode`, `originCode`, `timestampEpochMs`, `fileName`, `destinationLabel`, `sizeBytes`, `verificationPassed`, `success`, `restoreModeCode`, `summaryMessage`.
  - Index: `(timestampEpochMs)`.
- **Android Keystore (`AndroidKeystoreBackupCredentialStore`)**:
  - AES-256-GCM encrypted automatic backup password stored in app-private `filesDir/backup_cred.enc` (never exported in `.attirebackup`).

### Phase 1 Tables (Preserved via `MIGRATION_1_2`)
- `garments`, `garment_photos`, `garment_sets`, `garment_set_members`

### Phase 2 Tables (Added via `MIGRATION_2_3`, `exportSchema = true`)
- **`dress_templates`** (`DressTemplateEntity`):
  - `id`, `name`, `description`, `version`, `prohibitedCategoriesCsv`, `requiresMatchingSet`, `isBuiltIn`, `isDefault`, `isArchived`, `createdAtEpochMs`, `updatedAtEpochMs`.
  - Index: `(isArchived, isDefault)`.
- **`dress_template_slots`** (`DressTemplateSlotEntity`):
  - Composite PK `(templateId, roleCode)`, FK -> `dress_templates.id` (`ON DELETE CASCADE`), `allowedCategoriesCsv`, `requirementCode`, `requiresMatchingSet`.
- **`selected_outfits`** (`SelectedOutfitEntity`):
  - `id`, `localDateIso`, `zoneId`, `segmentCode`, `templateId`, `templateVersion`, `styleProfileCode`, `exposureCode`, `coldToleranceCode`, `weatherTempC`, `weatherIsRainy`, `weatherIsWindy`, `weatherSourceCode`, `sourceCode`, `rulePackVersion`, `isCompliantWithTemplate`, `lockedGarmentIdsCsv`, `excludedGarmentIdsCsv`, `updatedAtEpochMs`.
  - Unique index: `(localDateIso, segmentCode)`.
- **`selected_outfit_items`** (`SelectedOutfitItemEntity`):
  - Composite PK `(selectedOutfitId, roleCode)`, FK -> `selected_outfits.id` (`ON DELETE CASCADE`), `garmentId`, `displayNameSnapshot`, `primaryColorCodeSnapshot`, `categoryCodeSnapshot`.

### Phase 2.1 Tables & Secure Storage (Added via `MIGRATION_3_4`)
- **`weather_locations`** (`WeatherLocationEntity`):
  - `id`, `name`, `region`, `country`, `latitude`, `longitude`, `timezoneId`, `isDefault`, `displayOrder`, `createdAtEpochMs`, `updatedAtEpochMs`.
- **`weather_cache`** (`WeatherCacheEntity`):
  - `locationId` (PK, FK -> `weather_locations.id` `ON DELETE CASCADE`), `forecastJson`, `fetchedAtEpochMs`, `observationEpochMs`, `coverageEndEpochMs`, `providerId`, `timezoneId`.
- **Android Keystore (`AndroidKeystoreApiKeyStore`)**:
  - AES-256-GCM encrypted WeatherAPI key stored in app-private `filesDir/weather_key.enc` (never in Room, DataStore, or portable backups).

### Preferences (`AppearancePreferencesRepository`)
- `theme_mode`, `use_dynamic_color`, `default_style_profile`, `wardrobe_view_mode`
- **Phase 2 additions:** `cold_tolerance`, `last_template_id`, `last_exposure`, `last_segment`
- **Phase 2.1 additions:** `auto_weather_enabled`, `weather_refresh_interval_hours`, `weather_connection_status`

## Planned Future Tables (Phases 3–4)
- `wear_records`, `wear_items`, `outfit_feedback`, `planned_outfits` (Phase 3)
- `backup_history`, `tombstones` (Phase 4)
