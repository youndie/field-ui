---
id: B-71
title: "The menu grows from its source over field.morph; under reduced motion it fades over overlay.fade"
status: open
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
