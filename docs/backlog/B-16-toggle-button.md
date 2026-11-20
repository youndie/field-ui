---
id: B-16
title: "Toggle button, with a label and icon-only"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-15]
---

# B-16 — Toggle button, with a label and icon-only

The design draws it on `R4-Actions` in the section «Кнопка-переключатель», with the states: off, on, hover, focus, pressed, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"toggle-button"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: on is a light source with accent fill and edge.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldToggleButton(checked, onCheckedChange, text, modifier, enabled, icon, interactionSource)` and `FieldIconToggleButton(checked, onCheckedChange, icon, contentDescription, modifier, enabled, interactionSource)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldButton.kt`, sharing the button's touch target and layout.
- Read from the page and the row: with a label, a button of 44 whose block is the tonal one while off — its label in `type.label` at weight 400 — and the selected block while on — the accent edge and fill, a light source, the label at 500; with an icon, 44 × 44, no shape at rest while off (the surface under a hovering mouse, the pressed block under a press) and the icon in `color.muted`, the selected block with the icon in the text colour while on; disabled, the disabled block with its content in `color.disabled`; the standard keyboard ring; role Checkbox with its toggleable state.
- References: six states of each in both themes (24), hover, press and focus reached by a real mouse, touch and Tab. `FieldToggleButtonTest`: 0–4 px (the label's or the bell's anti-aliasing), hovered 81–97 px with the page's cursor, disabled 172–684 px (X6); the hovered icon toggle's surface, under the threshold, held to the page's pixel. `FieldToggleButtonBehaviourTest`: both toggle by a click and Space, say their state, light when on, and are 48 tall; the icon toggle has no shape at rest while off.
- Mutants: the label always at 500, a disabled icon toggle without its block, the checked icon muted, no surface on hover, no toggleable semantics, never selected — each fails.
- `./gradlew check` and `make check` green on the Mac.

