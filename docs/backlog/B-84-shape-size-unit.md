---
id: B-84
title: "Shapes drawn at half their size on a screen of density 2"
status: done
priority: P0
size: S
stage: stage-5-owner
---

# B-84 — Shapes drawn at half their size on a screen of density 2

The owner (2026-11-21), right after B-81: «everything is crooked» in the running kit. Every block, line and fill was drawn at half its laid-out size on the Mac's Retina screen and in the browser.

- **The cause.** B-81 took the drawing's size inside `drawWithCache` as `size`, meaning the draw scope's pixels; in that function a local state named `size`, already in dp, shadows the scope's, and was divided by the density again. At density 1, where every test ran, the two agree.
- **The decision.** `this.size`, named. The slider's drag test runs at densities 1 and 2.
- **Why the gate missed it.** Every desktop test of the kit runs at density 1; only the sample's real window and the browser are at 2. The density-2 case is now in the test that holds B-81.

- AC: the slider's line keeps its ends over 70 frames of a drag at density 1 and at 2. Mutant: the bare `size` again fails it at density 2 by name.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt`
