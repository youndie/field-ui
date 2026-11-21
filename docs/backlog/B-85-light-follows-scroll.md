---
id: B-85
title: "The light follows its sources on a scroll"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-85 — The light follows its sources on a scroll

Seen in the browser (2026-11-21) and by the owner on the JVM: after a scroll, glows stayed where lit controls had been for a second or more, then caught up.

- **The causes.** (1) A shape told the host its place through state written at placement and read at the next composition: during a wheel scroll a source's prim lagged its node by one to two frames (16–29 dp), and the light, filled at the next tick, by one more. At 60 fps that is 50 ms; in the browser, where the sample's frames are slow, it reached a second. (2) A source that only moved did not wake the field's clock: with the breathing off, the light stayed where the source had been until something else woke it.
- **The decision.** A shape hands the host its prim at placement, in the same layout; the state path stays for composition. A source that moves or resizes wakes the clock, so the light is filled on the next frame, breathing or not.

- AC: `LightFollowsScrollTest`: a nested source's prim keeps to its node on every frame of a wheel scroll; after a scroll the light stands at the source's new place and has left the old, with the breathing on and off. Mutants: the update at placement removed, and the wake on a move removed, each fail a case by name.
- Two tests had leaned on the lag: the bottom sheet's growth sampled «early» at 100 ms, which with the host a frame or two behind read as near the source (now 48 ms); the indeterminate bar read a segment at the period's start that is not on the track (now at mid-period), and its first pulse lands a frame later at start (48 ms rather than 32).
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/host/FieldHostState.kt`
