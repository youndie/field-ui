---
id: B-39
title: "Switch"
status: done
priority: P1
size: S
stage: stage-2-components
blocked_by: [B-11]
---

# B-39 — Switch

The design draws it on `R4-Selection` in the section «Переключатель», with the states: off, on, hover, focus, pressed, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"switch"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the knob travels 160 ms and lights when on (`R5-Medium`, `sw`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Selection.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldSwitch(checked, onCheckedChange, modifier, enabled, interactionSource)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSwitch.kt`.
- As the medium prototype's `scene` draws `sw`: the track a block of 44 × 22 (`add('n', tx0, ty, 44, 22, 2)`), the block an accent shape of 22 at `tx0 + 22 · on` with its colour `mix(edge, accent, on)`, its emission `on` and its press `held` — `on` tweened over 160 ms with the smoothstep (instant under reduced motion, `tw` without `keep`). On a 48 dp target, the standard keyboard ring round the track (corner 6), disabled the track the disabled block and the block in `color.disabled`, emitting nothing.
- References: off, on, hovered, focused, pressed, disabled in both themes (12), pressed and focused reached by a real touch and Tab. `FieldSwitchTest`: off and pressed 0 px, on and focused 1 px, hovered with the page's cursor 84–85 px, disabled 63–124 px (X6). `FieldSwitchBehaviourTest`: the block travels 22 dp over 160 ms, mid-way at 80 ms, its emission rising from 0 to 1 with it, and is there at once under reduced motion; a click and Space toggle it, role Switch, its state said, 48 tall; a press squashes the block; disabled, it is not enabled, the block emits nothing and the track is `x`.
- Mutants: a track of 46, a block of 20, a travel of 1 ms, the tween kept under reduced motion, the block always a source, always accent-coloured, the disabled block in the line, no ring, the state unsaid, a disabled track as a block — each fails.
- `./gradlew check` and `make check` green on the Mac.

