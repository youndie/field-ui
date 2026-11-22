---
id: B-90
title: "The light redraws when a source switches off or on at once"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-90 — The light redraws when a source switches off or on at once

Found in [B-89](B-89-look-and-motion-pass.md): F-card-08 — when the last light source on a host switches off while no wave is alive, the light is never redrawn and the glow stays for good (always under reduced motion; whenever an app unselects without a press); `FieldHostState.run`'s asleep branch ticks only while `anySource()`. F-buttons-06 — a source that switches on or off in one frame is lit a frame late, and a vanished source's light stays a frame (every press under reduced motion; a progress segment's wrap; a theme switch).

- **The decision and its reason.** A change in what emits — a source appearing, leaving, or changing its emission — wakes the clock and ticks the light in the frame the change is laid out, as B-85 did for a moved source; the asleep branch ticks once more after the last source goes, so the light it left is cleared.
- Rejected: a timer that ticks while asleep — the host would never sleep.

- AC: a kept test per case (last source off with no wave, under reduced motion and not; a source switched on at once lit in its own frame; a vanished source's light gone in its own frame), each with a killed mutant; B-05's bench not worse.
