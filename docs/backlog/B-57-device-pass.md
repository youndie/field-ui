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

## Protocol of the frame measurement (written 2026-11-22, before the first number)

- **Stand.** Pixel 6a over USB, the release build with R8 (`bench-android`, debug-signed), `cmd package compile -m speed-profile`, the window asking for 60 Hz. `scripts/device-bench.sh install`, then `run logs/b-57/<date> 5 10`.
- **Scenes**, each 10 s after a second of settling, 5 rounds, the order rotated by one each round: `Blank` (a host, nothing on it — the floor); `Breathe` (the prototype's settings scene on real components: segmented bar, two switches, slider, panel, navigation bar; five sources, idle); `Tap` (a press and its release on the segmented bar's selected item every 400 ms, released after 120); `Wake` (a finger dragging the slider back and forth at 700 dp/s); `Swell` (the medium's success event every 700 ms); `Control` (`Tap` plus a busy wait of 5.000 ms drawn in a layer nested in a layer); `KitIdle` (the sample's Selection page); `KitScroll` (the same page scrolled by a finger at 1200 dp/s, back and forth). Touches are `MotionEvent`s dispatched to the window's root view, the platform's input path.
- **Readings**, from `FrameMetrics` per frame: the main thread's work = animation + layout + draw; the render thread's = sync + command issue + swap; the GPU's; and missed vsyncs (two consecutive frames more than 1.5 periods apart) in scenes that animate every frame.
- **Thresholds.** Main thread p95 under 4 ms while breathing (`Breathe`, `KitIdle`: a quarter of the 16.7 ms budget, as B-05's quarter on the JVM) and under 8 ms under a wave or a scroll (`Tap`, `Wake`, `Swell`, `KitScroll`: half, the other half the render thread's); render thread p95 under 8 ms everywhere; missed vsyncs under 1 % of frames in `Tap`, `Wake`, `Swell`, `KitScroll`. GPU time is reported and judged only if its p95 passes 16.7 ms.
- **The control.** `Control` against `Tap`: the main thread's p50 must rise by 4.5–6 ms, or the harness does not see what it claims to, and no verdict is read off it.
