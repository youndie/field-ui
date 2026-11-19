---
id: B-22
title: "Progress indicators and the loading indicator"
status: open
priority: P1
size: S
stage: stage-2-components
blocked_by: [B-11]
---

# B-22 — Progress indicators and the loading indicator

The design draws it on `R4-Communication` in the section «Индикаторы прогресса / Индикатор загрузки», with the states: linear and circular, determinate and indeterminate; the breathing dot. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"progress"`, `"loading-indicator"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the fill's head glows; indeterminate gives `medium.pulse`; the dot breathes with its period.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Communication.dc.html`, `reference/design-system/components.json`
