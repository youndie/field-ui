---
id: B-93
title: "A scroll that starts on a control does not press it"
status: open
priority: P2
size: S
stage: stage-5-owner
---

# B-93 — A scroll that starts on a control does not press it

Found in [B-89](B-89-look-and-motion-pass.md), F-card-07, F-list-05, F-nav-drawer-09: a finger starting a scroll on a card, a list row or a drawer item presses it for about 100 ms (squash, accent fill, the words' colour) before the scroll takes over; across a modal drawer the item under the finger stays pressed through the drag and is picked on lift.

- **The decision and its reason.** `fieldClickable` shows a press inside a scrollable container only after the platform's tap timeout, as Compose's own `clickable` does for touch, and a press that turns into a drag past the slop is cancelled, not clicked. A mouse press shows at once.
- Rejected: per-component delays — every clickable shares `fieldClickable`.

- AC: a touch drag starting on a card in a scroll shows no press frame and clicks nothing; a still tap presses and clicks; a mouse press shows at once (kept tests, killed mutants).
