---
id: B-13
title: "Icons: the 21 SVGs as generated vectors, held to their files"
status: done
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

## Result (2026-11-20)

- `scripts/icons.mjs` (in the gate with `--check`) checks each SVG against the icon rules and writes `field-core/src/commonMain/kotlin/io/github/youndie/field/icons/FieldIcons.kt`: 21 public `ImageVector`s (`FieldIcons.Home` …, the five the page does not show included), paths verbatim, circles and the rounded rectangle as the same outlines. `FieldIcon(icon, contentDescription, modifier, tint = FieldTheme.colors.text)` draws one at 24 dp.
- References: every icon rendered by Chrome at 24 and 72 px (`Icon_*`, 42).
- `FieldIconsTest` (2): every SVG has its icon; every icon against Chrome, 13 at 0 px and the rest held at their measured anti-aliasing difference ±2 (research §1.7).
- Mutants: a stroke of 1.75, butt caps, a dot of the wrong radius — each fails.
- `./gradlew check` and `make check` green on the Mac.
