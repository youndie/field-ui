---
id: B-05
title: "The frame's cost: the breathing light and a wave, on the desktop JVM and on a Pixel 6a"
status: open
priority: P0
size: M
stage: stage-0-risks
blocked_by: [B-03]
---

# B-05 — The frame's cost: the breathing light and a wave, on the desktop JVM and on a Pixel 6a

The light breathes while any source is on screen (research D10): a screen with a selected tab is never idle. The engine redraws at 20 fps when only breathing, at display rate during a wave.

- **The decision and its reason.** Before the components: a bench screen with the settings scene of `R5-Medium` (a segmented bar, two switches, a slider, a panel, a navigation bar — five sources), the port of [B-03](B-03-engine-port.md) and a first draw (polylines, the light buffer as an `ImageBitmap` scaled with `FilterQuality.Low`, clips). Measure the main thread's work and missed vsyncs (`FrameMetrics` on Android, a control whose known cost sits inside the same nesting) idle-breathing and under a tap, a drag (wake) and a swell, on the JVM and on the owner's Pixel 6a. Thresholds before the first number: p95 of the frame's work under 8 ms on the phone during a wave, under 2 ms a frame while breathing.
- Rejected: building components first and measuring at the end; mutant-ui spent 26 items re-architecting a body after the fact.
- Outs, in order, if red: the cloud mask baked once as a seamless tile and translated; the light grid coarser; the breathing timer slower; a runtime shader where the platform has one.

- AC: logs and a table in `logs/b-05/` and research, each threshold green or red with the control's reading; the draw chosen for [B-11](B-11-light.md) named.
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html`, `reference/design-system/tokens.json` (`light.breath`)
