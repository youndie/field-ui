---
id: B-92
title: "A shape at alpha 0 draws neither the medium's brightness nor the light"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-92 — A shape at alpha 0 draws neither the medium's brightness nor the light

Found in [B-89](B-89-look-and-motion-pass.md), F-buttons-05 and seen by eight other agents: `drawShapeLight` draws the medium's brightness (and, for an uncoloured plain shape, the light) whatever the shape's alpha, while the engine skips any primitive with alpha under 0.004. Faint plates of invisible shapes appear for about 3 s after a nearby press — text and icon buttons at rest, an off icon toggle, the segmented control's event boxes, a tooltip's action, the FAB sheet's folded handle (`#0F1418` against `#0B1014`); a fading sheet is brighter mid-fade than at rest.

- **The decision and its reason.** The light and the medium passes are scaled by the shape's alpha and skipped under the engine's 0.004, as the engine's `layer` does (D3).
- Rejected: hiding invisible shapes from the host — a fading shape must fade its light with it.

- AC: an invisible shape beside a press draws 0 px of brightness (kept test, killed mutant); a half-faded shape draws half; every golden unchanged.
