---
id: B-74
title: "The app sets the date picker's first day of the week"
status: done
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

## Done (2026-11-21)

- `FieldDateNames(firstDayOfWeek = 1)`: ISO 1–7, Monday by default, taken modulo 7. The weekday row shows the Monday-first `weekdays` turned to start there, and the grid's lead is the first's weekday counted from it; the arrow keys still move by a day and a week (dates, not slots). The ABI dump records the new constructor parameter and property.
- `FieldDatePickerBehaviourTest`: with Sunday first, Sunday heads the row and Saturday ends it, 1 November 2026 fills the first cell and the 30th the fifth week's second. Mutant: the lead ignoring the first day fails it by name.
- The default is Monday: no golden or reference moves.
