---
id: B-38
title: "Chips: assist, filter, input, suggestion"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-11, B-13]
---

# B-38 — Chips: assist, filter, input, suggestion

The design draws it on `R4-Selection` in the section «Чипы», with the states: per kind: rest, selected, hover, focus, pressed, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"chip"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: a selected filter chip is a source (`R5-Medium`, `chip`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Selection.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldChip(selected, onClick, label, …)`, `FieldFilterChip(selected, onClick, label, …)`, `FieldAssistChip(label, icon, onClick, …)`, `FieldInputChip(label, onRemove, modifier, onClick, enabled)` and `FieldSuggestionChip(label, onClick, …)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldChip.kt`.
- As the medium prototype draws its chips (`add('n', …, { s: tw('chip' + i, …, 160), p: held })`) and the page their kinds: a block 34 tall, radius 2, on a 48 dp target; the label in 14 / 20, muted at 400, in the text colour at 500 when selected and in the text colour while pressed, the block then the accent edge and fill, a source, turning over 160 ms (at once under reduced motion); a centred label at Chrome's fractional x (D19); the filter chip's check and the assist chip's icon 8 dp in with the label 6 after; the input chip's label 12 in and its remove — `close` in `color.muted` — across its last 36 dp.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): a chip is as wide as its label, 12 dp either side, or as its modifier makes it (the page's 104 and 140 are the designer's boxes, as the engine's `chipW`); the input chip's remove has a 48 dp target wider than the chip's end, named by `FieldStrings.clear`, and the chip itself is clickable only with `onClick`; the generic `FieldChip` is the prototype's toggled chip, the filter chip adds the check when selected.
- References: the chip at rest, selected, hovered, focused, pressed, disabled, and the four kinds, in both themes (20), hover, press and focus reached by a real mouse, touch and Tab. `FieldChipTest`: 0–2 px; hovered 86–92 px with the page's cursor; disabled 270–532 px (X6). `FieldChipBehaviourTest`: a click and Space toggle a filter chip, which says so and lights over 160 ms on a 48 dp target; an input chip's remove acts and the chip without `onClick` has no click; a chip is as wide as its label.
- A mutant on the remove's target found it clamped to 36 × 34 by the box it sat in; it now takes its whole 48 × 48, held by the test.
- Mutants: a height of 32, a padding of 16, the icon 12 in or 8 before the label, a remove of 44, a turn of 1 ms, no check on a selected filter chip, an input chip always clickable, a pressed label muted, the label centred to the pixel, a remove of 24 — each fails.
- `./gradlew check` and `make check` green on the Mac.

