---
id: B-69
title: "The dialog fades in with its scrim over overlay.fade"
status: open
priority: P1
size: S
stage: stage-5-owner
blocked_by: [B-55]
---

# B-69 — The dialog fades in with its scrim over overlay.fade

- **The decision and its reason.** The owner (B-58 #15), components.json `dialog`: the dialog appears by fading in together with its scrim over `overlay.fade` (150 ms), with no scale. The token arrives with [B-55](B-55-re-vendor-the-design.md).
- Rejected: no entrance motion (B-30).

- AC: the dialog and its scrim go from 0 to full opacity together over `overlay.fade`; frames at 0, 75 and 150 ms held by a test
- AC: no scale or offset at any frame; under reduced motion the same fade (it is already the reduced form)
- AC: focus moves in as before; a killed mutant
- Anchors: `docs/backlog/B-58-owner-review-round.md`
