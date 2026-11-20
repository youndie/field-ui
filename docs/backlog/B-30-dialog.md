---
id: B-30
title: "Dialog"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-15]
---

# B-30 — Dialog

The design draws it on `R4-Containment` in the section «Диалог», with the states: rest, focus on a button. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"dialog"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: focus returns to the opener on close.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldDialog(title, confirmLabel, onConfirm, onDismissRequest, modifier, text, dismissLabel, returnFocus)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldDialog.kt`.
- Read from the page and the row: a block 320 wide (the screen less 32 where that is narrower, no less than 280), radius 2, centred over a scrim of 50 % black; the title in 18 / 24 · 500 in the accent 16 dp in with its line 16 from the top; a 2 dp accent line, radius 1, at 48; the text in 14 / 20 in a box of at least 48 from 8 below the line to 14 above the bar; a bar of 48 split in halves, the dismiss button at 400 and the confirm at 500, centred at Chrome's fractional x (D19); dividers of 1 dp across 2 dp in from the sides at the bar's top and between the buttons 46 tall; the keyboard's ring 6 dp inside a button's cell, corner 2; a pressed button a block 4 dp in its cell.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the focus moves into the dialog onto a target that draws nothing, so no ring shows until a key moves it to a button; it stays inside; `returnFocus`, the opener's requester, takes it back when the dialog goes; Escape and a tap on the scrim call `onDismissRequest`, a tap on the dialog does not; the dialog has no entrance motion (it shows while it is composed); its pane title is the title.
- The bottom sheet's scrim ([B-28](B-28-bottom-sheet.md)) took taps through a clickable, which the keyboard could focus too; it now takes taps only, as the dialog's does.
- References: at rest and with the keyboard on the confirm button, over the page's phone, in both themes (4), the focus reached by Tab. `FieldDialogTest`: 0 px. `FieldDialogBehaviourTest`: the buttons act, a tap on the scrim and Escape dismiss and a tap on the dialog does not, the pane title is said; seven Tabs never leave the dialog and the opener has the focus back after Escape; 320 wide, 298 on a screen of 330, 280 on one of 300.
- Mutants: 312 wide, a minimum of 260, the title 4 from the top, the text 12 below the line or 10 above the bar, a split of 48, the ring 4 in, no focus trap, no focus returned, Backspace for Escape, the dialog's taps reaching the scrim, the focus asked for before the target is attached — each fails.
- `./gradlew check` and `make check` green on the Mac.

