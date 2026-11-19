---
id: B-20
title: "Extended FAB and the FAB menu"
status: open
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-19]
---

# B-20 — Extended FAB and the FAB menu

The design draws it on `R4-Actions` in the section «Расширенный FAB / Меню FAB», with the states: rest, hover, focus, pressed, disabled, collapsing on scroll; menu closed, open, an action pressed. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"extended-fab"`, `"fab-menu"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the capsule collapses into the circle on scroll.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`
