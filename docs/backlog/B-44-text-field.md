---
id: B-44
title: "Text field with error and success"
status: open
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-09, B-14]
---

# B-44 — Text field with error and success

The design draws it on `R4-TextInputs` in the section «Текстовое поле», with the states: empty, focused, filled, error, success, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"text-field"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: error gives `medium.jolt`, success `medium.swell` (`R5-Medium`, `validate`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- The sheets trace a focused field's line and its end ticks as one contour (research §1.13): the ticks are not drawn by the prototypes, so their geometry is read from the sheets' paths.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-TextInputs.dc.html`, `reference/design-system/components.json`
