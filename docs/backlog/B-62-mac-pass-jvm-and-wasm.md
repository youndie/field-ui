---
id: B-62
title: "The Mac pass: the desktop JVM and the wasm sample at a phone's width — frame cost, layout, touch"
status: done
priority: P1
size: M
stage: stage-4-hardening
blocked_by: [B-53]
---

# B-62 — The Mac pass: the desktop JVM and the wasm sample at a phone's width — frame cost, layout, touch

The owner asked for the runs [B-57](B-57-device-pass.md) would do, on the Mac, before any device: the desktop JVM and
the wasm sample in Chrome. What a phone alone shows stays in B-57; this item finds what the Mac can show of it first.

- **The decision and its reason.** The wasm production build in headless Chrome at 390 × 844 with touch emulated, and
  at CPU ×2 as the phone proxy (mutant-ui B-119: ×4 ran four times slower than a Pixel 6a): every section photographed
  in both themes, frame work per scene through a recorder around `requestAnimationFrame` with a 1 ms control inside the
  same callback, every gesture by touch; the B-05 bench re-run on the JVM. Each finding fixed here or filed.
- Rejected: an emulator's or the proxy's numbers as the phone's — B-57 still measures the phone.

- AC: a table of frame work per scene, JVM and wasm, each with the control's reading; every section at 390 in both
  themes; every gesture by touch in the browser; findings fixed or filed.
- Anchors: `field-core/src/wasmJsMain/kotlin/io/github/youndie/field/draw/RgbaImage.wasmJs.kt`, `sample/src/commonMain/kotlin/io/github/youndie/field/sample/FieldUiSample.kt`

## Result (2026-11-20)

The wasm production build in headless Chrome over CDP (`logs/b-62/cdp-driver.mjs`: touch and mouse input, a
`requestAnimationFrame` recorder with a control, CPU throttling, screenshots), and the B-05 bench on the JVM.

| # | Where | Finding | Fixed by |
|---|---|---|---|
| F01 | kit, wasm | A tap's frame 17.4 ms p50, 19.1 p95 at CPU ×2: `rgbaImage` copied the light into Skia one byte per JavaScript call, 47 % of the medium's tick | block copy into Skiko's memory: 12.7 / 14.6 ms, no frame dropped; `RgbaImageTest` byte for byte (mutant: the last row not copied — killed) |
| F02 | kit | An input chip narrower than its words drew the label under its remove ("Key" over the cross at 390) | the end set aside before the label is measured, the label ends in an ellipsis; `FieldChipBehaviourTest` (mutant: no reserve — killed) |
| F03 | sample | At 390 the header squeezed the accent bar to nothing and the switches' labels to a letter a line; the section tabs cut every title; cards, chips and the date pickers ran past the edge; the side sheet's caption stood under its edge | a three-line header below 840, section tabs that scroll, lines that wrap, the caption inset; `SampleAppTest` at 390 (mutant: the compact header off — killed) |
| F04 | sample | A bottom sheet's or dialog's scrim covers the section, not the header: the sample places its overlays in the section's page, on the desktop too | lifted to the window's root in [B-63](B-63-wasm-frame-and-sample-overlays.md) |
| F05 | kit, wasm | `pow` from `kotlin.math` is software `fdlibm` on wasm, ~0.45 s of 2.3 s of the medium's tick | kept (D3), computed once per impulse and node in [B-63](B-63-wasm-frame-and-sample-overlays.md) |

- **Frame work** (`logs/b-62/2026-11-20-wasm-after.log`, CPU ×2): Actions idle (a looping progress, 60 fps) 3.2 p50 /
  10.4 p95; a tap 12.7 / 14.6; Selection idle 7.3 / 8.3; Navigation breathing (20 fps) 4.9 / 5.6. The control raises
  the p50 by 0.7–2.2 ms for 1 ms, most near 1.0. At CPU ×1 a tap is 7.0 / 7.9.
- **The JVM** (`logs/b-62/2026-11-20-jvm-interleaved.log`): the B-05 bench at B-05's commit and at this branch,
  interleaved on a loaded Mac: this branch no slower in either pair; the absolute thresholds are not judged again
  while the machine is loaded (B-05's own code reads 2.5 ms against 1.90 then).
- **Every section at 390** in both themes, before and after: no exception in the console; four photos in
  `logs/b-62/shots/`, the rest in the run's scratch. The light theme shows nothing the dark does not.
- **Every gesture by touch** in the browser: a list row swiped away, the carousel moved one item, pull to refresh
  started, the slider and the time drum moved, the bottom sheet dragged down and dismissed, the page and the section
  tabs scrolled.
- Left for [B-57](B-57-device-pass.md): the phone itself — its frame cost against these proxy numbers, insets, the
  real render thread, a real finger.
