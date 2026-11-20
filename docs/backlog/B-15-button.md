---
id: B-15
title: "Button: filled, tonal, outlined, text and icon, with loading"
status: done
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-11, B-13, B-14]
---

# B-15 — Button: filled, tonal, outlined, text and icon, with loading

The design draws it on `R4-Actions` in the section «Кнопки», with the states: rest, hover, focus, pressed, disabled, loading in each of five variants. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"button"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: loading is a light source that breathes and sends `medium.pulse` every 1.2 s, then `medium.swell` on success (`R5-Medium`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldButton(text, onClick, modifier, style, enabled, loading, progress, icon, interactionSource)` with `FieldButtonStyle` (`Filled`, `Tonal`, `Outlined`, `Text`) and `FieldIconButton(icon, contentDescription, onClick, modifier, enabled, loading, interactionSource)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldButton.kt`.
- Numbers chosen here and why (research D14): an icon before the label 8 dp from it (the extended FAB's gap in components.json); hover shows the surface on the text and icon buttons only (the page, research D18); loading's bar, when `progress` is given, 2 dp tall, 10 dp in from the sides, 5 dp above the bottom (measured on the page); a swell when loading ends, as the prototype's success.
- The control contract is split into `fieldClickable` (the touch target) and `fieldControlShape` (the drawn 44 dp shape); `TouchTarget` makes the target 48 dp and passes a caller's width to the shape.
- References: the Actions page's Buttons, five styles × four states × two themes (`FieldButton_*`, 40). `FieldButtonTest`: the icon button 0 px in every state; the others 55–70 px, all a few glyphs of the centred label (Chrome's fractional x against Compose's whole pixel), the disabled ones 382–696 px (X6 and the disabled label); each held at its measured size ±3.
- `FieldButtonBehaviourTest` (5): 48 dp target around 44, 88 wide at least; a long label ellipsized inside its parent; loading breathes to 2 dp at 0.6 s, pulses at 0 and 1.2 s, lights, and swells when it ends; no breath and no pulse under reduced motion; each style's primitive kind.
- Mutants: the filled label in the text colour, the text button's pressed block, the breath's rate, no swell, a 44 dp target, the outlined button on the surface (caught by the kind test after the parity threshold missed it) — each fails.
- `./gradlew check` and `make check` green on the Mac.
