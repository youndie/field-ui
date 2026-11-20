---
id: B-19
title: "FAB and its expansion into a sheet"
status: done
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-12, B-13]
---

# B-19 — FAB and its expansion into a sheet

The design draws it on `R4-Actions` in the section «FAB и раскрытие в лист», with the states: rest, hover, pressed, expanding 33 % and 66 %, sheet, focus, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"fab"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: size and radius over `field.morph`, fill from accent to surface over the last 40 % (`R5-Fab`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldFab(icon, contentDescription, onClick, modifier, enabled, interactionSource)` and `FieldFabSheet(expanded, onExpandedChange, icon, contentDescription, sheetHeight, modifier, fabMargin, sheetContent)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldFab.kt`; the morph is B-12's `fabMorph`, drawn as field primitives (`FabMorph`, internal).
- Numbers chosen here (research D14): the FAB 16 dp from the bottom right; the sheet full-width, `sheetHeight` tall, reaching 4 dp past the bottom (the prototype); the content fading in over the last 15 % and following the sheet's top, the plus fading over the first third (the prototype's labels); only the scrim above the sheet folds it back.
- The page draws its 33 % frame with the plus whole; the engine has faded it to 1 % — the kit follows the engine (D4).
- References: the FAB at rest, pressed, focused, disabled; the morph at 33, 66 and 100 % inside the page's 160 × 96 box; both themes (14). `FieldFabTest`: the finished sheet 0 px; the circle 83–161 px of arc anti-aliasing; disabled X6; the morph frames 582–854 px (fractional places and the plus); each held at its measured size ±3.
- Behaviour: the resting FAB lights; a click grows it into a 390-wide sheet at its height, radius 2; a press on the sheet keeps it; collapsing returns the circle; under reduced motion the circle and the sheet cross-fade within 150 ms without travelling.
- Mutants: a dark FAB, the icon in the text colour, the scrim folding from the sheet, no cross-fade — each fails.
- `./gradlew check` and `make check` green on the Mac.
