---
id: B-40
title: "Slider, by touch, mouse and keyboard"
status: open
priority: P1
size: S
stage: stage-2-components
blocked_by: [B-11]
---

# B-40 — Slider, by touch, mouse and keyboard

The design draws it on `R4-Selection` in the section «Слайдер», with the states: rest, grabbed, focus, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"slider"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: grabbed: the knob grows over 120 ms, its light reaches 50 % further, `medium.wake` every 14 dp (`R5-Medium`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- The sheets trace the line and the 14 dp knob as one contour (research §1.13); the kit draws the knob on the line as the engine does, and the join is a known difference in this component's parity.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Selection.dc.html`, `reference/design-system/components.json`
