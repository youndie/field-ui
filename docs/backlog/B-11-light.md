---
id: B-11
title: "Light: sources, the breathing cloud mask, shares on ground, fills and edges"
status: open
priority: P0
size: M
stage: stage-1-materials
blocked_by: [B-10]
---

# B-11 — Light: sources, the breathing cloud mask, shares on ground, fills and edges

Selected, switched-on, pressed and loading blocks are light sources (`tokens.json` `light.sources`); their accent falls on the ground at 0.34, on neighbours' fills at 0.16 and on their edges at 0.7, cut by clouds that breathe every 8 s (research §1.3).

- **The decision and its reason.** The host fills the port's light buffer each frame and draws it as the engine does: over the ground, then clipped to fills, edge rings and lines per layer. The draw is the one [B-05](B-05-frame-cost.md) measured to fit. The static sheets' glow and noise (X1, X2) are **not** drawn by default; the owner sees the kit beside the sheet in the review round and decides whether the drop-shadow joins the kit (research D14).
- Rejected: porting `feTurbulence` for the static look; the tokens name the engine (D4).

- AC: the buffer matches the goldens; a selected tab lights its neighbours' edges in the order and shares of the engine; the breath period is 8 s; reduced motion freezes the mask; the owner's decision on the glow, taken beside the running kit, is recorded.
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html` (`light`, `layer`), `reference/design-system/canvas/R3-Flow.dc.html`, `reference/design-system/tokens.json` (`light`)
