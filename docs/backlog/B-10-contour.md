---
id: B-10
title: "The contour: a primitive drawn as edge and fill, squashed by press, moved by the medium"
status: open
priority: P0
size: M
stage: stage-1-materials
blocked_by: [B-04, B-06, B-09]
---

# B-10 — The contour: a primitive drawn as edge and fill, squashed by press, moved by the medium

Every block of the kit is one primitive kind of the engine's scene: `n` (fill and edge), `o`, `x` (disabled), `g`, `l` (line), `a` and `h` (accent), `v` (divider) (research §1.3).

- **The decision and its reason.** A `Modifier.fieldShape(kind, radius, selected, pressed, emission, …)` that registers the primitive with the host and draws behind content: the outer polygon in edge colour, the inner (inset `edge.width`) in fill colour, both from the port's `pts`; colours mixed toward `accentFill` and accent by selection and press as `layer` does; the medium's brightness clipped to the contour. Without motion (no host, reduced motion, no wave) it draws a `RoundRect` pair, matching the static sheets within the floor.
- Rejected: a `Shape` per component; the medium needs every vertex.

- AC: each kind matches its static reference within the floor in both themes; under a wave the drawn polygon is the golden's within 0.05 dp; press squashes by `field.press`; the touch target stays `touch.min` whatever the shape.
- Anchors: `reference/design-system/canvas/R2-Principles.dc.html`, `reference/design-system/canvas/R5-Medium.dc.html` (`pts`, `layer`)
