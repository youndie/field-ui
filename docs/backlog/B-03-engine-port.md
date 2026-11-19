---
id: B-03
title: "Engine: a 1:1 common-code port of the event engine, held to Node goldens on every target"
status: done
priority: P0
size: L
stage: stage-0-risks
blocked_by: [B-01]
---

# B-03 — Engine: a 1:1 common-code port of the event engine, held to Node goldens on every target

The three `r5` prototypes share one engine (research §1.3): the medium's impulses and grid, the contour polylines, the light buffer with its cloud mask, the tweens. Everything that moves in the kit is that engine's output.

- **The decision and its reason.** `scripts/engine-goldens.mjs` extracts the shared script from the vendored `R5-Medium.dc.html` untouched, runs it in a Node `vm` with a stub canvas and a fixed clock, and writes goldens: `fillGrid` after scripted impulses (each event of §1.3), `med` at sample points, `pts` of rounded rectangles, lines and circles under a wave and under press, the light buffer before drawing (`L` and the cloud alpha) at three breath times, `tw` curves. The Kotlin port in `io.github.youndie.field.engine` (D3) keeps every constant named and the order of the sums, and is tested against the goldens on JVM, Native and wasm. The gate runs the script with `--check`.
- Rejected: hand-written expectations; the hash `fract(sin(…)·43758.5453)` and the clamps make a port wrong in ways no hand-picked value shows.
- Not covered: drawing (the contour [B-10](B-10-contour.md), the light [B-11](B-11-light.md)); the scenes (each component builds its own primitives).

- AC: goldens regenerate byte-identically; the port matches them on three targets within 1e-9 for the grid and 1e-6 dp for vertices, or a tolerance the item states with its cause; a mutant in each of the hash, the noise, the ring, the local term, the light falloff and the smoothstep fails a named test.
- Anchors: `reference/design-system/canvas/R5-Medium.dc.html`, `reference/design-system/canvas/R5-Swipe.dc.html`, `reference/design-system/canvas/R5-Fab.dc.html`

## Result (2026-11-19)

- `scripts/engine-goldens.mjs` (in the gate with `--check`) writes `MediumGoldens.kt`, `ContourGoldens.kt`, `LightGoldens.kt` and `TweenNoiseGoldens.kt`: 30 medium snapshots, 48 contours (six primitives × four squashes, still and waving), four light frames over the prototype's own `scene` (dark and light theme, three accents, three breath times, one under a wave), three tween curves, 40 hash and noise points.
- The port: `FieldEngineConstants` (every constant named, with its token where there is one), `FieldMedium` (`wave`, `prune`, `fill`, `med`), `contourPoints`, `FieldLight` with `LightPrim`, `FieldTween`, `fieldHash`, `fieldNoise`. All internal.
- `EngineGoldenTest` (5) green on the JVM, the iOS simulator and wasm in the browser: the medium and every light alpha byte exactly; vertices and noise within 1e-9 (worst 7.3e-12). Research §1.10.
- Mutants: hash, noise, ring, local term, light falloff, smoothstep, corner step — each fails a named test; an equivalent corner mutant is recorded in research.
- `./gradlew check` and `make check` green on the Mac.
