---
id: B-56
title: "A custom accent from hue and chroma, lightness fitted to the ground"
status: open
priority: P3
size: S
stage: stage-6-later
---

# B-56 — A custom accent from hue and chroma, lightness fitted to the ground

The colour page states the rule behind the three accents: hue and chroma are chosen, lightness follows the ground, about 0.76 in dark and 0.53 in light; the fill is the accent at 26 % over the ground.

- **The decision and its reason.** Only if the owner asks: `FieldAccent.of(hue, chroma)` computing both themes' accent and fill by the rule, held to the three shipped accents within one unit per channel and to the contrast floor.
- Rejected: building it before anyone needs it.

- AC: the three shipped accents are reproduced by the rule; a custom one keeps text-on-fill at 4.5:1.
- Anchors: `reference/design-system/canvas/R2-Colors.dc.html`, `reference/design-system/tokens.json` (`color.rules`)
