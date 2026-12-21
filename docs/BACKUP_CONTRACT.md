# Backup and Restore Contract (Implemented in Phase 4)

Derived from Product Spec §11, Phase 0 §15, and Phase 4 §14–31.

## Status

- **Phase 4:** Implemented in `BackupCrypto`, `BackupArchiveManager`, `BackupRetentionManager`, and `BackupRestoreScreen`. Android system cloud/device backup remains explicitly disabled (`android:allowBackup="false"`).

## Archive Format & Encryption

- **Extension:** `.attirebackup`
- **Encrypted Container (Default):** 38-byte AAD-authenticated binary header (`"ATTB"`, version `1`, flags `0x01`, big-endian PBKDF2 iterations `120,000`, 16-byte random salt, 12-byte random GCM nonce) + AES-256-GCM ciphertext + 128-bit auth tag. Key derived via `PBKDF2WithHmacSHA256` (portable across Android devices).
- **Logical ZIP Contents:** `manifest.json` (`formatVersion = 2`, backwards-compatible with `formatVersion = 1`; appVersion, dbSchemaVersion, rulePackVersion, createdAtEpochMs, counts, per-file SHA-256), `garments.json`, `garment_sets.json`, `dress_templates.json`, `selected_outfits.json`, `wear_history.json`, `outfit_plans.json`, `favourites.json`, `feedback.json`, `availability_events.json`, `weather_locations.json`, `settings.json`, `phase5.json` (dress schedules, trips, trip activities, packing items, rule/matrix overrides, imported rule packs, import source records), and `photos/<garmentId>/<photoId>.jpg`.
- **Exclusions:** `weather_key.enc`, `backup_cred.enc`, `weather_cache`, temporary staging files, and thumbnails.

## Safety, Retention & Crash Recovery

- **Resource Limits:** Max `2,000` entries, `512 MB` total expanded size, `25 MB` per photo, `32 MB` per JSON entry; ZIP slip / path traversal and duplicate entries rejected; image magic bytes validated.
- **Merge-First Default:** Matches by UUID, supports `KEEP_LOCAL`, `USE_BACKUP`, and `USE_NEWER` conflict policies, and is idempotent across repeated restores.
- **Full Replacement:** Requires verified preview, double confirmation, and verified pre-restore safety backup (`filesDir/safety_backups/`).
- **Crash Recovery:** `filesDir/restore_journal.json` (`STAGING` -> `DB_APPLIED` -> `FILES_COMMITTED`) cleaned up on next launch if interrupted.
- **Retention:** `BackupRetentionManager` retains up to 7 daily + 4 weekly `Attire_Auto_*.attirebackup` files in the SAF destination after verifying the new backup, never deleting manual files or the last known-good backup.

## Proposed Archive Structure

- Extension: `.attirebackup` (encrypted container using AES-GCM with password-derived key, random salt, and nonce; no plaintext temp retention).
- Contents:
  - `manifest.json` (archive schema version, app version, rule pack version, createdAt UTC, entity counts, per-file SHA-256 hashes)
  - `data.json` (garments, sets, templates, wear records with historical snapshots, favourite outfits, feedback & blocked pairings, availability/laundry events, outfit plans, rotation & personalisation settings, saved outfit weather snapshots, tombstones)
  - `photos/<garmentId>/<photoId>.jpg` (managed or original garment photos)
- **Exclusions:** Device-specific Keystore-encrypted WeatherAPI credentials (`weather_key.enc`) and replaceable forecast cache (`weather_cache`) MUST NOT be exported in portable backups.

## Restoration & Safety Principles

- Verify header, schema version, path traversal safety, per-file hashes, authentication tag, size limits, and free storage before staging.
- **Merge-first default:** Merge by stable UUID with explicit conflict resolution (including photos and tombstones).
- **Full replacement:** Requires double confirmation.
- **Transactional safety:** Create a verified pre-restore local safety copy, commit atomically, and maintain a recovery journal to survive interruption.
- **Storage Access Framework (SAF):** Persist folder URI permission for FolderSync-compatible local/automated backups (proposed retention: 7 daily / 4 weekly). No Google Drive API.
