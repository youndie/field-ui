---
id: B-07
title: "Tokens generated from tokens.json, read a second time in a test"
status: done
priority: P1
size: S
stage: stage-1-materials
blocked_by: [B-01, B-03]
---

# B-07 — Tokens generated from tokens.json, read a second time in a test

`tokens.json` holds two themes, three accents per theme, semantic colours, shape, light, field, medium and its six events, type, reduced motion and the icon grid (research §1.5).

- **The decision and its reason.** `scripts/tokens.mjs` writes one committed Kotlin file; the gate runs it with `--check`; a test reads the JSON independently, recomputes the contrast pairs of the colour page and the derived colours (`accentFill`, `divider`) against their stated rule with half-to-even rounding (§1.4 X5). The engine's own constants that the tokens name (§1.3) are compared with the tokens in the same script, so a disagreement is a failing line. Settle X4: `medium.neighbor` and `medium.contour.neighbor` are either derived from the engine's falloff at a stated distance or listed as unused, with the owner's word.
- Rejected: hand-typed tokens.

- AC: the generated file regenerates byte-identically and in the layout ktlint keeps; every token reachable by name; a changed value in the JSON turns the check red; X4 has its answer in research.
- Anchors: `reference/design-system/tokens.json`, `reference/design-system/canvas/R2-Colors.dc.html`, `reference/design-system/canvas/R2-Tokens.dc.html`

## Result (2026-11-20)

- `scripts/tokens.mjs` (in the gate with `--check`) writes `field-core/src/commonMain/kotlin/io/github/youndie/field/tokens/FieldTokens.kt`: both themes' roles and semantic colours, six accent pairs, shape, `Glow` (tokens.json `light`), field, medium and its six events, the seven type roles, reduced motion, the icon grid. All internal; the public surface is the theme's ([B-08](B-08-theme.md)).
- The script holds 60 values against the engine; one known disagreement with its cause (the breath's period, 8.004 s against 8 s), which must still occur or the check fails.
- `FieldTokensTest` (5): every colour; the colour page's 22 contrast claims within 0.05; accent fills and dividers by their rules, half to even; the engine's constants; the type roles.
- X4 settled: the two neighbour tokens describe the engine's falloff, not a parameter; the kit follows the engine (research §1.4).
- Mutants: `light.radius` 49 in tokens.json fails `--check` (against the engine) and the engine test; a hand edit of the generated `muted` fails `--check` (stale) and the colour test. The divider's half-to-even rounding failed the first draft of the test itself, which used float channels.
- `./gradlew check` and `make check` green on the Mac.
