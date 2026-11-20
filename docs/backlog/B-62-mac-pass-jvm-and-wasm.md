---
id: B-62
title: "The Mac pass: the desktop JVM and the wasm sample at a phone's width — frame cost, layout, touch"
status: wip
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
