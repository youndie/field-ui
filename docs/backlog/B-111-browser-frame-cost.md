---
id: B-111
title: "The browser's frame cost: a breath at 5.7 ms, and the kit's page scrolling at half rate"
status: open
priority: P2
size: M
stage: stage-6-later
---

# B-111 — The browser's frame cost: a breath at 5.7 ms, and the kit's page scrolling at half rate

Measured in [B-57](B-57-device-pass.md) (`logs/b-57/2026-11-23-browser/report.md`), Chrome on an M1 at the Pixel 6a's viewport: a breath's frame takes 5.66 ms at p50 and 7.48 at p95 (the phone's threshold is 4), the kit's Selection page 8.66 / 10.66 idle, and a finger scrolling that page loses 23.9 % of the vsyncs with each frame at 7.8–9.6 ms — Chrome draws a page whose frames take that long at half rate. The same finger on plain text holds 60 frames a second at 1.3 ms. A trace shows the breath's frame as script time throughout, not a wait.

On the phone's own Chrome ([B-57](B-57-device-pass.md), `logs/b-57/2026-11-23-pixel6a-chrome/report.md`) it is worse: a breath 7.0 / 9.7 ms, a tap 8.3 / 10.5 (every vsync kept), the kit's page 11.2 / 16.0 idle, and scrolled by a finger 27 frames a second at 21.6 ms, 5.6 of it the touch handlers, where plain text holds 60 at 1.9.

- **The decision and its reason.** Profile a breath and a scroll frame in Chrome with the wasm module's names, and take the largest costs first — the light's refill and the labels' re-recording are B-86's suspects on the phone, where B-86 halved them. The browser has no second thread for the breath ([B-88](B-88-breath-tick-off-the-main-thread.md)'s idea does not reach it), so what it gets is what the main thread saves. After the MVP: the owner deferred the breath's cost on the phone ([B-88](B-88-breath-tick-off-the-main-thread.md)), and this is the same cost on another host.
- Rejected: reading DevTools' 4× throttling as a phone (B-57 amendment B-1).

- AC: the breath's p95 and the scroll's missed vsyncs in `scripts/browser-bench.mjs`'s table before and after, and in the phone's Chrome (`--android`).
- Anchors: `scripts/browser-bench.mjs`, `field-core/src/wasmJsMain/kotlin/io/github/youndie/field/draw/RgbaImage.wasmJs.kt`
