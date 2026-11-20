---
id: B-46
title: "Scrollbar, desktop"
status: done
priority: P3
size: XS
stage: stage-2-components
blocked_by: [B-11]
---

# B-46 — Scrollbar, desktop

The design draws it on `R4-Navigation` in the section «Полоса прокрутки», with the states: rest, hover, grabbed. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"scrollbar"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: widens on hover, accent and light when grabbed (`R4-Navigation`, «Полоса прокрутки»).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Navigation.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldVerticalScrollbar(state: ScrollState, modifier)` and `FieldVerticalScrollbar(state: LazyListState, modifier)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldScrollbar.kt`, common to every target (Compose's own scrollbar is desktop's only).
- As the page draws it (components.json `scrollbar`, R4-Navigation «Полоса прокрутки»): the thumb 4 dp of the line at rest, 8 under a mouse, 8 of the accent and a light source when grabbed, rounded at its ends by half its width.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): vertical only; the bar 8 dp wide and as tall as it is given, the thumb at its start (it grows towards the end, as the page's do); as long as the share that shows and at least 24 dp; a lazy list's length estimated from the items that show; a drag on the bar moves the thumb, a press beside the thumb scrolls a page towards it; the width switches at once; nothing shows while the content fits.
- References: the page's three thumbs in a row, in both themes (2). `FieldScrollbarTest`: 93 px, the page's cursor beside the hovered thumb. `FieldScrollbarBehaviourTest`: 200 of 1000 is a thumb of 40 at the top, half-way it stands at 80; 4 wide at rest, 8 under a mouse; a drag scrolls and is the accent while grabbed, the line again let go; a press beside the thumb pages down and back; nothing while the content fits; a lazy column's thumb follows its items, an item's own offset included, at least 24; grabbed, the thumb emits.
- Mutants: a rest of 3, a width of 6, a least of 16, an item's offset left out, never fitting, half the length, the place over the content not the room, presses not paging, never grabbed or never let go, no widening under a mouse, no accent, no light, a drag measured against the track not the room — each fails.
- `./gradlew check` and `make check` green on the Mac.
