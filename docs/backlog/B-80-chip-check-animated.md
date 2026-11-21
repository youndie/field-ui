---
id: B-80
title: "A filter chip's check comes and goes with the selection's turn"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-80 — A filter chip's check comes and goes with the selection's turn

The owner (2026-11-21): the chips should animate the icon's appearance and the change of width. The filter chip swapped layouts on selection — a centred label, then the check 8 dp in — so its width jumped by 26 dp and the check appeared in one frame, while its fill and edge turned over 160 ms.

- **The decision.** The check's place follows the selection's own turn (160 ms, smoothstep; `tw('chip', …, 160)` in the prototype): it widens from the padding's 12 dp to 8 + 24 + 6, and the check fades in and grows from 60 % to its size, clipped to its place. Under reduced motion, at once. The label still turns from 400 to 500 in one step: a static face has no weight between them (D9).
- Rejected: `animateContentSize` on the chip, which would clip the label and the shape while the width moves.

- AC: `FieldChipBehaviourTest`: 80 ms into a selection the chip is between its widths, at once under reduced motion; it widens by more than 24 dp. The chips' parity and the kit's sweep stand. Mutant: the check's place snapping fails it by name.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldChip.kt`
