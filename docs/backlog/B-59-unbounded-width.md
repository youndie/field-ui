---
id: B-59
title: "Chips and the split button throw under an unbounded width"
status: done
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

## Result (2026-11-20)

- `ChipImpl`'s centred-label layout and `SplitLayout` subtract their padding, gap and arrow only from a bounded width; an unbounded one passes through as `Constraints.Infinity`, so in a horizontal scroll each is as wide as its content (`FieldChip.kt`, `FieldSplitButton.kt`).
- `UnboundedWidthTest` composes `FieldChip`, `FieldSuggestionChip` and `FieldSplitButton` in a horizontal scroll: each composes, 48 to 400 wide, the split button at least 164. `KitSweepTest`'s six pinned lines are gone; the sweep now finds nothing.
- Mutants: either subtraction made unconditional again — each fails.
- `./gradlew check` and `make check` green on the Mac.
