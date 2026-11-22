---
id: B-94
title: "An ellipsized label stays inside its box"
status: open
priority: P2
size: S
stage: stage-5-owner
---

# B-94 — An ellipsized label stays inside its box

Found in [B-89](B-89-look-and-motion-pass.md), F-tabs-06 and the chip pass: an ellipsized `FieldLabel`'s ink stands up to 2 px past its box in a tab, 3.5 dp in a 140 dp centred chip. Likely cause: the label centres by `getLineRight − getLineLeft`, which does not include the ellipsis.

- **The decision and its reason.** An ellipsized line is not shifted to centre; it starts at its box and ends inside it.
- AC: a long label in a tab and in a centred chip draws no ink past its box (kept test, killed mutant); goldens unchanged.
