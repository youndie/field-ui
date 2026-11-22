---
id: B-86
title: "A breath re-records the whole page: shapes and labels get layers of their own"
status: open
priority: P1
size: M
stage: stage-5-owner
---

# B-86 — A breath re-records the whole page: shapes and labels get layers of their own

Found on the Pixel 6a ([B-57](B-57-device-pass.md)): while only the light breathes, the main thread takes 3.1 ms at p50 and 5.8 at p95 on the settings scene and 8.5 and 11.4 on the kit's Selection page, against 4 ms. A profile shows most of it is not the light: a shape reads `lightFrame` in its draw, a breath invalidates that draw, and Compose re-records the nearest graphics layer — the page's — with every label and control in it.

- **The decision and its reason.** A shape's draw goes in a layer of its own, so a breath re-records the shape alone, its body already a recorded layer; the kit's label draws in a layer of its own, so a shape's re-record references its text instead of laying it out and painting it again. Nothing changes in what is drawn.
- Rejected: drawing all light passes in one layer over the host — the light would land over the labels, which the engine draws after it. Rejected: the outs of B-05 that change the look (a coarser grid, a slower breath).

- AC: the B-57 bench's `Breathe` and `KitIdle` main-thread p95 under 4 ms on the Pixel 6a, the other scenes not worse; a test that a breath does not re-record a label beside a lit shape; every golden unchanged.
