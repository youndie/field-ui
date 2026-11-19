---
id: B-13
title: "Icons: the 21 SVGs as generated vectors, held to their files"
status: open
priority: P1
size: S
stage: stage-1-materials
blocked_by: [B-01]
---

# B-13 — Icons: the 21 SVGs as generated vectors, held to their files

21 stroke icons on a 24 dp grid, 1.5 dp, round caps and joins (research §1.7).

- **The decision and its reason.** `scripts/icons.mjs` turns `reference/design-system/icons/*.svg` into one committed Kotlin file of `ImageVector`s (`FieldIcons.Home` …), stroked, no fills, tinted by the content colour; the gate runs it with `--check`. A selected icon takes the accent and the light, never a filled variant (the icon page's rule 7).
- Rejected: Compose resources' SVG loading, which is not on every target.

- AC: each icon matches a Chrome render of its SVG within the floor; the `--check` fails on a changed file; the five icons not on the page are included.
- Anchors: `reference/design-system/icons/`, `reference/design-system/canvas/R6-Icons.dc.html`
