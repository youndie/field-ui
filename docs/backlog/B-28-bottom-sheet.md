---
id: B-28
title: "Bottom sheet"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-12, B-25]
---

# B-28 — Bottom sheet

The design draws it on `R4-Containment` in the section «Нижний лист», with the states: grown from its source, an item pressed. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"bottom-sheet"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: 50 % scrim; grows from its source with the FAB's morph.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldBottomSheet(visible, onDismiss, modifier, source, content)` and `FieldSheetItem(text, onClick, modifier, enabled)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldBottomSheet.kt`.
- Read from the page and the row: the screen's width, as tall as its content, a block of radius 2 at the bottom over a scrim of 50 % black; a handle of 32 × 2 in the line 10 dp from the top; rows of 48 from 22 dp down, ending 22 dp above the bottom; a row's text in `type.body` 16 dp in; pressed, the row a block 4 dp in from the sheet's sides, squashed.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): `source`, a rectangle in root coordinates, is where it grows from with the FAB's morph over `field.morph` (its rectangle interpolated to the sheet's, the content showing over the last 15 %, as the FAB's sheet's does); without one it comes up from the bottom edge with its content; under reduced motion it fades over 150 ms where it stands; a tap on the scrim, Escape, or a drag down past a third of its height lets it go, a shorter drag springs back over `field.merge`; a row is shapeless at rest and shows the surface under a mouse, as the icon button does.
- References: grown and with an item pressed, over the page's phone (its 1 dp divider border and muted rows drawn by the fixture under the scrim), in both themes (4), the press by a real touch. `FieldBottomSheetTest`: 0 px. `FieldBottomSheetBehaviourTest`: without a source it comes up from the edge, 140 tall for two rows; from a source it grows out of it to the full width; a tap on the scrim, Escape and a drag of 60 let it go, a drag of 20 does not; a row acts and its press is a block 382 wide, 4 dp in.
- Mutants: the handle at 8, the rows from 20, a bottom of 16, rows not inset, a scrim of 40 %, a drag of the whole height, the source ignored, Backspace for Escape, the scrim not tappable — each fails.
- `./gradlew check` and `make check` green on the Mac.

