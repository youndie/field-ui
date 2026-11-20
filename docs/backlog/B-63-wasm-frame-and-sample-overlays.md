---
id: B-63
title: "The frame's cost after the Mac pass: the medium, the still contours, the light's levels; the sample's overlays"
status: done
priority: P1
size: M
stage: stage-4-hardening
blocked_by: [B-62]
---

# B-63 — The frame's cost after the Mac pass: the medium, the still contours, the light's levels; the sample's overlays

[B-62](B-62-mac-pass-jvm-and-wasm.md) left a tap at 12.7 ms p50 at CPU ×2 in the browser and named what remained:
`pow` in the medium (F05) and the sample's overlays under the header (F04). The owner asked to go on with fixes and
measurements on the Mac.

- **The decision and its reason.** Cut only what is computed again with the same result (D17's rule): an impulse
  never moves, so a node's distance, falloff and near term are kept for its life; a shape the wave has not reached
  keeps its still polyline; the sources' light levels are kept while the sources stand still. Every value stays the
  engine's to the bit. And lift the sample's overlays to the window's root.
- Rejected: JavaScript's `Math.pow` on wasm — it differs from `fdlibm` in the last place and the goldens are exact
  there (D3); a coarser grid or a slower breath — they change the look.

- AC: each cut held by the goldens or a test against a fresh computation, with a killed mutant; the browser and the
  JVM measured before and after with a control; the sample's scrim over the header, tested.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/engine/FieldMedium.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/engine/FieldLight.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt`, `sample/src/commonMain/kotlin/io/github/youndie/field/sample/FieldUiSample.kt`

## Result (2026-11-20)

| Cut | Held by | Mutant |
|---|---|---|
| The medium keeps each impulse's `r - r0`, `(1 - r / reach)^1.2` and `exp(-lr²)` per node for its life | `EngineGoldenTest` (exact on the JVM, iOS and wasm) | the kept distance off by 1e-9 — killed |
| A shape where `FieldMedium.quiet` holds over it and its swell keeps its still polyline while the medium waves | `MediumQuietTest`: in every quiet box `med` reads exactly 0 at every half-dp point | the check one grid column short — killed |
| The light keeps its sources' levels while the list of sources is equal | `LightLevelsTest`: after each change the light equals a fresh one byte for byte | the levels never refreshed — killed (it survived before the test) |
| The sample hands a section's overlays to a slot at the window's root | `SampleAppTest`: a bottom sheet darkens the header | overlays kept in the page — killed |

**The browser** (`logs/b-63/2026-11-20-wasm.log`; headless Chrome, 390 × 844, CPU ×2 as the phone proxy), frame work
p50 / p95 in ms:

| Scene | B-61 | after B-62 | after B-63 |
|---|---|---|---|
| A tap on Actions | 17.4 / 19.1 | 12.7 / 14.6 | 8.0 / 8.8 |
| Navigation, breathing | 7.4 / 7.9 | 4.9 / 5.6 | 4.7 / 5.0 |
| Selection, breathing | — | 7.3 / 8.3 | 6.7 / 7.2 |
| A slider dragged on Selection | — | — | 12.5 / 13.5 |

The control raises the p50 by 0.4–1.4 ms in the tap, breath and drag scenes. On Actions at rest, where a
loading bar loops at 60 fps with frames of mixed cost, it reads −0.7 and −0.2: that scene is not judged and is not in
the table. At CPU ×1 the recorder reads idle breathing at ~8 ms a frame and
15 fps where CPU ×2 reads 4.5 ms and 20 fps; a CPU profile shows the same work at both rates, so the difference is a
wait inside Chrome, not the kit's (logged).

**The JVM** (`logs/b-63/2026-11-20-jvm-interleaved.log`), the B-05 bench at `main` before this item and at it,
interleaved three times on a quiet Mac, every control seen (0.96–1.17 ms for 1):

| Scene, work p95 | before | after | threshold |
|---|---|---|---|
| A tap (the worst wave) | 1.68–1.70 | 0.87–0.88 | 2 |
| Breathing, the whole scene recorded | 0.49–0.52 | 0.41–0.45 | 0.5 |
| Breathing, the light as a layer | 0.31–0.38 | 0.26–0.30 | 0.5 |

All three of B-05's verdicts are green with this item, the whole-scene breath for the first time (research §1.12a).
