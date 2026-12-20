# Phase 1 Physical-Device Testing Checklist

## Branding & Visual Identity
- [ ] Launcher icon displays the Midnight Teal Lapel & Tie motif cleanly on the home screen.
- [ ] Circular, squircle, and rounded-square launcher masks do not crop the lapels or tie.
- [ ] Monochrome themed icon renders cleanly on Android 13+ launchers when themed icons are enabled.
- [ ] Splash screen opens with Midnight Teal (`#0D4248`) background and app icon.
- [ ] Light, Dark, AMOLED Black, and Material You Dynamic Colour modes remain readable across all screens.

## Garment Management
- [ ] Add a garment without a photograph; verify auto-generated name and default warmth.
- [ ] Add a garment using Camera capture (verify no `CAMERA` permission prompt is required).
- [ ] Import a photograph using Android Photo Picker (verify no broad storage permission is required).
- [ ] Add multiple garments sequentially using **Save & add another**; verify category is retained while photo and confirmed colour are cleared.
- [ ] Edit garment metadata and verify unsaved-changes dialog when navigating back after edits.
- [ ] Duplicate a garment; verify independent photo copy and `Ready` availability without copying set membership.
- [ ] Archive and restore a garment; verify photos are preserved.
- [ ] Permanently delete a garment; verify confirmation dialog and removal.
- [ ] Change availability from Wardrobe long-press, Garment Details, and bulk multi-select.
- [ ] Create, edit, and dissolve a matching suit set; verify `Linked only` vs `Allow separate wear` policy.

## On-Device Colour Detection
Test real photographs of:
- [ ] White formal shirt
- [ ] Light blue shirt
- [ ] Navy blazer
- [ ] Black trousers
- [ ] Grey trousers
- [ ] Cream or beige garment
- [ ] Patterned shirt
- [ ] Multicoloured tie

Verify:
- [ ] Accepting colour suggestion updates the garment colour.
- [ ] Correcting inaccurate suggestion manually preserves the manual choice.
- [ ] Tap-to-sample in the zoomable photo viewer maps the tapped region to a broad colour.
- [ ] Secondary colour suggestion appears only when distinct and prominent.
- [ ] Low-confidence (`CHECK_COLOR`) banner prompts confirmation without blocking save.
- [ ] Colour detection works in Airplane Mode.
- [ ] Replacing a photo does not silently overwrite a manually confirmed colour.

## Reliability & Privacy
- [ ] Delete the source gallery image after importing; verify the garment photo remains visible in Attire.
- [ ] Force-close and restart Attire; verify garments, photos, sets, and grid/list preference persist.
- [ ] Test in Airplane Mode and verify Android System Settings -> App Info -> Permissions shows zero requested permissions.
