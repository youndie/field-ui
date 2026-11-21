---
id: B-82
title: "Menus close the way they opened"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-82 — Menus close the way they opened

The owner (2026-11-21): the menu and the combo field «hide with no animation» — the popup went the frame it was closed, after a 280 ms growth to open.

- **The decision.** A menu closes as it opened, backwards: its content fades over the first 15 % of `field.morph` and the block shrinks into the source's edge (B-77); under reduced motion the content fades over `overlay.fade`. The popup stays composed until then, no longer taking the focus, and goes with it; `returnFocus` is given back when it goes. The same for the menu, the combo field's list and the split button's menu. Rejected: a shorter exit than the entrance — the bottom sheet and the drawers close at their opening's pace, and one rule is easier to read.

- AC: `MenuGrowthTest`: 100 ms after closing the menu is still there and its block shrinking (reduced: fading, nothing growing); 500 ms after, gone. The menus' behaviour tests (keys, Escape, focus back to the opener) stand. Mutant: the popup let go at once fails it by name.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldMenuGrowth.kt`
