---
id: B-73
title: "The scrollbar's thumb is 4 dp at rest, 8 under a mouse and while dragged"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-73 — The scrollbar's thumb is 4 dp at rest, 8 under a mouse and while dragged

- **The decision and its reason.** The owner (B-58 #26), components.json `scrollbar` since 2026-11-21: the thumb is 4 dp wide at rest and 8 under a mouse and while it is dragged; dragged, it takes the accent and lights.
- Rejected: an 8 dp thumb with no width change (B-46).

- AC: the thumb is 4 dp at rest, 8 while a mouse is over the bar or the thumb is dragged; a test reads both widths
- AC: dragged, it is the accent and a light source; a killed mutant
- Anchors: `docs/backlog/B-58-owner-review-round.md`
