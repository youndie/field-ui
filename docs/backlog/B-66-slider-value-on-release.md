---
id: B-66
title: "The slider's value moves on release or past the horizontal slop, not on press"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-66 — The slider's value moves on release or past the horizontal slop, not on press

- **The decision and its reason.** The owner (B-58 #7), components.json `slider` since 2026-11-21: the value changes on release or once a drag passes the horizontal slop, never on the press itself, so a scroll begun on a slider leaves the knob where it was.
- Rejected: moving the knob on the press (B-40), which a vertical scroll started on the track turned into a value change.

- AC: a press held without moving changes nothing; its release sets the value under the finger (a tap still sets it)
- AC: a horizontal drag past the slop moves the value from that moment; a vertical drag scrolls the column and leaves the value as it was
- AC: the same for the range slider's knobs; by mouse as by touch
- AC: each test with a killed mutant
- Anchors: `docs/backlog/B-58-owner-review-round.md`
