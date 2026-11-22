---
id: B-95
title: "The FAB sheet's handle at the sheet's centre, whatever its width"
status: open
priority: P3
size: S
stage: stage-5-owner
---

# B-95 — The FAB sheet's handle at the sheet's centre, whatever its width

Found in [B-89](B-89-look-and-motion-pass.md), F-fab-05: `fabMorph` puts the sheet's handle at x = 179, the 390-wide prototype's constant, so a 600-wide sheet has it at 179–211.

- **The decision and its reason.** The handle stands at the sheet's centre less half its width; at 390 that is the engine's 179, so the engine's goldens hold (D3: the constant kept, derived for other widths).
- AC: the handle centred at 600 and at 390 (kept test, killed mutant); the engine's goldens unchanged.
