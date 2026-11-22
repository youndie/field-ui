---
id: B-86
title: "A breath re-records the whole page: shapes and labels get layers of their own"
status: done
priority: P1
size: M
stage: stage-5-owner
---

# B-86 — A breath re-records the whole page: shapes and labels get layers of their own

Found on the Pixel 6a ([B-57](B-57-device-pass.md)): while only the light breathes, the main thread takes 3.1 ms at p50 and 5.8 at p95 on the settings scene and 8.5 and 11.4 on the kit's Selection page, against 4 ms. A profile shows most of it is not the light: a shape reads `lightFrame` in its draw, a breath invalidates that draw, and Compose re-records the nearest graphics layer — the page's — with every label and control in it.

- **The decision and its reason.** A shape's draw goes in a layer of its own, so a breath re-records the shape alone, its body already a recorded layer; the kit's label draws in a layer of its own, so a shape's re-record references its text instead of laying it out and painting it again. Nothing changes in what is drawn.
- Rejected: drawing all light passes in one layer over the host — the light would land over the labels, which the engine draws after it. Rejected: the outs of B-05 that change the look (a coarser grid, a slower breath).

- AC: the B-57 bench's `Breathe` and `KitIdle` main-thread p95 under 4 ms on the Pixel 6a, the other scenes not worse; a test that a breath does not re-record a label beside a lit shape; every golden unchanged.

## Result (2026-11-22)

- Four layers, each held by `BreathRecordsTest` and each killed by its mutant (the test fails with any one removed): the ground's light moves from the host's node to a `Spacer` with a layer of its own (the host's own `drawBehind` had re-recorded every node it held); a shape draws in a layer, and what it holds in another below it (a card re-recorded its whole content); a label draws in a layer. Every golden and reference unchanged on the desktop.
- On Android the host keeps the light's images of the tick before last and writes the next ones into them (`rgbaImage(…, reuse)`); Skia's platforms still make fresh immutable images (mutant-ui B-119).
- The Pixel 6a, B-57's protocol, clocks fixed (`logs/b-57/2026-11-22-pixel6a-*`), main thread ms per frame:

| Run | Breathe p50 | Breathe p95 | KitIdle p50 | KitIdle p95 | KitScroll p95 | Tap p95 |
|---|---|---|---|---|---|---|
| before (`-sleep`) | 3.13 | 5.82 | 8.49 | 11.44 | 8.05 | 6.20 |
| shape and label layers (`-b86-outer`) | 3.08 | 5.36 | 6.97 | 9.75 | 7.91 | 6.20 |
| + the content's layer (`-b86-inner`) | 2.68 | 5.63 | 5.13 | 7.11 | 8.14 | 6.07 |
| + bitmaps reused (`-b86-bitmaps`) | 2.55 | 5.82 | 5.15 | 7.07 | 8.06 | 5.98 |

- **The first criterion is not met**: breathing stays over 4 ms at p95 on both scenes. What is left is mostly not re-recording. The tick, the light's fill and its images, is 1.5–1.8 ms at p50 on the main thread. The tail is where the scheduler puts the thread: in 10 s of breathing simpleperf sampled it on the A76 cores (4–5) for 28 % of its samples and on the X1s (6–7) for the rest, never on a little core, and a frame on an A76 ran 5.0 ms at the median against 3.5 on an X1. The remainder is [B-88](B-88-breath-tick-off-the-main-thread.md).
