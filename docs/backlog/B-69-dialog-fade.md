---
id: B-69
title: "The dialog fades in with its scrim over overlay.fade"
status: done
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

## Done (2026-11-21)

- `FieldDialog` fades in with its scrim as one layer over `FieldTokens.Field.OVERLAY_FADE_MS` (150, smoothstep); nothing scales or travels. The block's shape is drawn in its node, so the layer holds it too; only the accent line's light, which the host draws, does not fade (150 ms, a line of 2 dp).
- Under reduced motion the same fade: tokens.json's reduced form of a morph is a cross-fade of 150 ms, and this is one already.
- `FieldDialogBehaviourTest` reads the scrim on the light ground (on the dark one half the scrim is a level or two, and a first mutant survived there) at 0, 75 and 150 ms and after: the ground, between, 50 % black; the pane's bounds the same in every frame. Mutant: `field.morph`'s 280 ms instead fails it by name. The parity fixtures capture at 300 ms and stand.
- No exit motion: the dialog goes when the app stops showing it, as before.
