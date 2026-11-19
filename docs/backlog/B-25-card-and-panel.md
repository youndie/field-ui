---
id: B-25
title: "Card and list panel: one panel when adjacent, the neck when torn apart"
status: open
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-11, B-12]
---

# B-25 — Card and list panel: one panel when adjacent, the neck when torn apart

The design draws it on `R4-Containment` in the section «Карточка», with the states: rest, hover, selected lighting its neighbours, adjacent as one panel, tearing with the neck, separated by `card.gap`, dragged, focus, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"card"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: split and merge with the neck (`R5-Swipe`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- The sheets trace the merge states as single contours with necks (research §1.13: the Principles page's «Отрыв» and «Перетяжка», the component page's tearing card and joined pair); those paths are this component's geometry goldens beside the swipe prototype's numbers.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`
