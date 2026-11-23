---
id: B-116
title: "The light keeps up with a moving source instead of trailing it"
status: open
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
