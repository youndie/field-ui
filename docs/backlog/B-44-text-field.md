---
id: B-44
title: "Text field with error and success"
status: done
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

## Result (2026-11-20)

- Public `FieldTextField(value, onValueChange, modifier, label, placeholder, helper, status: FieldTextFieldStatus, enabled, singleLine, keyboardOptions, keyboardActions, visualTransformation, interactionSource)` and `FieldTextFieldStatus` (Neutral, Error, Success) in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldTextField.kt`.
- As the medium prototype's `scene` draws the field: the line `add('l', X, fy + 50, PW, 2, 1, { col })` and its ticks `add('l', X, fy + 45, 1.5, 6, 0.5)` at both ends, the colour `mix(mix(edge, err, fe), ok, fo)` with `fe`, `fo` tweened over 160 ms (instant under reduced motion); `validate` sends `medium.jolt` (two waves of λ 20) on an error and `medium.swell` on a success, from the line's middle. Read from the page: the label 12 / 16 · 700 in capitals in `color.muted`, the value in `type.body` 4 dp in on a row of 28 from +20, the placeholder muted, the status icon (`alert` in `color.error`, `check` in `color.success`) 4 dp from the right, the helper 12 / 16 at +56, `color.error` under an error and muted otherwise, the caret in the accent.
- `fieldShape` takes `exactSize` and `shift`: a primitive smaller than a whole pixel or at a fraction (the 1.5 dp ticks, the right one at 298.5) stands where the engine puts it inside a node of whole pixels. This took every state from 10 px to 0.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): focus turns the line to the accent over the same 160 ms, as the page draws a focused field; the label's tracking is the page's 0.06 em, not `type.section`'s 0.08; a field composed with an error or a success sends nothing until its status changes; the whole field takes the pointer and the focus; the error helper is the field's error semantics.
- References: empty, focused, filled, error, success, disabled, hovered in both themes (14), focus reached by Tab and typing. `FieldTextFieldTest`: empty, filled, success and disabled 0 px; the error 2 px (the alert icon); focused 68 px — Compose's caret is the line's 24 dp at the glyph's end where the page's is 22 dp, 2 dp past it, rounded; hovered 81 px with the page's cursor. `FieldTextFieldBehaviourTest`: an error turns the line over 160 ms and sends two waves of λ 20 from (150, 51), a success one swell; a field starting with an error sends nothing, nor anything under reduced motion; a press on the label focuses it, focused the line is the accent, it types, and the error helper is said; a disabled field is not enabled, its line `color.disabled`, with two ticks.
- Mutants: the value at 18, the line at 48, ticks 2 wide, 5 tall or at 44, the inset 2, the helper at 58, the label's tracking 0.08, a turn of 1 ms, a swell for an error, the waves from the field's top, no error semantics, the placeholder over a value — each fails. Dropping the guard that sends nothing for the first status survives: in the first frame the field has no place yet, so nothing is sent either way; the guard stays, as the intent.
- `./gradlew check` and `make check` green on the Mac.

