---
id: B-22
title: "Progress indicators and the loading indicator"
status: done
priority: P1
size: S
stage: stage-2-components
blocked_by: [B-11]
---

# B-22 — Progress indicators and the loading indicator

The design draws it on `R4-Communication` in the section «Индикаторы прогресса / Индикатор загрузки», with the states: linear and circular, determinate and indeterminate; the breathing dot. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"progress"`, `"loading-indicator"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the fill's head glows; indeterminate gives `medium.pulse`; the dot breathes with its period.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Communication.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldLinearProgress(progress: Float?, modifier)`, `FieldCircularProgress(progress: Float?, modifier)`, `FieldLoadingIndicator(modifier)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldProgress.kt`; a new primitive kind `s` (a light source that draws nothing, the prototype's `add('s', …)`) for the ring's head.
- Numbers chosen here (research D14): indeterminate, a segment of 32 % (where the page draws it) runs the track, or a third of the ring turns, once every `medium.pulse` period with a pulse at each start; the loading indicator's breath a sine from its widest at the pulse; still, under reduced motion, at the page's places.
- References: linear 60 %, indeterminate, circular 60 %, the loading dot small and wide, both themes (10). `FieldProgressTest`: 2–25 px, all anti-aliasing at rounded ends and arcs (the page's ring is 61.7 %), held ±3. Behaviour: the fill follows progress with its 8 dp head the source; an indeterminate bar pulses every 1.2 s; the dot breathes 16 → 12 over half a period with emission 0.6; nothing moves or is sent under reduced motion.
- Mutants: a dark head, the segment at the track's start, a dot that does not breathe, pulses under reduced motion, an arc of 3.5 — each fails.
- `./gradlew check` and `make check` green on the Mac.
