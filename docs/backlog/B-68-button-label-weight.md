---
id: B-68
title: "Button labels at 500: the split button's action and the toggle button in both states"
status: done
priority: P1
size: S
stage: stage-5-owner
blocked_by: [B-55]
---

# B-68 — Button labels at 500: the split button's action and the toggle button in both states

- **The decision and its reason.** The owner (B-58 #19): every button label is `type.label`, weight 500 — the split button's action, and the toggle button on and off. The sheets' 400 was a mistake, fixed on the pages on 2026-11-21.
- Rejected: the tonal button at 400 for the split button (B-18).

- AC: the split button's action and the toggle button in both states draw their label at 500; a test reads the weight off the text layout
- AC: parity against the re-rendered Actions page within the floor
- Anchors: `docs/backlog/B-58-owner-review-round.md`

## Done (2026-11-21)

- The split button's action and the toggle button, off and on, set their label in `type.label` as it is, 500; `ButtonImpl` lost the weight parameter only the split button used.
- `ButtonLabelWeightTest` reads the three labels' weight off their text layout. Mutant: the toggle off at 400 fails it by name.
- Parity against the 2026-11-21 Actions page: the split button's resting, focused, pressed and arrow-pressed states and the toggle's off and pressed at 0 px; the pins stand.
