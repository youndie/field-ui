---
id: B-37
title: "Checkbox (three states) and radio button"
status: done
priority: P1
size: S
stage: stage-2-components
blocked_by: [B-11, B-13]
---

# B-37 — Checkbox (three states) and radio button

The design draws it on `R4-Selection` in the section «Чекбокс и радио», with the states: unchecked, checked, indeterminate; selected; hover, focus, pressed, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"checkbox-radio"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: selected is a light source with accent fill and edge.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Selection.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldCheckbox(checked, onCheckedChange, modifier, enabled, interactionSource)`, `FieldTriStateCheckbox(state: ToggleableState, onClick, …)` and `FieldRadio(selected, onClick, …)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldCheckbox.kt`.
- Read from the page and the row: a form of 20 on a 48 dp target, radius 2 or a circle; empty, the line around the ground (the engine's `o`); selected, the accent edge and fill of a selected block, a light source; the check (`check`, 24) in the text colour, the dash 10 × 1.5 in the text colour, the dot of 9 in the accent; pressed, the form squashed by `field.press` while its mark stays; the standard keyboard ring (corner 6, or 14 round the radio); disabled, the disabled block with the mark in `color.disabled`.
- Chosen here (research D14): no motion of the mark — it is there or not, as the page draws only the states; a control without `onClick` is shown, not clickable.
- References: six states of each and the partly selected checkbox, in both themes (26), the pressed and focused states reached by a real touch and Tab. `FieldCheckboxTest`: the checkbox 0–7 px (the strokes' anti-aliasing), hovered with the page's cursor 85 px, disabled 74–140 px (X6); every radio 17–124 px at the anti-aliased rims of its circle and dot, which the page traces as polylines on a 0.25 dp lattice (research §1.13). `FieldCheckboxBehaviourTest`: a click and Space toggle the checkbox, which says its state and is 48 × 48; a radio selects, a disabled one does not, one without `onClick` has no click action; selected lights, empty is `o`, a press squashes the form, disabled is `x` and lights nothing.
- Mutants: a form of 22, a radius of 4, a dot of 8, the dash 12 wide or 2 tall, the mark always in the text colour, the dot not dimmed, no toggleable or selected semantics, the empty form on the surface, the selected form unlit — each fails.
- `./gradlew check` and `make check` green on the Mac.

