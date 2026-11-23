---
id: B-116
title: "The light keeps up with a moving source instead of trailing it"
status: done
priority: P1
size: M
stage: stage-5-owner
---

# B-116 — The light keeps up with a moving source instead of trailing it

The owner, on the Pixel 6a (2026-11-23): «От свечения по прежнему шлейф». Recorded on the phone (`logs/b-116/2026-11-23-pixel6a-tab-trail-before.png`, 15 frames a second): the segmented control's bar slides from DAY to MONTH and its glow stays behind it, still round DAY while the bar is past WEEK.

- **The cause.** A source tells the host its place at placement, and a move only wakes the clock (B-85): the light is filled at the next frame's tick, from places a frame old, so it is drawn a frame behind at best. With the breathing on Android and iOS the woken breath fills off the main thread (B-88) and is shown a frame later still, and the clock comes round only every other frame. A bar crossing 300 dp in `field.morph` leaves its light 50–80 dp behind.
- **The decision.** A source that moves refills the light in the frame it moved, before the frame is drawn, on the main thread, as a source switched on already is (B-90). The refill writes into images no draw holds, so a moving source costs no allocation per frame.
- Rejected: shifting the old light image by the source's travel — the light is one field of every source, not one image per source.

- AC: a test: a source moved in a frame is lit at its new place in that frame's draw and not at its old, with the breathing on (off the main thread) and off; the light of a scroll the same; no image allocated per frame of a move; the phone's tab switch recorded again (`logs/b-116/`); the Pixel's breath and scroll frame times measured before and after (the move's refill now runs on the main thread).
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/host/FieldHostState.kt`

## Result (2026-11-24)

**The change** (`a21e9f5`). In `FieldHostState.put` a source that moves or resizes, or whose visible part changes, marks the light stale as a source switched on or off does (B-90), and no longer wakes the clock for it: the next draw in the same frame refills the light from the places this frame's placement gave. The refill writes into images no draw holds (`Into`): over the current ones while no draw has been handed them since they were filled (a tick's of this very frame), else into the spare ones as a tick does, and into fresh ones only while a breath is being filled into the spare off the main thread (B-88). A breath planned before a move is dropped, as before, by the generation the refill advances.

**On the phone** (Pixel 6a, the sample's segmented control switched from DAY to MONTH, every frame the bar moved): before, the glow stood behind the bar, round DAY while the bar passed WEEK (`2026-11-23-pixel6a-tab-moving-before.png`); after, it stands on the bar in every frame (`…-after.png`).

**The cost** — `scripts/device-bench.sh`, two interleaved pairs, B the branch and A main, under fixed performance mode (`2026-11-23-pixel6a-ab/`):

| Scene | | A (main) | B (this item) |
|---|---|---|---|
| Breathe | main p95 | 3.41 / 3.03 ms | 3.13 / 3.40 ms |
| KitIdle | main p95 | 5.92 / 5.49 ms | 6.64 / 5.86 ms |
| KitScroll | draw p50 | 1.74 / 1.73 ms | 1.98 / 2.54 ms |
| KitScroll | main p95 | 6.39 / 6.15 ms | 6.86 / 6.53 ms |
| KitScroll | vsyncs without a frame | 0.39 / 0.84 % | 2.62 / 2.74 % |

A scroll pays about 0.4 ms of main thread at p95 for the refill it now does in the frame. The «missed vsyncs» of the scroll are not dropped frames: they fall every 632 ms, exactly where the bench's finger turns (a lift and a press at the same place, nothing moved, nothing to draw), and a page of plain text with no field shows the same count (`2026-11-24-pixel6a-plain-vs-kit/`: PlainScroll 48, KitScroll 46 of 1762 frames). On main a move woke the light's clock, which redrew the page at the turn for nothing. The bench's «missed < 1 %» verdict for KitScroll therefore reads the turn, not jank, and stays red on this branch for that reason.

Two attempts on the way, measured and dropped (logs kept): the cloud mask kept per cell between breaths (`…-ab2/`) and the light image's byte and pixel buffers kept with the light (`…-ab3/`). Both were aimed at the «missed vsyncs» before they turned out to be the bench's turn; neither moved the scroll's main p95 or draw p50, so neither stays.

- `LightKeepsUpTest`: a bar sliding 160 dp a frame is lit at its place in every frame's draw and not where it stood a frame before, breathing (off the main thread) or not; and over the slide no refill makes fresh images.
- Mutants: the move only waking the clock (main's behaviour) — «breathe=false: at x 180.0 the light stands at the bar (0.0 of 1.0)»; every refill into fresh images — «refills over 3 frames that made new images ==> expected: <0> but was: <4>».
- Not checked on a device: iOS (its breath runs off the main thread as Android's) and the browser; on the desktop JVM and in the browser the light was a frame behind rather than two, and the desktop test holds the same frame there.
