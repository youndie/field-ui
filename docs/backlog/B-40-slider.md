---
id: B-40
title: "Slider, by touch, mouse and keyboard"
status: done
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

## Result (2026-11-20)

- Public `FieldSlider(value, onValueChange, modifier, enabled, valueRange, steps, onValueChangeFinished)` and `FieldRangeSlider(value, onValueChange, …)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSlider.kt`.
- As the medium prototype's `scene` draws it: the line (`l`) from the knob on and the accent (`a`) up to it, 2 dp with radius 1; the halo (`h`, the accent at 30 %) of 30 growing to 40 and the knob of 14 growing to 18 with `grab` tweened over 120 ms (instant under reduced motion); the knob always a source, its reach `1 + 0.5 · grab`. A press moves the knob where it lands and sends the tap from it (`onDown`), a drag sends a wake every 14 dp the knob travels and the release from where it ends (`onMove`, `onUp`). On a 48 dp target; the standard keyboard ring round the knob; disabled, one line and the knob in `color.disabled`, no halo, no light.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the drag waits for the horizontal slop after the press has moved the knob, so a slider in a scrolling column does not steal the scroll; the keyboard moves a knob by 1 % or a step, Page Up and Down by 10 %, Home and End to the ends; a range's line is the line outside its knobs and the accent between them, a press grabs the nearer knob, and the knobs stop at each other; each knob is a focusable node with its own progress semantics and `setProgress`.
- References: rest, hovered, focused, grabbed, disabled, the range and the range grabbed at its right knob, both themes (14), grabbed and focused reached by a real touch and Tab. `FieldSliderTest`: disabled 0 px; a knob at rest 6 px (12 for two), grabbed 32–43 px — the rims of the circles the page traces as polylines (research §1.13); hovered 106 px with the page's cursor. `FieldSliderBehaviourTest`: a press at 60 and a drag to 240 of 300 set 0.8, the held knob 18 in a halo of 40 reaching 1.5, back to 14 and 1 when let go, always emitting; one tap, a wake every 14 dp, one release; under reduced motion the grab is at once and nothing is sent; arrows, Page Down, End and `setProgress` move it, snapped to steps; a range grabs the nearer knob and its knobs stop at each other; a disabled slider does not move and lights nothing.
- A knob focused from the keyboard and then grabbed by a finger loses its ring and draws as the page's grabbed knob.
- Mutants: knobs of 12 and 16, halos of 28 and 36, a grab over 400 ms, a reach of 1.4, a wake every 20 dp, keys of 2 % and pages of 20 %, a range's knobs passing each other either way, a disabled knob emitting or haloed, a ring kept under a grab — each fails.
- `./gradlew check` and `make check` green on the Mac.

