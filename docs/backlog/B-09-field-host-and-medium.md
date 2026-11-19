---
id: B-09
title: "The field host: one medium, one light and one clock per screen"
status: open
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
