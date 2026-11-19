---
id: B-02
title: "Fonts: Roboto as static OFL instances, coverage and metrics pinned"
status: done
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

## Result (2026-11-19)

- `scripts/fonts.py` fetches `ofl/roboto/Roboto[wdth,wght].ttf` and its OFL from google/fonts at `2fe1e8c6`, checks both against `scripts/fonts.lock`, and cuts `roboto_light`, `roboto_regular`, `roboto_medium` and `roboto_bold` (wght 300/400/500/700, wdth 100) into `field-core/src/commonMain/composeResources/font/`, with `files/licences/roboto-OFL.txt`. A second run is byte-identical. `make fonts` runs it; it is not in the gate (network, fontTools).
- `fieldFontFamily()` (internal) loads the four through compose resources.
- `FieldFontCoverageTest` (3): the corpus is the 33 artboards; every instance draws every character in it but «→» (the prototypes' event log); the whole Russian and Latin alphabets. `FieldFontMetricsTest` (4): cap height, x-height, ascent and descent; advances per weight; static weights 300–700 with ink rising; the family laid out through compose resources at the files' advances.
- Mutant: «ж» removed from `roboto_medium`'s cmap fails both coverage tests by name (`Roboto ==> expected: <[]> but was: <[1078]>`); restored, green.
- The ABI dump gains the compiler's synthetic `$stableprop` accessors of the generated `Res`, as in mutant-ui.
- `./gradlew check` and `make check` green on the Mac. Findings in research §1.6.
