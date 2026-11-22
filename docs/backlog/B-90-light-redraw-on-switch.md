---
id: B-90
title: "The light redraws when a source switches off or on at once"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-90 — The light redraws when a source switches off or on at once

Found in [B-89](B-89-look-and-motion-pass.md): F-card-08 — when the last light source on a host switches off while no wave is alive, the light is never redrawn and the glow stays for good (always under reduced motion; whenever an app unselects without a press); `FieldHostState.run`'s asleep branch ticks only while `anySource()`. F-buttons-06 — a source that switches on or off in one frame is lit a frame late, and a vanished source's light stays a frame (every press under reduced motion; a progress segment's wrap; a theme switch).

- **The decision and its reason.** A change in what emits — a source appearing, leaving, or changing its emission — wakes the clock and ticks the light in the frame the change is laid out, as B-85 did for a moved source; the asleep branch ticks once more after the last source goes, so the light it left is cleared.
- Rejected: a timer that ticks while asleep — the host would never sleep.

- AC: a kept test per case (last source off with no wave, under reduced motion and not; a source switched on at once lit in its own frame; a vanished source's light gone in its own frame), each with a killed mutant; B-05's bench not worse.

## Result (2026-11-22)

- **Seen first** (scratch frames, `/private/tmp/b89-host/b90-before/`, a 100 × 48 source beside a plain block, 16 frames of 16 ms after
  the switch, reduced motion and full motion with the breathing on and off). Off at once: the glow stood on every later
  frame and 2 s on, in all three modes — under reduced motion and with the breathing off the asleep clock never ticked
  (`ticks` frozen); with the breathing on it ticked, the light went dark (`lit=false`, `images=null`) but the tick
  advanced no light frame, so every draw kept the lit one (`lightFrame` 7 against `ticks` 8). On at once: lit a frame
  late under reduced motion and with the breathing off; **64 ms late** with the breathing on, since the asleep branch
  took the wake-up and the breathing branch then waited for its 50 ms timer. A source taken out of the composition
  (`Vanish`): as off. A card unselected by the app with the breathing off: its fill eased out over 160 ms while its glow
  stayed full, and stayed for good.
- **The cause.** The light was filled only by a tick; a change in what emits reached it only by waking the clock, which
  then filled it on a later frame or, asleep with no source left, never.
- **The decision.** A put, a removal or a theme change that alters what emits — a source on or off, its strength
  (`e`, `s`, `p`, `al`), its reach or radius; the paints; reduced motion turned on, which clears the medium — marks the
  light stale and advances the light frame (`FieldHostState.relight`). The first draw that reads the light
  (`images`, `light`, or `lightImage` after B-91) fills it again, once, in the same frame, at the last tick's breath and
  medium (`refresh`). The light frame now counts its own advances: a tick that set it to `ticks` could land on the
  value a relight had just set and invalidate nothing. A move keeps B-85's wake (the light a frame later): a scroll
  would otherwise fill the light twice a frame.
- The decision's «the asleep branch ticks once more after the last source goes» was not added: the light is already
  dark in the frame the last source goes, so the tick would clear nothing, and a mutant on it could not be killed.
- Images filled between ticks are fresh, never the spare ones: a tick in the same frame may just have rotated them, and
  on Android the render thread may still draw the frame before (B-86). The spare rotation is unchanged for ticks.
- **Kept test** `LightSwitchTest` (`field-core/src/desktopTest/kotlin/io/github/youndie/field/host/`), reading the
  ground's light in a ring round the source over black: off at once with no wave, in all three modes — 548 414 before,
  **0 in the frame it went off** (was 548 414 for good); on at once — 0, then 548 414 in its own frame; a vanished
  source — 0 in its own frame; a card unselected by the app with the breathing off — 548 414, 325 194 at +96 ms, 0 from
  +192 ms; a theme switch dark → light under reduced motion — the frame of the switch equals the light theme's own
  frame pixel for pixel (15 456 px apart before).
- **Mutants**, each run after committing, the `<failure>` read from the JUnit XML, `git checkout -- <file>`:
  the relight in `put` removed — killed (on, off and card cases); the relight in `remove` removed — killed (vanish);
  an emission change that keeps a source on ignored in `glowChanged` — killed (card: 548 414 at +96 ms); the theme's
  relight in `configure` removed — killed (15 456 px).
- **After-frames** `/private/tmp/b89-host/b90-after/`: every case changes in frame 1 and nothing after it but the breath.
- B-05's bench draws the engine without the host and is unchanged within its noise (tables in B-91's result).
- Not verified: Android, iOS and the browser. A state written in placement invalidates a draw in the same frame on
  the desktop scene (seen here); on Android a put from `onPlaced` that advances the light frame may reach the draw only
  on the next frame. A put from composition (a selection, a theme) reaches it in the same frame everywhere.
