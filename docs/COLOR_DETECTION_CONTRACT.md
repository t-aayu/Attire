# On-Device Colour Detection Contract (Phase 1 Target)

Derived from Rulebook v1.0 §3.

## Status

- **Phase 0:** Contract defined in `domain/wardrobe/ColorDetectionContract.kt` and `core/model/GarmentColor.kt`.
- **Phase 1:** Bitmap pipeline implementation using Android Photo Picker / CameraX.

## Intended Pipeline

1. Decode image honouring EXIF orientation, convert to sRGB, downsample longest edge to `256 px` (`ColorDetectionDefaults.ANALYSIS_MAX_EDGE_PX`).
2. Sample opaque pixels in the central `60%` region (or user crop), weighting centre pixels higher while preserving legitimate white and black garments.
3. Quantise into `16` RGB levels per channel and map occupied bins to the nearest of the 20 palette anchors (`GarmentColor.paletteColors`) using weighted RGB distance.
4. Suggest top family as primary; suggest secondary if a distinct non-neighbouring family reaches `>= 20%` weighted votes.
5. Provisional confidence: `HIGH` if top vote `>= 60%` and leads next by `>= 20` percentage points; otherwise `CHECK_COLOR`.
6. Always allow manual confirmation, tap-to-sample (`sampleAtPoint`), or `OTHER` / `UNKNOWN`. Never silently overwrite user-confirmed colours.

## Privacy & Constraints

- Zero network calls, zero image uploads, zero external AI APIs, no TensorFlow Lite.
- Photographs are optional; incomplete metadata never blocks saving.
