---
id: B-88
title: "Breathing over a quarter of the frame on a phone: the tick off the main thread, or the threshold"
status: done
priority: P2
size: M
stage: stage-6-later
blocked_by: [B-86]
---

# B-88 — Breathing over a quarter of the frame on a phone: the tick off the main thread, or the threshold

After [B-86](B-86-breath-rerecords-the-page.md) a breath on the Pixel 6a costs the main thread 2.6 ms at p50 and 5.8 at p95 on the settings scene, 5.2 and 7.1 on the kit's Selection page, against the 4 ms [B-57](B-57-device-pass.md) set before measuring. No breathing frame misses its vsync; the threshold is a margin, not a deadline.

- **The choice, the owner's.** (a) Move the tick — the medium's fill, the light's fill and its images, 1.5–1.8 ms of it — to a background thread, the main thread taking the finished images at the next frame: the light a frame later than its sources, one more thread per host. (b) Keep it on the main thread and take the measured numbers as the kit's. (c) One of B-05's outs that change the look: a slower breath, a coarser light grid.
- Rejected without the owner: (c) on the loop's own word — it changes what the design draws.

- AC: the owner's choice recorded; under (a), B-57's bench on the Pixel 6a with breathing under 4 ms at p95 and the light's lag measured.

## The owner's word (2026-11-22)

Left as it is for now: (b), the measured numbers are the kit's. The idea of (a) is kept here for later, as it was weighed:

- **What moves.** `FieldHostState.tick`'s compute — `medium.prune`/`fill`, `light.fill`, `LightImages.of` — to one background thread per host; the frame clock still stamps the time and fires pending events on the main thread, and hands the worker `(t, ct, prims snapshot)`.
- **What the main thread keeps.** Taking the finished `images` and bumping `lightFrame`/`waveFrame` at the next frame: the light and the medium one frame behind their sources (16.7 ms at 60 Hz), a press's wave starting a frame later.
- **What it buys.** 1.5–1.8 ms of the breathing frame's 2.6 (p50) on the Pixel 6a, so breathing's p95 would fall under 4 ms if the tail is the work and not the core.
- **What it costs.** A second copy of the light's buffers (the worker writes one while the main thread draws the other), the prims handed across threads as an immutable list, and tests that now wait a frame for the light; B-85's fix (the light follows a scroll on the next frame) becomes two frames.
- **How to check.** B-57's bench on the Pixel 6a, the lag measured as frames between a source's move and the light's.

## Taken up (2026-11-23): (a), at the owner's word to finish every open item

**What was built.** On Android and iOS a breath alone — no impulse waiting or alive, the medium still — is stamped in the frame on the main thread (time, breath, plan of every light's sources), filled into each light's second buffer on `Dispatchers.Default` (`FieldLight.fill` and `LightImages.of` into the spare images taken on the main thread, two fills old as B-86 keeps them), and shown when the fill returns: the buffers change places and `lightFrame` advances, so the next frame draws it. A source that changes its emission meanwhile is refilled on the main thread as before (B-90), and the breath from the older plan is let go (a generation counter that every refill and resize moves). Any other tick — a tap, a drag, a swell — stays whole in the frame. The desktop JVM and wasm keep every tick in the frame (`platformBreathWorker() = null`): the desktop's breath is 0.45 ms (B-05), and the browser gives the page no other thread (B-111).

Held by `BreathOffThreadTest`: the breath filled elsewhere is the in-frame breath cell for cell through the moving mask; it runs on the worker's thread and the two buffers alternate; a source switched off and drawn while a fill runs is not relit by it. Each was checked by a mutant (no swap, no generation check).

### Protocol of the phone measurement (written 2026-11-23, before the first number)

- **Arms.** A: this branch with Android's `platformBreathWorker()` returning `null` (every tick in the frame, as `main`); B: this branch as it is. Interleaved B, A, B, A, each a fresh release install compiled `speed-profile`.
- **Stand.** The Pixel 6a of B-57, clocks fixed (`cmd power set-fixed-performance-mode-enabled true`, off after), HWUI's hints on, as B-57's verdict run (amendment 3).
- **Scenes.** `Breathe`, `KitIdle`, `Tap`, `Control`, 3 rounds × 10 s per arm, B-57's bench (`scripts/device-bench.sh run`).
- **Readings and verdict.** `FrameMetrics` main thread (animation + layout + draw) per frame. AC: B's `Breathe` main p95 under 4 ms. `KitIdle`'s p95 and `Tap`'s (nothing should move: a tap's ticks stay in the frame) reported beside it. The control as B-57's: `Control` − `Tap` at p50, read with amendment 3 (+3.4–3.5 expected with hints on); it validates the recorder, not the arms.
- **The light's lag** is one frame by construction (stamped in frame N, shown in N+1); it is not measured on the phone.

### Result on the Pixel 6a (2026-11-23)

`logs/b-88/2026-11-23-pixel6a-ab/{B1,A1,B2,A2}/report.md`, run in that order, 3 rounds × 10 s a scene, clocks fixed. Main thread p50 / p95, ms:

| Scene | B1 | A1 | B2 | A2 |
|---|---|---|---|---|
| Breathe | 1.77 / **3.63** | 3.05 / 4.65 | 1.63 / **3.73** | 3.08 / 4.61 |
| KitIdle | 2.85 / 5.12 | 4.55 / 7.01 | 2.90 / 4.85 | 4.59 / 7.03 |
| Tap | 5.16 / 6.97 | 5.15 / 6.99 | 5.15 / 6.93 | 5.07 / 6.80 |

- **AC: green.** A breath's main-thread p95 is 3.63 and 3.73 ms against 4, from 4.65 and 4.61 in the frame; its animation phase fell from 2.1 to 0.26 ms at p50.
- **The kit's page at rest stays over 4 ms**: 4.85–5.12 at p95 from 7.0. What is left is its draw, 2.5 ms at p50: the light passes of every shape on the page redrawn on a breath.
- **What it costs.** The breath's draw rose from 0.84 to 1.24–1.36 ms at p50 and the render thread's p95 from 5.8–5.9 to 7.3–7.9 ms (its threshold is 8): the images now arrive at a frame of their own, outside the tick, and the frame that shows them uploads them. A tap is unchanged, as it should be: its ticks stay in the frame.
- **The control** read +3.78–3.94 ms for 5.000 ms with the hints on, as amendment 3 of B-57 expects (+3.4–3.5 there); it validates the recorder, not the arms.
- The light's lag, one frame by construction, was not measured on the phone. iOS takes the same path and was not measured.
