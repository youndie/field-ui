---
id: B-59
title: "Chips and the split button throw under an unbounded width"
status: open
priority: P0
size: XS
stage: stage-4-hardening
blocked_by: [B-53]
---

# B-59 — Chips and the split button throw under an unbounded width

The QA pass ([B-53](B-53-qa-pass-and-real-window.md)) found three components throwing inside a horizontal scroll, an
ordinary layout: their layouts subtract their padding from the incoming maximum width, and an unbounded maximum less a
padding is a width Compose cannot represent (`IllegalArgumentException: Can't represent a width of 2147483599`).

| Finding | Component | Where |
|---|---|---|
| F01 | `FieldChip` (a centred label) | `ChipImpl`'s `Layout`, `c.maxWidth - pad` |
| F02 | `FieldSuggestionChip` | the same |
| F03 | `FieldSplitButton` | `SplitLayout`, `c.maxWidth - gap - arrowShape` |

- **The decision and its reason.** Subtract only from a bounded maximum (`Constraints.Infinity` passes through), so a
  chip and a split button in a horizontal scroll are as wide as their content.
- Rejected: catching it at the call site — every consumer would have to know.

- AC: `KitSweepTest` loses these six lines (each in `hscroll` and `both scroll`) and stays green; a test per
  component composes it in a horizontal scroll; a killed mutant each.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldChip.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSplitButton.kt`, `field-core/src/desktopTest/kotlin/io/github/youndie/field/qa/KitSweepTest.kt`
