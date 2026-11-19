---
id: B-05
title: "The frame's cost on the desktop JVM: the breathing light and a wave, with a control"
status: done
priority: P0
size: M
stage: stage-0-risks
blocked_by: [B-03]
---

# B-05 — The frame's cost on the desktop JVM: the breathing light and a wave, with a control

The light breathes while any source is on screen (research D10): a screen with a selected tab is never idle. The engine redraws at 20 fps when only breathing, at display rate during a wave. Devices are measured at the end, by the owner's choice (research D16, [B-57](B-57-device-pass.md)); this item decides the architecture on the desktop JVM.

- **The decision and its reason.** Before the components: a bench screen with the settings scene of `R5-Medium` (a segmented bar, two switches, a slider, a panel, a navigation bar — five sources), the port of [B-03](B-03-engine-port.md) and a first draw (polylines, the light buffer as an `ImageBitmap` scaled with `FilterQuality.Low`, clips). Measure the main thread's work per frame idle-breathing and under a tap, a drag (wake) and a swell, in a real window on the Mac, with a control of known cost inside the same nesting that the reading must see. Thresholds before the first number: p95 of the work under 2 ms a frame during a wave and under 0.5 ms while breathing — a quarter of a phone's budget, since the phone is not measured until [B-57](B-57-device-pass.md).
- Rejected: building components first and measuring at the end; mutant-ui spent 26 items re-architecting a body after the fact. Rejected: waiting for the phone; the owner's participation is at the end.
- Outs, in order, if red: the cloud mask baked once as a seamless tile and translated; the light grid coarser; the breathing timer slower; a runtime shader where the platform has one.

- AC: logs and a table in `logs/b-05/` and research, each threshold green or red with the control's reading; the draw chosen for [B-11](B-11-light.md) named; the bench kept runnable for [B-57](B-57-device-pass.md).
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html`, `reference/design-system/tokens.json` (`light.breath`)

## Result (2026-11-20)

- `FrameBench` (`./gradlew :field-core:frameBench`, not in `check`): the prototype's scene drawn by a first port of `paint`/`layer` (`draw/FieldPainter.kt`, with `rgbaImage` per platform for the light's images), headless with a simulated 60 Hz clock. Headless because a real window on this Mac was throttled to a frame every 310 ms and read a 1 ms control as 5.7 ms (`logs/b-05/2026-11-19-window-run.log`); headless, the control reads 0.88–0.94 ms.
- Verdicts (`logs/b-05/2026-11-20-desktop.log`): worst wave p95 1.90 ms against 2 — **green**; breathing with the whole scene recorded 0.60 ms against 0.5 — **red**; breathing with the light as a layer of its own 0.45 ms — **green**. The draw chosen for [B-11](B-11-light.md): the light in its own layer (research D17).
- Taken on the way, each holding every golden exact on three targets: the medium bounded per impulse (1.42 → 1.05 ms under a tap), the noise's lattice hashed once a frame (light 0.44 → 0.14 ms), still contours keeping their paths.
- Not taken: the outs that change the look. Not measured: a phone ([B-57](B-57-device-pass.md)); a GPU render thread (the CPU raster, 8–12 ms, is reported only).
- Findings in research §1.12 and D17. `./gradlew check` and `make check` green on the Mac.
