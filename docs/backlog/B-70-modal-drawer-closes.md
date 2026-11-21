---
id: B-70
title: "The modal navigation drawer closes when an item is picked"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-70 — The modal navigation drawer closes when an item is picked

- **The decision and its reason.** The owner (B-58 #16), components.json `navigation-drawer`: the modal drawer closes when an item is selected; the standing one stays open.
- Rejected: a modal drawer that stayed open on a pick (B-36).

- AC: picking an item of the modal drawer calls the selection and then its dismissal, and the drawer slides out; the standing drawer does neither
- AC: by a click, which the drawer's items take from mouse, touch and keyboard alike; a killed mutant
- Anchors: `docs/backlog/B-58-owner-review-round.md`

## Done (2026-11-21)

- `FieldModalNavigationDrawer` calls `onSelect` and then `onDismiss` when an item is picked, so it slides out over `field.morph`; a disabled item does nothing, as before. The standing `FieldNavigationDrawer` has no dismissal and stays.
- The sample's drawer no longer closes itself in its `onSelect`.
- `FieldNavigationDrawerBehaviourTest`: a pick reaches the app and lets the modal go, beside the scrim and Escape. Mutant: the dismissal dropped fails it by name.
