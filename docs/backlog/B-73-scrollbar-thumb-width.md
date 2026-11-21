---
id: B-73
title: "The scrollbar's thumb is 4 dp at rest, 8 under a mouse and while dragged"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-73 — The scrollbar's thumb is 4 dp at rest, 8 under a mouse and while dragged

- **The decision and its reason.** The owner (B-58 #26), components.json `scrollbar` since 2026-11-21: the thumb is 4 dp wide at rest and 8 under a mouse and while it is dragged; dragged, it takes the accent and lights.
- Rejected: none; B-46 built it so, and the queue's line was misread as an 8 dp thumb.

- AC: the thumb is 4 dp at rest, 8 while a mouse is over the bar or the thumb is dragged; a test reads both widths
- AC: dragged, it is the accent and a light source; a killed mutant
- Anchors: `docs/backlog/B-58-owner-review-round.md`

## Done (2026-11-21)

- Nothing to change in the code: since B-46 the bar is an 8 dp lane whose thumb is 4 dp at rest and 8 under a mouse or grabbed, the accent and a light source while grabbed — the owner's answer reads B-58 #26's «8 dp wide» as the lane, which it is. The precision is now in `components.json` `scrollbar`.
- `FieldScrollbarBehaviourTest` already held 4 at rest and 8 under a mouse; it now holds 8 while a finger, not a mouse, grabs it. Mutant: the width following the mouse only fails it by name.
