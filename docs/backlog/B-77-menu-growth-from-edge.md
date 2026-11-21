---
id: B-77
title: "A menu grows from its source's edge, not over its source"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-77 — A menu grows from its source's edge, not over its source

The owner, clicking the combo field in the sample (2026-11-21): «something odd happens». Frame by frame at 16 ms (a test capturing the popup's root): at 32 ms the growing block flashed at the list's full size, and from 48 ms it grew from the whole field, covering its label and value until about 200 ms, then slid down to the list. Both came from B-71: the source was the whole control, and before the popup was placed the block stood at the menu's own rectangle.

- **The decision.** The block grows from the edge of the source that faces the menu, a line of `shape.line` (2 dp): the field's line for the combo field, the anchor's bottom (or its top when the menu stands above) for a menu, the arrow's for the split button — so the control that opened it never disappears under it. Until the popup is placed and the source known, no block is drawn.
- Rejected: growing from the whole source, which reads as the control turning into the menu; that is the FAB's sheet's motion (B-28), where the FAB is meant to become the sheet.

- AC: frames of the combo field's opening show the field throughout and the list growing down out of its line; `MenuGrowthTest` holds the menu's and the combo list's growth under their anchor's edge. Mutant: the growth from the whole source again fails it by name.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldMenuGrowth.kt`
