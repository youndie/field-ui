---
id: B-43
title: "Time picker"
status: done
priority: P3
size: M
stage: stage-2-components
blocked_by: [B-11]
---

# B-43 — Time picker

The design draws it on `R4-Selection` in the section «Выбор времени», with the states: drums at rest and scrolling. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"time-picker"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: `medium.wake` while a drum scrolls.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Selection.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldTimePicker(hour, minute, onTimeChange, onConfirm, onDismiss, modifier)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldTimePicker.kt`; `FieldStrings.selectTime`, `hours`, `minutes`.
- As the page draws it (components.json `time-picker`, R4-Selection «Выбор времени»): the block 328 × 288; the title 16 in, 14 down; the hours drum 70 in and the minutes 178, each 80 × 160 from 58 down, the value in 40 / 48 · 300 centred 80 down and its neighbours in 22 / 28 · 300 muted 60 above and below, clipped to the drum; two accent lines of 2 dp 48 and 110 down that stay while the values move; the colon in 36 / 48 · 300; the bar of 44 at 244, as the date picker's.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): 24 hours; a drag turns a drum a value every 60 dp, leaving the medium's wake every 14 dp, and lets it settle over `field.merge` (at once under reduced motion); the wheel and the arrow keys turn it by one, Up to the value above; the values wrap; a drum's ring 6 dp round it, for the keyboard only — a drag does not focus it; each drum named `hours` / `minutes` with its value as its state.
- References: at rest, the hours mid-scroll (14 dp down, the page's), the minutes focused, in both themes (6), the focus by Tab. `FieldTimePickerTest`: 2–7 px, the glyphs. `FieldTimePickerBehaviourTest`: 328 × 288, the hours drum 70 in, 80 × 160; a drag up turns to the next value, a single move down past two half-steps turns two back; the wheel and the keys turn by one and wrap, a wrapped neighbour shows 23 above 0; a drag wakes the medium every 14 dp and the drum settles with its value between the lines.
- On the way: a long move turned only one value — each turn read the drum's value before the caller's new one came back; the turns are now counted in the move and sent at once.
- Mutants: every geometric constant, the step of 56, a wake every 20 dp, no turns down or up, Up turning down, the wheel reversed, no settle, the ring always or never, the value small, no wake, unwrapped neighbours — each fails; the neighbours' box of 40 was equivalent (the text centres alike) and went.
- `./gradlew check` and `make check` green on the Mac.
