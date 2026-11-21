---
id: B-70
title: "The modal navigation drawer closes when an item is picked"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-70 — The modal navigation drawer closes when an item is picked

- **The decision and its reason.** The owner (B-58 #16), components.json `navigation-drawer`: the modal drawer closes when an item is selected; the standing one stays open.
- Rejected: a modal drawer that stayed open on a pick (B-36).

- AC: picking an item of the modal drawer calls the selection and then its dismissal, and the drawer slides out; the standing drawer does neither
- AC: by mouse, touch and keyboard; a killed mutant
- Anchors: `docs/backlog/B-58-owner-review-round.md`
