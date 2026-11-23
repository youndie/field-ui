---
id: B-115
title: "A weaker glow in the light theme"
status: open
priority: P2
size: S
stage: stage-5-owner
---

# B-115 — A weaker glow in the light theme

The owner, on the Pixel 6a (2026-11-23): «В светлой теме надо свечение меньше». Both themes draw the light on the ground at the same `light.ground` 0.34 (`FieldEngineConstants.LIGHT_GROUND`), and on the light theme's pale ground the accent's cloud reads as a heavy blue smudge round every lit control (`logs/b-115/`).

- **The decision.** The light theme draws the light on the ground weaker; its reach and the light on fills and edges are kept, so a lit control still reads as lit. A departure from the design (research D13: the code is primary), recorded with its reason.
- Rejected: a smaller reach (`light.radius`) — the cloud would hug the control and its mask's patches would show; a theme parameter for the strength — nobody has asked for one.

- AC: the light theme's ground glow at the chosen strength, the dark theme's unchanged to the pixel; the light-theme goldens re-recorded and looked at; before and after on the phone in `logs/b-115/`.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/draw/FieldPainter.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/host/FieldHost.kt`
