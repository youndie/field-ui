---
id: B-08
title: "FieldTheme: two themes, three accents, reduced motion, breathing, strings"
status: open
priority: P1
size: S
stage: stage-1-materials
blocked_by: [B-02, B-07]
---

# B-08 — FieldTheme: two themes, three accents, reduced motion, breathing, strings

Six palettes (two themes × cyan, amber, violet), the type roles, and behaviour switches.

- **The decision and its reason.** `FieldTheme(theme, accent, reducedMotion = platformReducedMotion(), breathe = true, strings = FieldStrings(), content)`: colours and type from the generated tokens; reduced motion as a property (D6); `breathe` mirrors the prototypes' own switch; accessible names of the kit's own controls (close, clear, more) in `FieldStrings`, English by default (research D13). In light theme the focus ring is the accent, in dark the text colour (the pages' `--focus`).
- Text is placed as Blink places it: a helper for the type roles' `TextStyle` that rounds the face's ascent and descent before centring the line, so `type.tab` 13/20 stops sitting 1 px under Chrome's (research §1.11).
- Rejected: a `CompositionLocal` per token; a consumer overrides a palette, not a colour.

- AC: every type role's probe of `ParityFloorTest` at 0 px through the helper; a fixture shows the six palettes; reduced motion forced in a test reaches a component; the type roles render with the bundled faces.
- Anchors: `reference/design-system/tokens.json`, `reference/design-system/canvas/R2-Colors.dc.html`
