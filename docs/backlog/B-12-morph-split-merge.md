---
id: B-12
title: "Morph, split and merge: size and radius tweens, and the neck between containers"
status: open
priority: P1
size: M
stage: stage-1-materials
blocked_by: [B-10]
---

# B-12 — Morph, split and merge: size and radius tweens, and the neck between containers

A shape changes size and radius over `field.morph` 280 ms (circle to rectangle, FAB to sheet); containers — cards and list panels only (`field.merge.scope`) — split over 240 ms and merge over 200 ms with a neck whose width follows `field.neck.rule` (provisional).

- **The decision and its reason.** Port the engine's `neck` and the swipe prototype's gap logic, held to goldens from `R5-Swipe`; morph as a smoothstep tween of the primitive's rectangle and radius, as `tw`. Under reduced motion a morph is a 150 ms cross-fade and a split has no neck (`reducedMotion`).
- Rejected: Compose's `animateBounds` alone, which moves the box but not the contour.

- AC: the neck's width at each gap equals the golden; a FAB morphs into a sheet with the fill turning from accent to surface over the last 40 %; reduced motion shows no neck.
- Anchors: `reference/design-system/canvas/R5-Swipe.dc.html`, `reference/design-system/canvas/R5-Fab.dc.html`, `reference/design-system/tokens.json` (`field`)
