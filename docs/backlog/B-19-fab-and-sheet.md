---
id: B-19
title: "FAB and its expansion into a sheet"
status: open
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-12, B-13]
---

# B-19 — FAB and its expansion into a sheet

The design draws it on `R4-Actions` in the section «FAB и раскрытие в лист», with the states: rest, hover, pressed, expanding 33 % and 66 %, sheet, focus, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"fab"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: size and radius over `field.morph`, fill from accent to surface over the last 40 % (`R5-Fab`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`
