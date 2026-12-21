# Attire v1.0.0 — Physical-Device Acceptance Checklist

**Version:** `1.0.0` (`versionCode = 8`, `com.attire.wardrobe`)

## 1. Installation & Upgrade
- [ ] Upgrade from a previous signed build (or clean install + restore `.attirebackup` if migrating from debug-signed build).
- [ ] Application launches cleanly without crash; launcher icon (Midnight Teal Lapel and Tie) and splash screen render properly.
- [ ] First-launch Welcome dialog appears on an empty wardrobe and can be skipped or used to add the first garment.
- [ ] What's New dialog appears once on v1.0.0 and stays dismissed after tapping **Got it**.

## 2. Everyday Workflow
- [ ] Add a garment via **Quick Capture** (camera or Photo Picker; verify no broad storage or camera permission prompt).
- [ ] Confirm or correct automatic CIELAB colour suggestion.
- [ ] Generate an outfit on **Today**, lock a blazer, swap a tie, and confirm **Wore this today**.
- [ ] Verify the confirmed outfit appears in **History** timeline & calendar.

## 3. Advanced Functionality
- [ ] Test a **Lounge Suit** template with a linked matching suit; mark trousers in laundry and verify incompatible separates are not recommended.
- [ ] Generate a 7-day plan in **Planner**, lock Monday, and regenerate unlocked days.
- [ ] Create a trip in **Travel & Packing**, generate checklist, mark packed, **Start Trip Mode**, generate on **Today**, and **End Trip**.
- [ ] Review **Wardrobe Insights & Coverage** and **Fashion Rulebook & Preferences**.

## 4. Weather
- [ ] Configure a WeatherAPI key in **Settings → Weather Settings**, test connection, and select a location.
- [ ] Fetch weather online, enable airplane mode, and verify cached weather + manual override work offline.

## 5. Automation & Widgets
- [ ] Enable Morning/Evening/Laundry reminders and verify lock-screen privacy mode.
- [ ] Add 2×2 Compact and 4×2 Outfit widgets to home screen and verify updates after outfit generation/confirmation.
- [ ] Configure automatic backup folder via SAF and verify `AutoBackupWorker` skips when unchanged.

## 6. Backup & Cross-Device Migration
- [ ] Create an encrypted `.attirebackup` in **Settings → Backup & Restore** and run **Verify Backup**.
- [ ] Restore into a clean/disposable environment using Merge and Full Replacement; verify all garments, photos, history, plans, trips, and rule customisations.
- [ ] Open **Settings → Application Health & Maintenance**, run thumbnail/orphan checks, and review **Share Sanitised Diagnostic Report**.

## 7. UI & Accessibility
- [ ] Verify System, Light, Dark, AMOLED, and Material You themes.
- [ ] Verify large font scaling, keyboard handling in forms, and edge-to-edge insets.
