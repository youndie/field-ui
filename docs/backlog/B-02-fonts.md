---
id: B-02
title: "Fonts: Roboto as static OFL instances, coverage and metrics pinned"
status: open
priority: P0
size: S
stage: stage-0-risks
blocked_by: [B-01]
---

# B-02 — Fonts: Roboto as static OFL instances, coverage and metrics pinned

The design draws everything in Roboto, variable, at weights 300, 400, 500 and 700 (research §1.6); the pages fetch it from Google Fonts.

- **The decision and its reason.** Fetch the family from google/fonts at a pinned commit, record the address and the licence file it ships under, cut static instances at the four weights with fontTools (`make fonts`), bundle them in `field-core`'s resources with the licence (D9). A coverage test holds the faces to every string the static sheets and the fixtures render, Cyrillic included; a metrics test pins ascent, descent, x-height and the advance of a sentence per weight.
- Rejected: shipping the variable file, whose `wght` axis Android ignores under API 26.
- The same files serve the reference renderer ([B-04](B-04-pixel-references-and-floor.md)).

- AC: four static faces in the resources with their licence; the coverage and metrics tests green; a glyph removed from a face fails the coverage test by name.
- Anchors: `reference/design-system/tokens.json` (`typography`), `reference/design-system/canvas/R2-Tokens.dc.html`
