---
id: B-88
title: "Breathing over a quarter of the frame on a phone: the tick off the main thread, or the threshold"
status: open
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-86]
---

# B-88 — Breathing over a quarter of the frame on a phone: the tick off the main thread, or the threshold

After [B-86](B-86-breath-rerecords-the-page.md) a breath on the Pixel 6a costs the main thread 2.6 ms at p50 and 5.8 at p95 on the settings scene, 5.2 and 7.1 on the kit's Selection page, against the 4 ms [B-57](B-57-device-pass.md) set before measuring. No breathing frame misses its vsync; the threshold is a margin, not a deadline.

- **The choice, the owner's.** (a) Move the tick — the medium's fill, the light's fill and its images, 1.5–1.8 ms of it — to a background thread, the main thread taking the finished images at the next frame: the light a frame later than its sources, one more thread per host. (b) Keep it on the main thread and take the measured numbers as the kit's. (c) One of B-05's outs that change the look: a slower breath, a coarser light grid.
- Rejected without the owner: (c) on the loop's own word — it changes what the design draws.

- AC: the owner's choice recorded; under (a), B-57's bench on the Pixel 6a with breathing under 4 ms at p95 and the light's lag measured.
