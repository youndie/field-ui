---
id: B-26
title: "List item in a panel, with swipe to reveal and delete"
status: open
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

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`
