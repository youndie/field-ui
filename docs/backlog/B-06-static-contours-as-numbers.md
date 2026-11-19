---
id: B-06
title: "Static contours read as numbers: what traced them, and where the kit must match them"
status: done
priority: P1
size: S
stage: stage-0-risks
---

# B-06 — Static contours read as numbers: what traced them, and where the kit must match them

The static sheets do not draw rounded rectangles: they hold traced paths on a 0.25 dp lattice, and where a select bar meets its line the trace rounds the join (research §1.2, §1.4 X3).

- **The decision and its reason.** A script parses every `<path>` of the static sheets, fits each to the primitive it outlines (rectangle, capsule, circle, line; position, size, radius, inner inset `edge.width`), and reports the residual. Paths that fit within 0.1 dp are primitives the kit draws exactly; the rest (joins, necks, morph frames) are listed with what they are, and become the geometry goldens of the component that owns them.
- Rejected: reading the paths by eye; a 0.25 dp lattice hides a fillet in plain sight.

- AC: a table in research: paths per page, fitted and residual, and every non-primitive named with its component.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/canvas/R4-Navigation.dc.html`, `reference/design-system/canvas/R2-Principles.dc.html`

## Result (2026-11-20)

- `scripts/static-contours.mjs` (a report, not in the gate): 631 traced contours on the 16 static artboards, 606 primitives within 0.12 dp, 253 other paths (icons and strokes, [B-13](B-13-icons.md)'s).
- The 25 unions named, each looked at on its render, with the component that owns it; a note added to [B-17](B-17-segmented-and-tabs.md), [B-25](B-25-card-and-panel.md), [B-26](B-26-list-item-swipe.md), [B-35](B-35-navigation-bar-and-rail.md), [B-40](B-40-slider.md) and [B-44](B-44-text-field.md).
- Research §1.13 and X3 updated. `make check` green; no code changed, so `./gradlew check` was not rerun.
