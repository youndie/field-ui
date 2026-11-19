---
id: B-09
title: "The field host: one medium, one light and one clock per screen"
status: done
priority: P0
size: M
stage: stage-1-materials
blocked_by: [B-03, B-05, B-08]
---

# B-09 — The field host: one medium, one light and one clock per screen

A wave from a pressed button moves the contours of its neighbours and lights them (research §1.3, D5): the medium is the screen's.

- **The decision and its reason.** `FieldHost` at a screen's root owns the clock (frames while impulses live, the breathing cadence otherwise, nothing when neither), the impulse list (16 at most, as the engine), the medium grid and the light buffer over its own bounds. Components register primitives in the host's coordinates through a modifier and emit impulses (tap, release, wake, pulse, jolt, swell) through it; they read offsets and light back at draw. Outside a host a component draws still.
- The host draws the still scene and the light in separate layers, so a breathing frame re-records the light alone (research D17, §1.12).
- Rejected: a medium per component (no wave crosses to a neighbour); a global singleton (two windows share waves).
- Not covered: how a primitive is drawn ([B-10](B-10-contour.md)), the light's draw ([B-11](B-11-light.md)).

- AC: two buttons in a host: a tap on one moves the other's contour at the engine's time within the goldens' tolerance; with reduced motion no impulse is created; an idle host with no source schedules no frame; a host with one source frames at the breathing cadence.
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html` (`wave`, `fillGrid`, `frame`)

## Result (2026-11-20)

- Public `FieldHost(modifier, content)`; internal `FieldHostState` (medium and light over the host's bounds, a registry of `FieldPrim`s in host dp through `register()`/`positionOf`, `emit(FieldEvent, x, y)` for the six events with the tokens' parameters, `waveFrame` and `lightFrame` for the draws to read) and `LocalFieldHost`.
- `FieldHostTest` (5): a tap on one block moves its neighbour's contour exactly as a standalone engine medium with the same impulse does, and visibly; no impulse under reduced motion; an idle host without a source ticks nothing in a second; one source breathes at 15–21 ticks a second with the breathing clock running; a wave ticks every frame and the host sleeps once it dies.
- Mutants: a wave at the breathing cadence (two tests fail), an impulse sent under reduced motion (fails once a second, redundant guard in the tick was removed so the rule lives in one place), a stopped breathing clock (fails).
- Not built here: drawing ([B-10](B-10-contour.md), [B-11](B-11-light.md)), which reads `waveFrame` and `lightFrame` in separate layers (research D17).
- `./gradlew check` and `make check` green on the Mac.
