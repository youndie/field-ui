---
id: B-18
title: "Split button: action and arrow, menu under it"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-15, B-41]
---

# B-18 — Split button: action and arrow, menu under it

The design draws it on `R4-Actions` in the section «Составная кнопка», with the states: rest, hover on the arrow, focus, pressed, pressed on the arrow, disabled, open. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"split-button"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: two blocks that never merge.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldSplitButton(text, onClick, options, onOptionClick, modifier, enabled)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSplitButton.kt`; `FieldStrings.moreActions` ("More actions") names the arrow; the button's body is now the internal `ButtonImpl`, which takes a label weight (`FieldButton.kt`).
- As the page draws it (components.json `split-button`): an action of 44 at least 116 wide — the tonal block, its label in `type.label` at 400 — and 4 dp after it an arrow of 44 × 44, the tonal block with `expand_more` in the text colour; two blocks that never merge, each on its own 48 dp target (the arrow's reaches 2 dp into the gap, so the button is as wide as the shapes and the gap). Open, the arrow is the selected block and the options stand in a list panel 6 dp under the shapes, at the button's start, their text in `type.body` 16 dp in, separated as the page separates them. Disabled, both blocks are the disabled block.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the menu as wide as the button and at least 200 (the page's 200); options as strings, a pick calling `onOptionClick` and closing it; Escape and a press outside close it, the focus moving in onto a holder with no ring until an arrow key moves it; the arrow's role `DropdownList` with «Expanded» / «Collapsed»; the focused block stands over its neighbour so its ring, 5 dp out, lies over the 4 dp gap and the other's edge, as the page draws the action's.
- References: at rest, the arrow hovered, focused, pressed, disabled, the arrow pressed, open, in both themes (14), reached by a real mouse, touch and Tab. `FieldSplitButtonTest`: 0 px at rest, focused, pressed and with the arrow pressed; hovered 94–100 px, the page's cursor; disabled 484–952 px, the engine's disabled block (X6); open 6–10 px of the panel's corners. `FieldSplitButtonBehaviourTest`: the targets are 48, the shapes 4 apart; the action acts and the options do not call it; the menu opens 6 dp under the shapes at the start, at least 200 wide, and closes on a pick; Tab reaches both blocks, Enter opens the menu, Escape closes it and the arrow keeps the focus; disabled, neither acts and an open menu goes; the arrow's ring lies on the action's edge.
- On the way: the first cut passed the button's weight as `copy(fontWeight = null)`, which dropped every button's label to 400 — `FieldButtonTest` caught it; the label now keeps its own weight unless one is given. The arrow's own lift over the action was redundant (it is placed after it) and went.
- Mutants: an action of 112, a gap of 6, the menu 4 under or 180 wide, no close on disabling, a pick not reported or not closing, the arrow never selected, the label at 500, the action never lowered, the state never «Expanded», the menu at the button's end, Escape doing nothing — each fails.
- `./gradlew check` and `make check` green on the Mac.
