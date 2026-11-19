---
id: B-11
title: "Light: sources, the breathing cloud mask, shares on ground, fills and edges"
status: done
priority: P0
size: M
stage: stage-1-materials
blocked_by: [B-10]
---

# B-11 — Light: sources, the breathing cloud mask, shares on ground, fills and edges

Selected, switched-on, pressed and loading blocks are light sources (`tokens.json` `light.sources`); their accent falls on the ground at 0.34, on neighbours' fills at 0.16 and on their edges at 0.7, cut by clouds that breathe every 8 s (research §1.3).

- **The decision and its reason.** The host fills the port's light buffer each frame and draws it as the engine does: over the ground, then clipped to fills, edge rings and lines per layer. The draw is the one [B-05](B-05-frame-cost.md) measured to fit: a layer of its own over the still scene, drawn by `paintField(lightOnly = true)`'s passes (research D17). The static sheets' glow and noise (X1, X2) are **not** drawn by default; the kit draws the engine's look, and the question whether the drop-shadow joins the kit is queued for the owner's round ([B-58](B-58-owner-review-round.md)).
- Rejected: porting `feTurbulence` for the static look; the tokens name the engine (D4).

- AC: the buffer matches the goldens; a selected tab lights its neighbours' edges in the order and shares of the engine; the breath period is 8 s; reduced motion freezes the mask; the glow is queued in [B-58](B-58-owner-review-round.md) with a side-by-side of kit and sheet.
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html` (`light`, `layer`), `reference/design-system/canvas/R3-Flow.dc.html`, `reference/design-system/tokens.json` (`light`)

## Result (2026-11-20)

- The host's `drawBehind` draws the light image at `light.ground` under everything it holds; `fieldShape` records the body into a `GraphicsLayer` (padded by the medium's swing, since a picture is culled to its size) from `drawWithCache`, which reads `waveFrame`, and from `onDrawBehind`, which reads `lightFrame`, draws the light at `light.fill` clipped to a block's fill, at `light.edge` clipped to its edge ring (even-odd) and to lines, and the medium's brightness clipped to the contour — the engine's `layer` passes, per shape (research D17).
- `FieldLightTest` (3): the prototype's own scene built from components against the engine's `paintField` over the same host state, 30 px apart, all at the ends of radius-1 lines and bars (arc against polyline), held at that size ±3; under reduced motion the mask stands still and a source still lights, otherwise it breathes; a second of breathing ticks the light ten times and records no body.
- Mutants: the fill's share swapped for the edge's, the ring filled non-zero, a source lighting itself, the body reading the light's frame — each fails a named test.
- The static sheets' glow (research §1.4 X2) is not drawn; queued in [B-58](B-58-owner-review-round.md) for the owner beside the running kit.
- `./gradlew check` and `make check` green on the Mac.
