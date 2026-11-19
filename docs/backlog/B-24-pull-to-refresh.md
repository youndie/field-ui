---
id: B-24
title: "Pull to refresh, by touch and by mouse"
status: open
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-22, B-52]
---

# B-24 — Pull to refresh, by touch and by mouse

The design draws it on `R4-Communication` in the section «Обновление потягиванием», with the states: pulling, armed, refreshing. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"pull-to-refresh"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the arc of `R5-Medium` (`arc`); the threshold is chosen here on a phone and recorded in this item (research D14) and the gesture works with a mouse drag (plakat-ui B-73).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Communication.dc.html`, `reference/design-system/components.json`
