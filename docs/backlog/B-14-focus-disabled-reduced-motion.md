---
id: B-14
title: "Focus ring, disabled, hover and reduced motion as one modifier contract"
status: done
priority: P1
size: S
stage: stage-1-materials
blocked_by: [B-10]
---

# B-14 — Focus ring, disabled, hover and reduced motion as one modifier contract

The focus ring sits 3 dp outside the contour, 2 dp wide, static, and does not read the medium (`focus.offset`, `focus.width`); disabled lowers contrast and never emits light (principles page).

- **The decision and its reason.** One modifier contract every component uses: keyboard focus draws the ring (light theme in accent, dark in text colour), disabled swaps to the `x` kind and stops emission, hover (desktop) is designed here and its numbers recorded (research D14), reduced motion follows D6.
- Rejected: per-component focus drawing; plakat-ui's QA pass found five controls with none.

- AC: Tab reaches every interactive component and shows the ring at 3 dp; a disabled source does not light its neighbours; reduced motion is honoured by every part of [B-09](B-09-field-host-and-medium.md)–[B-12](B-12-morph-split-merge.md).
- Anchors: `reference/design-system/canvas/R2-Principles.dc.html`, `reference/design-system/tokens.json` (`field`, `reducedMotion`)

## Result (2026-11-20)

- `Modifier.fieldControl(onClick, enabled, role, interactionSource, kind, radius, selected, emission, color, edgeColor)` and `Modifier.fieldFocusRing` (internal, `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldControl.kt`): the press tweened 70 ms with the engine's smoothstep (instant under reduced motion), tap and release sent to the host where the press lands and lifts, disabled drawn as the disabled kind with no light, events, focus or click, the ring for keyboard focus only, the hand on hover (research D18, D14).
- Found on the way, fixed in the host: while the light breathed, the clock slept 50 ms without listening, so a tap waited for the next breath; the breath's wait now wakes on an impulse. `withTimeoutOrNull` would have run on real time under the test clock; a child `delay` keeps it virtual.
- `FieldControlTest` (6): Tab reaches the enabled controls and the ring's pixels stand 3 dp out, 2 dp wide; a disabled control is skipped and lights nothing even with an emission; a press sends a tap at its point and a release; the press eases over 70 ms and is instant under reduced motion; a click leaves no ring; under reduced motion nothing reaches the medium.
- Mutants: the ring without its offset, the ring on a click, a disabled control's emission kept, no tap sent, the breath's wait deaf to impulses — each fails a named test.
- `./gradlew check` and `make check` green on the Mac.
