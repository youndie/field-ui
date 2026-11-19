---
id: B-34
title: "Bottom app bar and the floating toolbar"
status: open
priority: P3
size: S
stage: stage-2-components
blocked_by: [B-15, B-19]
---

# B-34 — Bottom app bar and the floating toolbar

The design draws it on `R4-Navigation` in the section «Нижняя панель приложения / Плавающая панель инструментов», with the states: horizontal and vertical toolbar. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"bottom-app-bar"`, `"toolbar"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: —.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Navigation.dc.html`, `reference/design-system/components.json`
