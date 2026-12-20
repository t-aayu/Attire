# Fashion Engine Contract (Phase 2 Target)

Derived from `Attire_Fashion_Intelligence_and_Compatibility_Rulebook.docx` (v1.0) and Spec §7–9.

## Status

- **Phase 0:** Domain contracts defined in `domain/compatibility/RulebookContracts.kt`, `core/model/OutfitModels.kt`, and `core/model/HistoryAndProfileModels.kt`.
- **Phase 2:** Full rule pack (R01–R40), colour matrices, lazy backtracking generator, and 50 reference fixtures will be implemented.

## Hard Constraints vs Soft Preferences

- **Hard Constraints (R01–R07):** Availability, template required slots/categories, explicit exclusions, linked suit/set integrity, no duplicate physical garment across simultaneous roles, locked items & pairing blocks, layer compatibility. Never overridden by score.
- **Soft Preferences (R08–R40):** Colour matrices (jacket–trousers separates, shirt–tie, trousers–shoes), pattern coordination, warmth/weather comfort, wear rotation, personal preference, novelty, diversity.

## Scoring Weights (`ScoringWeights`)

| Component | Default Weight |
|---|---:|
| Colour compatibility | 30% |
| Pattern and stylistic compatibility | 15% |
| Weather suitability | 20% |
| Wear rotation | 20% |
| Personal preferences | 10% |
| Outfit novelty | 5% |

When weather is unavailable, `ScoringWeights.renormalizeWithoutWeather()` sets weather to `0.0` and renormalises the remaining 5 components proportionally.

## Style Profiles

- `CONSERVATIVE_FORMAL`
- `CLASSIC_FORMAL` (default)
- `RELAXED`

## Rule Representation & Testing Strategy

Rules will be represented as strongly typed Kotlin data structures (data-only, no scripting interpreter) keyed by stable IDs (`R01`–`R40`) and rule pack version (`1.0`). The 50 reference outfits in Rulebook §8–10 will be encoded as executable JUnit fixtures in Phase 2.
