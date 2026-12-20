# Backup and Restore Contract (Phase 4 Target)

Derived from Product Spec §11 and Phase 0 §15.

## Status

- **Phase 0:** Contract documented; Android system cloud/device backup explicitly disabled (`android:allowBackup="false"`).
- **Phase 4:** Full `.attirebackup` export, verification, merge/replace restore, and periodic SAF backups.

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
