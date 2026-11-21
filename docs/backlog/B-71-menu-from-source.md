---
id: B-71
title: "The menu grows from its source over field.morph; under reduced motion it fades over overlay.fade"
status: done
priority: P1
size: S
stage: stage-5-owner
blocked_by: [B-55]
---

# B-71 — The menu grows from its source over field.morph; under reduced motion it fades over overlay.fade

- **The decision and its reason.** The owner (B-58 #18), components.json `menu` and `split-button`: a menu grows out of its source — the anchor, the combo field's line, the split button's arrow — over `field.morph`; under reduced motion it fades in over `overlay.fade`. The rest of B-41's decisions stand.
- Rejected: no entrance motion (B-41, B-18).

- AC: the menu of the menu, the combo field and the split button grows from its source's rectangle to its own over `field.morph`; frames held by a test
- AC: under reduced motion it fades over `overlay.fade` with no growth
- AC: the keyboard's focus, Escape and a press outside behave as before; a killed mutant per animation
- Anchors: `docs/backlog/B-58-owner-review-round.md`

## Done (2026-11-21)

- `GrowFromSource` (internal, `FieldMenuGrowth.kt`), the bottom sheet's pattern (B-28): a block grows from the source's rectangle to the menu's over `field.morph`, smoothstep, the menu's own block and items fade in over its last 15 %, and the growing block goes once grown. The popups' position providers record the source as they place the popup: `FieldMenu`'s anchor, the combo field, the split button's arrow (the anchor's last 44 dp, centred).
- Under reduced motion nothing grows: the menu fades in over `overlay.fade` (B-55's token).
- The keyboard's focus, Escape, a press outside and the picks are unchanged; `FieldMenuBehaviourTest`, `FieldSplitButtonBehaviourTest` and the parity tests (which draw the panels without their popups) stand.
- `MenuGrowthTest`: the menu well between its anchor and its own rectangle at 140 ms and the growing block gone at 340; none under reduced motion; the combo list from the field's start and width; the split menu from the arrow. Mutants: the source ignored, and reduced motion growing, each fail it by name.
- Not drawn: the growth past the popup's bounds where the source lies outside them — the desktop popup layer does not clip it today; a platform that clips would show the block from the popup's edge.
