---
id: B-74
title: "The app sets the date picker's first day of the week"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-74 — The app sets the date picker's first day of the week

- **The decision and its reason.** The owner (B-58 #24), components.json `date-picker` since 2026-11-21: the language and the first day of the week are the app's. The names already come from `FieldStrings.dates`; the first day is fixed at Monday. `FieldDateNames` gains the first day (ISO 1–7, Monday by default), and the grid and the weekday row start there.
- Rejected: a Monday-only week.

- AC: with Sunday first the weekday row and the grid start on Sunday, six weeks, the arrow keys still moving by a day and a week
- AC: the default stays Monday and the goldens do not move; the ABI dump records the addition
- Anchors: `docs/backlog/B-58-owner-review-round.md`
