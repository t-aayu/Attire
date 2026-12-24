# Fashion Engine Implementation (Phase 2)

Derived from `Attire_Fashion_Intelligence_and_Compatibility_Rulebook.docx` (v1.0) and Spec §7–9.

## Status

- **Phase 2:** Implemented in pure Kotlin (`domain/compatibility` & `domain/outfit`), independent of Android UI, Room, network, and external AI.
- **Rule Pack:** `attire-core-menswear-formal` v1.0 (`RulebookCatalog`), 40 rules (`R01–R40`), 50 executable reference fixtures (`Rulebook50FixturesTest`).

## Rule Coverage (`R01–R40`)

| Rule IDs | Responsibility | Implementation |
|---|---|---|
| `R01–R07` | Hard constraints (availability, template slots, exclusions, matching sets, duplicate roles, locks/blocks, layer compatibility) | `HardConstraintEvaluator` |
| `R08, R12–R18, R29–R30` | Light/dark contrast, near-match separates, belt/shoes, neutral foundation, accent limits, tie contrast, sweater harmony | `StyleAndWeatherEvaluator` |
| `R09–R11` | Jacket–trousers (separates), shirt–tie, trousers–shoes colour matrices | `CompatibilityMatrices` |
| `R19–R28` | Pattern coordination, style-profile restraint (`CONSERVATIVE_FORMAL`, `CLASSIC_FORMAL`, `RELAXED`) | `StyleAndWeatherEvaluator` |
| `R31–R33` | Upper-body warmth target (`>24°C`, `16–24°C`, `8–16°C`, `<8°C`), exposure/cold-tolerance shifts, feels-like range & removable-layer variability (`max - min >= 5°C`), rain advisory, missing-weather renormalisation | `StyleAndWeatherEvaluator` & `HourlyWeatherAggregator` |
| `R34–R36` | Category-based garment rotation (`min(100, 100 * elapsed / interval)`), accessory interval exclusion, and core-fingerprint historical novelty | `HistoryAndPreferenceEvaluator` |
| `R37–R38` | Bounded local preference learning (favourites, likes, context-aware dislikes, min-evidence colour pairs) & non-penalising Regenerate | `HistoryAndPreferenceEvaluator` & `TodayViewModel` |
| `R39–R40` | Core-item diversity selection & actionable no-outfit diagnostics | `DeterministicRecommendationEngine` |

## Candidate Generation & Limits

- Lazy backtracking (`DeterministicRecommendationEngine`) ordered by mandatory slots first and smallest candidate pool first.
- Early pruning on duplicate physical garments, blocked pairings, and linked matching-set constraints.
- Evaluation cap: `maxEvaluatedCandidates = 4,000` and `timeBudgetMs = 1,000 ms` (with cooperative coroutine cancellation in `TodayViewModel`).
- Returns 1 primary outfit + up to 4 diverse alternatives (filtered by core-role overlap `< 0.85`).

## Quality-Controlled Diversity & Transparent Rulebook Addendum

- **Quality Bands (`OutfitQualityBand` & `QualityThresholds`):** Valid outfits are classified into `PREFERRED` (`totalScore >= 75.0`, colour & pattern `>= 55.0`), `ACCEPTABLE` (`totalScore >= 60.0`, colour & pattern `>= 50.0`), and `LOW_CONFIDENCE`. Component-level guards prevent high total scores from masking poor colour or pattern compatibility.
- **Recommendation Style (`RecommendationStyle`):** `CONSISTENT`, `BALANCED` (default), and `VARIED` control the score window and deterministic seeded selection (`diversitySeed`) among qualified outfits, while hard constraints (`R01–R07`) remain strictly enforced.
- **Limited-Wardrobe Fallback:** `ACCEPTABLE` outfits are explored before failing; if only `LOW_CONFIDENCE` outfits exist and `allowLowConfidenceFallback` is false, the engine sets `hasOnlyLowConfidenceOutfits = true` and surfaces plain-language diagnostics so the owner can explicitly request `"Show less preferred combinations"`.
- **Enriched Rulebook (`RulebookCatalog` v1.1):** All 44 rules (`R01–R40`, `R_FORMAL_LAYER`, `W_LAYER`, `ACADEMY_PATTERN`, `ACADEMY_BELT_SHOE`) include human-readable titles, plain-language explanations, reasons, examples, and `Required` / `Recommended` / `Personal preference` labels, surfaced in `AttireRulebookScreen` and diagnostic links.
