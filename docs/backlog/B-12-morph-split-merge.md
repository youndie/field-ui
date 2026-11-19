---
id: B-12
title: "Morph, split and merge: size and radius tweens, and the neck between containers"
status: done
priority: P1
size: M
stage: stage-1-materials
blocked_by: [B-10]
---

# B-12 — Morph, split and merge: size and radius tweens, and the neck between containers

A shape changes size and radius over `field.morph` 280 ms (circle to rectangle, FAB to sheet); containers — cards and list panels only (`field.merge.scope`) — split over 240 ms and merge over 200 ms with a neck whose width follows `field.neck.rule` (provisional).

- **The decision and its reason.** Port the engine's `neck` and the swipe prototype's gap logic, held to goldens from `R5-Swipe`; morph as a smoothstep tween of the primitive's rectangle and radius, as `tw`. Under reduced motion a morph is a 150 ms cross-fade and a split has no neck (`reducedMotion`).
- Rejected: Compose's `animateBounds` alone, which moves the box but not the contour.

- AC: the neck's width at each gap equals the golden; a FAB morphs into a sheet with the fill turning from accent to surface over the last 40 %; reduced motion shows no neck.
- Anchors: `reference/design-system/canvas/R5-Swipe.dc.html`, `reference/design-system/canvas/R5-Fab.dc.html`, `reference/design-system/tokens.json` (`field`)

## Result (2026-11-20)

- `field-core/src/commonMain/kotlin/io/github/youndie/field/engine/FieldContainers.kt`: `swipeList` (rows, gaps, joined rows with `it`/`ib` 0 and a divider, the action plate, necks), `neckWidth` (the token rule), `fabMorph` (one primitive from a 56 dp circle to the sheet; reduced motion cross-fades), `neckCommands`, `smoothstep`. `FieldPrim` gains the neck's `xl`, `xr`, `y0`, `y1`, `f`; the painter draws a neck as the engine does (edge, then fill inset by `edge.width`).
- `scripts/engine-goldens.mjs` runs the swipe and FAB prototypes' own scenes too: `ContainerGoldens.kt` holds 24 list states (nine drags at different fingers, a closing spacer, a returning row, each with and without reduced motion), 34 FAB frames (the morph's tween every 20 ms, both modes) and three neck paths.
- `ContainerGoldenTest` (5) green on the JVM, the iOS simulator and wasm; mutants in the neck's power and break, the fill's tail, the reduced-motion rule, the split travel and the joined rows' edge each fail a named test.
- Reduced motion: no neck, spacers close at once, the FAB and the sheet cross-fade over 150 ms (`reducedMotion.morph`), as the prototypes do. The components that use these (card and list, list item, FAB and sheet) wire them: [B-25](B-25-card-and-panel.md), [B-26](B-26-list-item-swipe.md), [B-19](B-19-fab-and-sheet.md).
- `./gradlew check` and `make check` green on the Mac.
