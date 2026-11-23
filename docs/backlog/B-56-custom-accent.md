---
id: B-56
title: "A custom accent from hue and chroma, lightness fitted to the ground"
status: done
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

## Result (2026-11-23)

Taken up at the owner's word to finish every open item. `FieldAccent` is a class now, no longer an enum: `Cyan`, `Amber`, `Violet` and `entries` keep their names, `FieldAccent.of(hue, chroma)` makes another, and accents are equal by their colours. A breaking change of the public API (pinned in `field-core/api/`): `ordinal`, `valueOf` and a `when` over the three without `else` are gone; the sample picks by `entries.indexOf`.

The rule, with the numbers chosen where the colour page says «about»:

- **Lightness**: 0.76 in the dark theme, 0.53 in the light (R2-Colors' words), the same hue and chroma in both. In the light theme it is lowered by 0.005 until the accent stands **4.5:1** against the ground, since text is set in the accent there and each shipped light accent stands 4.6–5.2; cyan's hue and chroma at 0.53 give 4.4 and are lowered once. The dark theme needs no fit: over 72 hues × 6 chromas (0–0.3) its accent stands at least 5.0:1.
- **Out of sRGB**: clipped per channel, as Chrome draws an `oklch()` it cannot show. The design's own light cyan, oklch(0.52 0.13 238), lies outside sRGB and its token `#0071AA` is the clipped colour; a chroma reduction would give `#0071A3`, so the rule follows the browser.
- **The fill**: the accent at 26 % over the ground per 8-bit sRGB channel, rounded, as every shipped fill is.

Held by `FieldAccentTest`: the six shipped accents come out of their OKLCH within one unit a channel, and their fills out of the accent and ground; over every 5° of hue and chromas 0–0.3, text on the fill stands at least 8.9:1 and the accent at least 4.5:1 against the ground in both themes; equality, names and refused input. `colors.muted` on a fill is not held: the shipped cyan's is already 4.35:1 (B-58 item 28).
