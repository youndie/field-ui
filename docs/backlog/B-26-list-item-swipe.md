---
id: B-26
title: "List item in a panel, with swipe to reveal and delete"
status: done
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-25]
---

# B-26 — List item in a panel, with swipe to reveal and delete

The design draws it on `R4-Containment` in the section «Список и элемент списка со свайпом», with the states: rest, swiping with the action under it, hover, pressed, selected, focus inside the panel, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"list-item"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the gap grows to `card.gap` over 36 dp of drag, delete past 110 dp; `medium.wake` every 14 dp (`R5-Swipe`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- On the desktop list (D2) the selected row is traced fused with the detail panel beside it (research §1.13): a container merge across the split view, built here or recorded as a departure.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldList(items, key, modifier, rowHeight = 56.dp, selected, enabled, onClick, onDelete, row)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldList.kt`; `FieldStrings.delete` ("Delete"). The list and B-25's `FieldCardPanel` now share one internal `SwipePanel` (`FieldPanel.kt`): rows laid out by the engine's `swipeList`, the gesture of the swipe prototype (a tap where it goes down, a wake every 14 dp, a release where it lifts), a row let go past 110 dp flying to 440 dp over `field.split` and its spacer closing over `field.merge` (the prototype's `rel` and `gone`), a new key growing in over `field.merge` with its content fading in over the last 30 % (`born`, `(vis − 0.7) / 0.3`), the trash in `color.error` fading in from 40 dp over 24 under the first dragged row, 48 dp in from the right or 12 from the left (the prototype's `trash`).
- Read from the page and the row: rows of 56 (48 dense), the divider 2 dp in, content 16 dp in and centred, `type.body`; hovered, a 6 % overlay of the page's `--press` over the row's surface (white in the dark theme, black in the light); pressed, the row squashed by `field.press` into an accent block; selected, an accent block of the row's size; both standing over their slot and the dividers; the keyboard's ring inside the row, its stroke 5 dp in, corner 2; a disabled row keeps the panel's surface and only its text dims.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): `onDelete` is called only after the row has flown off and its place closed, and an item the app keeps grows back in; Delete, Backspace and the screen reader's custom action delete a focused row as a swipe left would; rows drag only when they can be deleted; rows with `onClick` or `onDelete` are at least `touch.min` tall; a selected or pressed row stands over its slot in the card panel too (B-25's joined selected row changed with it).
- The desktop list's selected row fused with the detail panel beside it (D2, research §1.13) is recorded as a departure, not built: it is a merge across two containers a screen composes, and the kit's list knows no detail panel; the desktop list screen ([B-47](B-47-demo-screens-and-sample.md)) sets them side by side, and the departure is queued for the owner.
- `SwipeRow.pressed` added (`p` on the row's prim); the swipe prototype's goldens are unchanged.
- References: seven states of R4-Containment in both themes (14). `FieldListTest`: every cell 8–16 px (the joined rows' radius-2 corners at the panel's sides, which the page's one traced panel does not have); hover adds the page's cursor (97–131 px); the swipe 8247–8264 px, where the engine opens a row dragged 64 dp by the whole `card.gap` and sets its trash 48 dp in, the page 6 dp and 14 (D4). The real list hovered by the mouse and focused by Tab draws the same pixels as the fixtures.
- `FieldListBehaviourTest`: past 110 dp a row flies off and is deleted after 440–520 ms with the rest grown together; short of it, it grows back and nothing is deleted; under reduced motion at once; an item kept grows back; Delete and the custom action (named by `FieldStrings`) delete; an item added grows in over `field.merge`; a pressed row is a squashed block with its own edges over its slot; a disabled row is neither clicked nor dragged and keeps the surface; rows of 40 are 48.
- Mutants: deletion at 130 dp, the trash 40 dp in or from 50 dp, the ring 4 dp in, a flight without `field.split`, the app never told, Delete ignored, the tint always or never, a pressed row not standing, the dividers over a standing row, a disabled row as the disabled block, no touch target for rows that only delete, a kept row not growing back — each fails. Starting the regrowth at `null` instead of 0 is equivalent (the growth writes it on its first frame).
- `./gradlew check` and `make check` green on the Mac.

