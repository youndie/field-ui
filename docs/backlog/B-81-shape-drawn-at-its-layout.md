---
id: B-81
title: "A shape is drawn at this frame's layout, so a slider's line keeps its ends under a drag"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-81 — A shape is drawn at this frame's layout, so a slider's line keeps its ends under a drag

The owner (2026-11-21): the slider's main line changed — leftwards while the value went down, rightwards while it went up. Measured on every frame of a drag: the line's far end stood at 360 dp at rest, 355 while dragging left and 365 while dragging right — one frame's travel of the finger.

- **The cause.** A field shape drew the prim built in composition from the node's position and size, which placement writes into state; they reach the prim only at the next composition. A shape whose size changes every frame — the inactive part of the line, from the knob to the end — was drawn from this frame's start with last frame's width. Any shape resizing each frame had it; the line's far end made it visible.
- **The decision.** Drawing builds its prim from the node's size as laid out now (the draw cache is rebuilt on every size change) and its position as placement wrote it in the same frame; the prim the host reads for the light and the medium still follows composition.

- AC: `FieldSliderBehaviourTest` reads the line's ends on each of 70 frames of a drag left then right: within 1 dp of their rest. Every desktop test of the kit (244) stands. Mutant: drawing the composed prim again fails it by name.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt`
