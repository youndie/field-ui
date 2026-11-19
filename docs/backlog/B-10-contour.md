---
id: B-10
title: "The contour: a primitive drawn as edge and fill, squashed by press, moved by the medium"
status: done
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

## Result (2026-11-20)

- `Modifier.fieldShape(kind, radius, selected, pressed, emission, alpha, outset, followsMedium, color, edgeColor, insetTop, insetBottom)` (internal, `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt`): registers a `FieldPrim` with the host at its laid-out position, draws behind the content reading only the host's `waveFrame` (D17); still as rounded rectangles, moving as the engine's polyline with the medium's brightness clipped to the contour. Eight kinds: block, ground, disabled, plain, line, accent, accent at 30 %, divider. The host now builds the light's and the wave's images each tick, in the theme's paints.
- References: nine primitives cropped from the Principles page, unlit, both themes (`Prim_*`, `design-references.mjs`; a `--boxes` mode lists an artboard's shapes and texts to find a crop).
- `FieldShapeTest` (4): every primitive against the page (0 px but the arcs' single pixels and the disabled block, research §1.4 X6, each held at its measured size ±3); a block's edge and fill against 144 colours the engine's own `layer` paints (by kind, selection, press, theme, reduced motion; `LayerGoldens.kt`); under a tap the neighbour's drawing moves and is the engine's polyline to the pixel; a press squashes the drawing by 2 dp and leaves the 120 × 48 layout.
- Mutants: the press's sign, the edge mixed by the fill's share, still drawing under a wave, the disabled fill unmixed, no brightness under reduced motion — each fails a named test.
- The touch target: `fieldShape` never changes layout; a component's 48 dp comes from the component (its items).
- `./gradlew check` and `make check` green on the Mac.
