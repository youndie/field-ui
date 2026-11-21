---
id: B-72
title: "Only a selected row stands apart; a pressed row shrinks 2 dp in place"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-72 — Only a selected row stands apart; a pressed row shrinks 2 dp in place

- **The decision and its reason.** The owner (B-58, the list): only a selected row stands apart from its panel as a block of its own with `card.gap`; a pressed row stays in its place and shrinks by `field.press` (2 dp) with no gap, since a gap on every touch would move the list under the finger. components.json `list-item` since 2026-11-21. The same in the card panel.
- Rejected: a pressed row standing over its slot as a block of its own (B-26).

- AC: a pressed row's neighbours do not move, and its contour shrinks 2 dp in place; a selected row parts with `card.gap` as before
- AC: the list's and the card panel's goldens re-recorded and looked at; a killed mutant
- Anchors: `docs/backlog/B-58-owner-review-round.md`
