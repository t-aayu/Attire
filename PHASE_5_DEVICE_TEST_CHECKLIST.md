# Attire — Phase 5 Physical-Device Test Checklist

**Version:** `0.6.0-phase5` (`versionCode = 7`)

## 1. Weekly Planning
- [ ] Open **Planner** and tap **Generate Week** to preview a 7-day formal outfit plan.
- [ ] Create a **Reusable Weekly Schedule** with different dress codes across weekdays.
- [ ] Preserve an existing selected/planned outfit and verify **Lock** protects Monday's outfit.
- [ ] Tap **Regenerate Unlocked** and verify Monday remains untouched while unlocked days update.
- [ ] Verify simulated rotation varies shirts across consecutive days.
- [ ] Confirm **History** has zero new actual wear records after generating plans.
- [ ] Plan dates beyond WeatherAPI's 3-day forecast coverage and verify weather assumptions are labelled accurately.
- [ ] Mark a planned garment as in laundry and verify conflict/availability diagnostics appear.

## 2. Travel & Packing Companion
- [ ] Open **Planner → Travel** (or **Settings → Travel & Packing Companion**) and create a 5-day official trip.
- [ ] Configure packing style (`Pack light` / `Balanced` / `Prefer additional variety`) and laundry assumption.
- [ ] Tap **Generate Packing List** and verify duplicate physical garments are consolidated with planned use counts.
- [ ] Add a manual packing item (e.g. `Laundry bag`, `Umbrella`) and mark garments as packed.
- [ ] Share the checklist via the Android Sharesheet.
- [ ] Tap **Start Trip Mode** and verify **Today** recommendations exclude garments left at home.
- [ ] Record actual wear during the trip.
- [ ] Tap **End Trip** and verify ordinary full-wardrobe scope returns.

## 3. Wardrobe Insights & Coverage
- [ ] Open **Settings → Wardrobe Insights & Coverage**.
- [ ] Switch periods (`Last 7 days`, `Last 30 days`, `All time`) and verify utilisation ratio updates.
- [ ] Review **Frequently Used**, **Underused / Long-Unworn**, **Colour Distribution**, **Frequent Pairings**, and **Laundry Summary**.
- [ ] Edit or delete a historical wear record in **History** and verify Insights recompute immediately.
- [ ] Review **Wardrobe Coverage & Gap Analysis** (absent vs temporarily unavailable vs incomplete metadata).

## 4. Advanced Rule Management
- [ ] Open **Settings → Fashion Rulebook & Preferences**.
- [ ] Toggle an optional soft rule (e.g. `R08` or `R15`) and adjust a Jacket & Trousers matrix rating.
- [ ] Verify mandatory rules (`R01–R07`) cannot be disabled.
- [ ] Generate an outfit on **Today** and verify mandatory constraints remain enforced.
- [ ] Tap **Reset Defaults** and verify wardrobe/history remain intact.

## 5. Schedule Import
- [ ] Share text (e.g. `"Monday: Formal Winter Attire"`) to **Attire** from another app, or open **Planner → Import**.
- [ ] Confirm date/template mapping and import a structured JSON or CSV file.
- [ ] Review conflict resolution (`Keep existing` vs `Replace with imported`) and duplicate-import warnings.

## 6. Backup & Restore
- [ ] Open **Settings → Backup & Restore** and create an encrypted `.attirebackup` containing Phase 5 data.
- [ ] Run **Verify Backup** and confirm trips, packing items, schedules, and rule overrides are counted.
- [ ] Restore into a disposable test environment and verify trips, packing checklists, schedules, rule customisations, and recomputed analytics.
