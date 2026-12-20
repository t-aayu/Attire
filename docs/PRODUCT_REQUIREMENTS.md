# Product Requirements (Phase 0 Baseline)

Derived from `Attire_Product_Design_and_Technical_Specification.docx` (v1.1).

## Core Promise

Open Attire, see one suitable outfit, optionally swap an item, and confirm what was actually worn—entirely offline, without requiring fashion theory or textile expertise.

## Feature Catalogue Summary

- **F01–F09, F33, F36 (Phase 1 — Wardrobe & Colour Detection):** Onboarding, Wardrobe CRUD, 16 garment categories, quick capture, local photos, garment details, suit/set linking, search/filter, availability tracking, on-device colour detection, accessibility.
- **F10–F16, F19, F21, F12 (Phase 2 — Daily Engine):** Dress code templates, context, manual weather override, daily recommendation, regenerate/diversity, lock & replace, manual builder, favourites, rotation.
- **F28 (Phase 2.1 — Brought Forward from Phase 4):** Optional WeatherAPI.com HTTPS retrieval, user-supplied Keystore API key, manual city search, saved locations, persistent Room cache, foreground refresh, hourly period aggregation, and manual weather override precedence.
- **F17–F18, F20, F22–F23 (Phase 3 — Real-World Use):** Confirm wear, wear history (multiple outfits/day), feedback, laundry tracking, planning.
- **F24, F29–F32 (Phase 4 — Context & Resilience):** Local notifications, widget, portable `.attirebackup` export/merge/replace, automated local backups, settings & diagnostics.
- **F25–F27, F34–F35 (Phase 5 — Enhancements):** Weekly planner, packing assistant, insights, optional Agenda/AcademyOS import, advanced rule management.

## Privacy & Offline Boundaries

- No user accounts, analytics, telemetry, or advertising.
- Zero location permissions or broad storage permissions; `INTERNET` and `ACCESS_NETWORK_STATE` are used exclusively for optional user-configured WeatherAPI.com requests.
- All core wardrobe and outfit recommendation intelligence runs deterministically on-device.

## Approved Architecture Decisions (Updated through Phase 4)

1. **App identity:** `Attire` / `com.attire.wardrobe` (approved).
2. **Rulebook:** Versioned companion rule pack v1.0 with conservative defaults.
3. **Network:** Optional WeatherAPI.com HTTPS retrieval only (Phase 2.1 + Phase 4 scheduled refresh); manual override always available.
4. **Data protection:** App-private storage + Android Keystore credentials + portable AES-256-GCM `.attirebackup` archives (no SQLCipher).
