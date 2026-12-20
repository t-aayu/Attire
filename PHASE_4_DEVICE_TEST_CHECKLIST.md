# Attire — Phase 4 Physical-Device Testing Checklist

**Version:** `0.5.0-phase4`

Use this checklist to verify Phase 4 behaviour on a physical Android device.

---

## 1. Automatic Daily Outfit Preparation
- [ ] Open **Settings -> Automation, Reminders & Widgets** and enable **Automatic daily preparation** (default 05:30 AM).
- [ ] Verify **Run Outfit Preparation Now** generates a recommendation when Today is empty without creating a wear record.
- [ ] Manually select or plan an outfit, run preparation again, and verify the manual selection / plan is **preserved** (never overwritten).
- [ ] Test automatic preparation in Airplane Mode (without internet and without cached weather) and verify it still produces a valid outfit.

## 2. Notifications & Privacy
- [ ] Enable **Morning outfit reminder** and confirm the `POST_NOTIFICATIONS` permission prompt appears only when enabling notifications.
- [ ] Deny notification permission once and verify core app functionality continues working and **System Settings** link is shown.
- [ ] Grant notification permission and test **Morning outfit reminder**, **Evening planning reminder** (verify suppressed when tomorrow already has a plan), **Wear confirmation reminder** (only when unconfirmed), and **Laundry return reminders** (grouped summary).
- [ ] Switch **Notification privacy** to **Show generic reminder only** and verify garment names are hidden from lock-screen / notification content.

## 3. Home Screen Widgets & Launcher Shortcuts
- [ ] Add both **Attire Compact** (2×2) and **Attire Today's Outfit** (4×2) widgets to the home screen.
- [ ] Verify widget states update for: *Not generated*, *Recommended*, *Selected*, *Worn today*, and *Needs attention* (when a selected garment is sent to laundry).
- [ ] Test **Widget Privacy** modes (*Show garment names without photos* and *Show status only*).
- [ ] Long-press the Attire launcher icon and test shortcuts: **Generate Outfit**, **Add Garment**, **Log Worn Outfit**, and **Laundry** (including cold-start launch).

## 4. Manual & Automatic Backups (.attirebackup)
- [ ] Open **Settings -> Backup & Restore** and tap **Create Backup (.attirebackup)**.
- [ ] Save an AES-256-GCM encrypted backup via Android SAF and confirm verification succeeds.
- [ ] Tap **Verify Backup**, test an incorrect password (must fail with clear error), then test the correct password (must report valid counts).
- [ ] Select a local SAF folder (e.g., `Attire/Backup`), set an automatic backup password, and enable **Daily automatic backup**.
- [ ] Confirm **FolderSync** can independently read completed `.attirebackup` files from that folder without seeing `.tmp_*` staging files.
- [ ] Revoke folder permission in Android settings and verify Attire reports a clear failure status without deleting existing backups.

## 5. Restore (Merge-First & Full Replacement)
- [ ] Select a backup via **Restore Backup**, inspect **Restore Preview**, and perform a **Merge** restore.
- [ ] Restore the **same** backup a second time and verify **0 duplicate** garments, wear records, or favourite outfits are created.
- [ ] On a disposable test dataset, test **Full Replacement** (double confirmation + pre-restore safety backup) and verify garments, photos, wear history, plans, favourites, and laundry events are restored.
- [ ] Verify **WeatherAPI key** is **not** exported or restored and must be re-entered on a new device.

## 6. Privacy & Storage
- [ ] Confirm **Clear Replaceable Caches** frees staging/weather cache without deleting managed garment photos, wear history, or verified backups.
- [ ] Verify no location or broad storage permissions are requested in Android App Settings.
