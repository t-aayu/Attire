# Attire — Phase 3 Physical-Device Testing Checklist

**Version:** `0.4.0-phase3`

Use this checklist to verify Phase 3 behaviour on a physical Android device.

---

## 1. Actual Wear Tracking & History
- [ ] Generate today's outfit on **Today** and tap **Wore this today** -> **Mark as Worn**.
- [ ] Verify the **Outfit worn** confirmation banner appears on **Today** and remains after regenerating recommendations.
- [ ] Tap **Undo** on the confirmation banner and verify the record is removed.
- [ ] Confirm wear again, open **History**, and verify the record appears under today's date with garment photos/colours.
- [ ] Record a second outfit on the same date (e.g., **Evening** or **Off Duty**).
- [ ] Tap **Log Yesterday** in **History**, select garments, and save a backdated entry.
- [ ] Open a record in **History**, edit its occasion/notes, and verify changes persist.
- [ ] Delete an incorrect record (confirm dialog) and verify **Garment Details -> Wear History** updates accordingly.

## 2. Rotation & Novelty
- [ ] Wear a shirt today, switch **Today** to **Tomorrow**, and generate an outfit; verify another eligible shirt is preferred when available.
- [ ] Temporarily send all other shirts to laundry so only the recently worn shirt is available; verify it remains eligible and is still recommended.
- [ ] Open **Settings -> Wardrobe Rotation**, select **Ignore rotation**, and verify recommendations ignore recent wear intervals.

## 3. Laundry & Dry Cleaning
- [ ] Open **Wardrobe -> Laundry** and send a shirt to **Laundry** with an expected return date.
- [ ] Send a blazer to **Dry Cleaning**.
- [ ] Verify both are excluded from **Today** outfit recommendations.
- [ ] Verify an overdue expected return date shows an **Overdue** indicator without automatically marking the garment Available.
- [ ] Return selected garments (or **Return All**) and verify they become eligible again.

## 4. Personalisation, Favourites & Blocked Pairings
- [ ] Save a **Favourite Outfit** from **Today** and open **Favourites** to rename, duplicate, and reuse it.
- [ ] Tap **Like** and **Dislike** (with an optional reason) on **Today**.
- [ ] Tap **Block Pair** ("Do not recommend together") for two garments, then tap **Regenerate** and verify they are no longer paired.
- [ ] Open **Settings -> Blocked**, unblock the pair, and verify it can be recommended again.
- [ ] Tap **Settings -> Reset Learned Preferences** and verify wardrobe, wear history, favourite outfits, and explicit blocks remain intact.

## 5. Outfit Planner
- [ ] Open **Planner** and plan tomorrow's formal outfit (auto-generated) and an evening outfit on the same date.
- [ ] Plan an outfit for a date outside the 3-day WeatherAPI forecast using manual temperature/rain inputs.
- [ ] Send one of the planned garments to laundry and verify **Planner** flags the conflict.
- [ ] Verify planning alone does **not** increment garment wear statistics.
- [ ] Tap **Confirm as Worn** on a plan and verify it creates a **History** record.

## 6. Reliability & Privacy
- [ ] Force-close and reopen Attire; verify wear history, favourites, feedback, laundry events, and plans persist.
- [ ] Enable Airplane Mode and verify all Phase 3 features (confirm wear, history, rotation, laundry, planning, preference learning) work offline.
- [ ] Verify no location or broad storage permissions are requested in Android App Settings.
