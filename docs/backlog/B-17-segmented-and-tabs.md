---
id: B-17
title: "Button group, segmented control and tabs: one component with a travelling bar"
status: open
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-11, B-12, B-14]
---

# B-17 — Button group, segmented control and tabs: one component with a travelling bar

The design draws it on `R4-Actions` in the section «Группа кнопок / Сегментированный переключатель», with the states: rest, pressed with neighbours lit, hover, focus, the selection moving, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"button-group"`, `"tabs"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the 7 dp bar travels along the 2 dp line over `field.morph` (`R5-Medium`, `seg`); tabs are «тот же компонент».
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- The sheets trace the selected bar and its line as one contour with a fillet of about 1 dp (research §1.13); the kit overlaps them as the engine does, and the fillet is a known difference in this component's parity.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`
