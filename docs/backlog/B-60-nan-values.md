---
id: B-60
title: "Progress and sliders throw on NaN"
status: done
priority: P2
size: XS
stage: stage-4-hardening
blocked_by: [B-53]
---

# B-60 — Progress and sliders throw on NaN

The QA pass ([B-53](B-53-qa-pass-and-real-window.md)) found four components throwing when an app hands them a
computed NaN: `current must not be NaN`, from the animation each runs towards its value.

| Finding | Component |
|---|---|
| F04 | `FieldLinearProgress(Float.NaN)` |
| F05 | `FieldCircularProgress(Float.NaN)` |
| F06 | `FieldSlider(Float.NaN, …)` |
| F07 | `FieldRangeSlider(Float.NaN..x, …)` |

- **The decision and its reason.** A NaN value draws as the range's start — a progress at 0, a slider's knob at its
  start — and no animation is fed a NaN; the app's value is not corrected back to it (designed here, research D14).
- Rejected: treating NaN as indeterminate — a determinate progress turning indeterminate on a bad value hides it.

- AC: `ComputedValuesTest` loses these four lines and stays green; a killed mutant each.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldProgress.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSlider.kt`, `field-core/src/desktopTest/kotlin/io/github/youndie/field/qa/ComputedValuesTest.kt`

## Result (2026-11-20)

- `Float.fraction()` (`FieldProgress.kt`): a value as a share of 0…1, clamped, a NaN read as 0 — the range's start. The linear and the circular progress draw and announce through it; the slider and the range slider place their knobs through it, the range's end never before its start.
- `NanValuesTest`: `FieldLinearProgress(NaN)` and `FieldCircularProgress(NaN)` announce 0 of 0…1, `FieldSlider(NaN)` composes. `ComputedValuesTest`'s four pinned lines are gone; it now finds nothing.
- Mutant: NaN passed through `fraction()` — fails.
- `./gradlew check` and `make check` green on the Mac.
