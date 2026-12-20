# On-Device Colour Detection Implementation (Phase 1)

Derived from Rulebook v1.0 §3 and implemented in `ColorAnalyzer` (`domain/wardrobe`) + `AndroidColorDetector` (`data/local`).

## Implemented Pipeline

1. **Decode & Orient:** `PhotoStorageManager` applies EXIF orientation on import and stores sRGB JPEG copies. `AndroidColorDetector` decodes the managed image on `Dispatchers.Default` downsampled to longest edge `256 px` (`ColorDetectionDefaults.ANALYSIS_MAX_EDGE_PX`) in `ARGB_8888` / sRGB.
2. **Sampling Region:** Samples opaque pixels (`alpha >= 128`) within the central `60%` (`0.20..0.80` on X and Y) or an explicit `NormalizedCropRect`, weighting centre pixels higher (`0.5..1.5`).
3. **Quantisation & Mapping:** Quantises RGB into `16` levels per channel (`r shr 4`, `g shr 4`, `b shr 4`), computes weighted average RGB per occupied bin, and maps each bin to the nearest of the 20 palette anchors (`GarmentColor.paletteColors`) using perceptual weighted RGB distance.
4. **Primary & Secondary Selection:** Aggregates votes by `GarmentColor`. Suggests a secondary colour if its weighted share is `>= 20%` and it is not a neighbouring shade in the same non-accent family.
5. **Confidence:** `HIGH` if top vote `>= 60%` and leads the runner-up by `>= 20` percentage points; otherwise `CHECK_COLOR`.
6. **Tap-to-Sample:** `samplePatch` samples a `±5 px` patch around the tapped normalized coordinate, takes the median RGB of opaque pixels, and maps to the nearest palette colour.

## Override Behaviour & Known Limitations

- Manually confirmed colours (`ColorSpec.isConfirmed = true`) are never silently overwritten when adding or replacing photos.
- Lighting, warm indoor white balance, shadows, and busy backgrounds can still shift perceived colours (e.g., Navy vs Black, White vs Cream); manual palette selection and tap-to-sample remain one tap away.
