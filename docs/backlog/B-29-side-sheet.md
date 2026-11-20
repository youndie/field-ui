---
id: B-29
title: "Side sheet, desktop"
status: done
priority: P3
size: S
stage: stage-2-components
blocked_by: [B-28]
---

# B-29 — Side sheet, desktop

The design draws it on `R4-Containment` in the section «Боковой лист», with the states: modal with scrim, standard beside content. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"side-sheet"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: —.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldSideSheet(title, modifier, onClose, content)` and `FieldModalSideSheet(open, onDismissRequest, title, modifier, returnFocus, content)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSideSheet.kt`.
- As the page draws them (components.json `side-sheet`, R4-Containment «Боковой лист»): the standard sheet the surface with a 2 dp line along its start, beside the content; the modal one the block at the screen's end over a scrim of 50 % black, as tall as the screen. Inside both: a header of 48, 4 dp down, the title in 18 / 24 · 500 16 dp in and the close button (`FieldStrings.close`) on a 48 dp target, its 44 dp shape ending 4 dp before the end; a 2 dp rule 52 dp down, 16 in from either side; the content from 60 dp down, its rows 4 dp apart.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): 256 wide by default, the row's least, or the modifier's width (the page's 248 in its 480 window is the fixture's); the modal sheet slides in from the end over `field.morph` (at once under reduced motion), as the modal drawer; the focus moves in onto a holder with no ring, stays in and goes back to `returnFocus`; the scrim, Escape and the close button dismiss it, a tap on the sheet does not; the standard sheet's close button only with `onClose`.
- References: modal and standard, in their window, in both themes (4); the window, its border and its muted rows are the fixture's, as the bottom sheet's phone. `FieldSideSheetTest`: 0–6 px, the checked checkboxes' corners, and standard 4 px more where the page's window border crosses the sheet's line. `FieldSideSheetBehaviourTest`: the standard sheet 256 wide and as tall as it is given, its rows from 60 down 4 apart, the close button where the page puts it and acting, none without `onClose`; the modal one half way in at 140 ms, then at the screen's end, 256 × the screen; a tap on the sheet does not dismiss it, the scrim, Escape and the close button do; the focus moves in, stays in across Tabs and returns to the opener.
- On the way: the slide first stood inside the caller's modifier, so a tag on the sheet saw it unmoved; it is now the outermost.
- Mutants: a width of 248, the header flush with the top, a padding of 12, the close 6 from the end, the rule 48 down, the content 56 down, rows with no gap, a scrim of 40 %, no slide, the scrim not dismissing, the sheet not eating its taps, Escape not dismissing, no focus trap, no focus in, no focus back, no line, no rule, no surface — each fails.
- `./gradlew check` and `make check` green on the Mac.
