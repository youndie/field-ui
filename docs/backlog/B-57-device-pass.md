---
id: B-57
title: "Device pass: Android, iOS and a phone's browser — frame cost, insets, real widths, gestures"
status: open
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-53]
---

# B-57 — Device pass: Android, iOS and a phone's browser — frame cost, insets, real widths, gestures

Every item before this one is verified on the desktop JVM on the Mac. The owner chose to test on devices once the kit is built (research D16), so what only a device shows is found here at once: plakat-ui's first phone run found a crash at the real width, content under the system bars and a canvas call missing on Android's hardware canvas.

- **The decision and its reason.** With the owner's devices connected: the sample on a Pixel 6a (a thin Android host), on an iPhone or the iOS simulator, and the wasm site in a phone's browser. Measure [B-05](B-05-frame-cost.md)'s bench on the phone (the JVM margins are thin: 0.45 against 0.5 breathing, 1.9 against 2 under a wave; a CPU raster of the frame took 8–12 ms, so the render thread is measured too) with `FrameMetrics` (animation + layout + draw) and a control placed inside the same nesting; walk every section at the phone's real width with its insets; every gesture by touch. Each finding becomes an item fixed before [B-58](B-58-owner-review-round.md).
- Rejected: an emulator's numbers as the phone's.

- AC: a table of frame work per scene on each device with the control's reading; every section photographed at the device's width in both themes; findings filed and fixed or queued for the owner.
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html`, `docs/research/research-architecture.md`
- Try pull to refresh's threshold (56 dp of pull at half the travel, [B-24](B-24-pull-to-refresh.md)) by finger on a phone.
- Try the carousel's keylines (200 / 120 / 80 / 56, [B-27](B-27-carousel.md)) and its settling by finger on a phone.
