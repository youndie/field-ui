---
id: B-75
title: "The split button's and the combo field's menus open above where there is no room below"
status: wip
priority: P1
size: S
stage: stage-5-owner
---

# B-75 — The split button's and the combo field's menus open above where there is no room below

Found in the browser after the first review round (B-58): at the window's bottom edge the split button's menu lay over the button itself, since its popup only ever stands below and the window pushed it back up. The combo field's list has the same position provider. `FieldMenu` already turns above its anchor (B-41), which the owner accepted for menus (B-58 #18).

- **The decision and its reason.** Both stand below their source as before where they fit; where they do not, they stand above it with the same gap — the split button's menu 6 dp over the arrow's shape, the combo field's list 6 dp over the field — and grow from the same source (B-71).
- Rejected: leaving the window to clamp the popup, which covers the control that opened it.

- AC: a split button and a combo field at the window's bottom open their menu above them, its bottom 6 dp over the arrow's shape and over the field; in the middle of the window, below as before
- AC: a killed mutant
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSplitButton.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldMenu.kt`
