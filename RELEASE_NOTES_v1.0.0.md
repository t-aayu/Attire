# Attire v1.0.0 — Release Notes

**Attire** is a private, intelligent wardrobe companion that helps you decide what to wear based on your existing clothes, dress requirements, weather, wear history, and personal preferences.

## Highlights in v1.0.0

- **Digital Wardrobe:** Organise shirts, trousers, blazers, matching suits, ties, sweaters, traditional wear, shoes, and accessories with quick capture, search, filters, favourites, and archiving.
- **On-Device Colour Detection:** Automatically detects broad garment colours from photographs using local CIELAB analysis, with manual correction and tap-to-sample support.
- **Intelligent Outfit Recommendations:** Deterministic pure-Kotlin Rulebook v1.0 (`R01–R40`) with 9 configurable dress code templates, 3 style profiles, lock/swap/regenerate, and a manual outfit builder.
- **Weather-Aware Selection (Optional):** Free-plan WeatherAPI.com 3-day hourly forecasts with Keystore-encrypted API key storage, manual city search, persistent local cache, and manual weather override.
- **Wear History, Rotation & Laundry:** Confirm outfits as worn, browse timeline & calendar history, track laundry/dry-cleaning returns, and enjoy automatic rotation and bounded preference learning.
- **Weekly Planning & Travel Companion:** Generate 7-day plans using reusable dress schedules, plan trips with deduplicated packing checklists, and activate Trip Mode to scope recommendations to packed items.
- **Wardrobe Insights & Coverage:** Track wardrobe utilisation, most/underused garments, colour distribution, frequent pairings, and template coverage gaps.
- **Automation, Widgets & Encrypted Backups:** Optional WorkManager reminders, 2×2 & 4×2 home screen widgets, launcher shortcuts, and portable AES-256-GCM `.attirebackup` archives with merge-first and full-replacement restore.
- **Application Health & Privacy:** Zero accounts, zero analytics/telemetry, zero location or broad storage permissions, plus an Application Health Centre with safe maintenance utilities and sanitised diagnostics.

## Optional Setup
- **WeatherAPI Key:** To enable automatic forecasts, create a free key at [weatherapi.com/signup](https://www.weatherapi.com/signup) and enter it in **Settings → Weather Settings**. Attire works fully offline without an API key.
- **Notifications & Auto-Backup:** Opt in via **Settings → Automation & Notifications** and **Settings → Backup & Restore**.

## Known Limitations
- WeatherAPI free-plan forecasts cover up to 3 days; dates beyond forecast range use manual weather or unknown-weather handling.
- Timetable/schedule import from external apps (such as AcademyOS or Agenda) uses Android Sharesheet text and structured JSON/CSV files.
