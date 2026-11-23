---
id: B-111
title: "The browser's frame cost: a breath at 5.7 ms, and the kit's page scrolling at half rate"
status: done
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

## Taken up (2026-11-23), at the owner's word to finish every open item

**The profiles** (`logs/b-111/`, Chrome's CPU profiler over the development wasm build, which keeps the names, at the Pixel 6a's viewport, headless on the Mac):

- **A breath** (`Breathe`, 8 s): of the main thread's busy time, the host's tick 29 % (the cloud mask alone 20 %, the images 7 %), re-recording layers 18 %, the shapes' light passes 7.5 %, Skia's flush 10.6 %. The browser has no second thread for the tick (B-88 moved it on Android and iOS only).
- **A finger scrolling the kit's Selection page** (`KitScroll`, 8 s): recomposition 13 % — the date picker 8 % of it — and re-recording layers 24 %, while nothing on the page changes but its place. A count of invalidated scopes over the scroll (`CompositionObserver`) named the cause: 472 invalidations in 20 frames, each a `MutableState<Offset>`.

**The cause and the fix.** `fieldShape` kept the node's place in a state written by placement and read in composition. A scroll places every shape again, so every shape on the page recomposed the component around it on every frame and, its modifier rebuilt, re-recorded its body. The place is now read in composition without observing it (the host already learns a move in placement, B-85), and observed by the light pass alone, the one part of a shape drawn from where it stands: a moved shape redraws its light passes over the recorded body and nothing else. The FAB menu's actions had relied on that recomposition to learn the menu's node after it was placed (B-107); they now ask for it at the press.

Held by `ScrollWithoutRecomposeTest`: a scroll invalidates no scope and re-records no body (472 and many before); a moved card's light pass reads the light where it stands (a mutant reading the cached place fails it with every card's old y); a scrolled page draws pixel for pixel as the page laid out there, the light still. `FieldFabMenuBehaviourTest`'s finger on an action past the menu's bounds caught the hand-over.

### Protocol of the before and after (written 2026-11-23, before the first number)

- **Arms.** A: `main` at `7f008a1`; B: this branch at `5491bc3`. Each the production wasm build, copied aside and served in turn by `scripts/browser-bench.mjs` (the commit's `productionExecutable`).
- **The Mac**: headless Chrome at the Pixel 6a's viewport, 1× (B-57 amendment B-1: throttling is not a phone), `Breathe`, `KitIdle`, `KitScroll`, `Tap`, `Control`, 3 rounds × 10 s, arms B, A, B, A, nothing else building.
- **The phone's Chrome** (`--android`): the same scenes, 2 rounds × 10 s, arms B, A.
- **Readings**: B-57's — work p50 / p95 a frame and missed vsyncs; `Control` − `Tap` at p50 against the measured wait must be 0.9–1.2 or the run is not read. The AC is the table before and after; no threshold is set for a verdict.

### Result (2026-11-23)

`logs/b-111/2026-11-23-mac/{B1,A1,B2,A2}/report.md` and `logs/b-111/2026-11-23-pixel6a-chrome/{B1,A1,A2}/report.md` (the phone's first B run lost its connection to the bench's server and was run again after A1). Work a frame p50 / p95, ms, and missed vsyncs:

| Scene | Mac, before (A1, A2) | Mac, after (B1, B2) | Pixel 6a's Chrome, before (A1, A2) | after (B1) |
|---|---|---|---|---|
| KitScroll | 8.45 / 12.14, 14.3 %; 8.03 / 11.50, 14.7 % | **4.92 / 6.26, 0 %; 4.99 / 6.27, 0 %** | 20.97 / 31.01, 51.9 %; 20.60 / 30.90, 51.9 % | **8.84 / 16.26, 3.3 %** |
| Breathe | 5.02 / 7.28; 4.68 / 7.09 | 4.88 / 6.74; 5.02 / 6.89 | 7.45 / 10.07; 7.90 / 10.64 | 7.81 / 11.59 |
| KitIdle | 7.70 / 9.97; 7.51 / 9.60 | 7.51 / 9.57; 7.76 / 10.08 | 12.31 / 17.29; 12.61 / 18.49 | 12.97 / 18.22 |
| Tap | 4.64 / 5.58; 4.73 / 6.27 | 4.80 / 6.13; 4.69 / 6.06 | 9.75 / 11.40; 8.79 / 10.80 | 8.95 / 11.08 |

The control read 1.01–1.08 times its measured wait in every run on the Mac and 1.05–1.09 on the phone: every run is read.

- **The scroll: fixed.** A finger on the kit's page holds 60 frames a second on the Mac (51 before) and 58 in the phone's Chrome (29 before), its frame's work less than half of what it was; the missed vsyncs fall from 14 % to none and from 52 % to 3 %.
- **The breath: unchanged**, 4.7–5.0 ms at p50 on the Mac and 7.5–7.9 in the phone's Chrome, as this change does not touch it. What it costs is the tick's mask and images (29 % in the profile) and the light passes it redraws; the browser gives the page no second thread for the first (B-88's path), so a cut there is a cut to the engine's per-cell work or to how many passes a breath redraws. Not taken here: the breath's frames are 15 a second and miss no vsync.
