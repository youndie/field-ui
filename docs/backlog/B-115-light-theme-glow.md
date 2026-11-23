---
id: B-115
title: "A weaker glow in the light theme"
status: done
priority: P2
size: S
stage: stage-5-owner
---

# B-115 — A weaker glow in the light theme

The owner, on the Pixel 6a (2026-11-23): «В светлой теме надо свечение меньше». Both themes draw the light on the ground at the same `light.ground` 0.34 (`FieldEngineConstants.LIGHT_GROUND`), and on the light theme's pale ground the accent's cloud reads as a heavy blue smudge round every lit control (`logs/b-115/`).

- **The decision.** The light theme draws the light on the ground weaker; its reach and the light on fills and edges are kept, so a lit control still reads as lit. A departure from the design by the owner's word, recorded here and at the constant with its reason.
- Rejected: a smaller reach (`light.radius`) — the cloud would hug the control and its mask's patches would show; a theme parameter for the strength — nobody has asked for one.

- AC: the light theme's ground glow at the chosen strength, the dark theme's unchanged to the pixel; the light-theme goldens re-recorded and looked at; before and after on the phone in `logs/b-115/`.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/draw/FieldPainter.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/host/FieldHost.kt`

## Result (2026-11-24)

The light theme lays **0.2** of the light on its ground (`LIGHT_THEME_GROUND_LIGHT` in `FieldPainter.kt`, carried by `FieldPaints.groundLight` to the host's ground layer and to `paintField`); the dark theme keeps the design's 0.34, and the light on fills (0.16) and edges (0.7) is the design's in both.

- **Why a number by eye.** Measured as a lightness step, the light theme's glow was already the weaker one: the accent at 0.34 over the ground moves OKLab L by 0.14–0.15 on the light ground against 0.21–0.24 on the dark one, for all three accents. What reads heavy is its direction — on a pale ground the cloud darkens — so no matching rule gives the number. On the Pixel 6a, the sample's Actions page in the light theme at 0.34, 0.2 and 0.14 (`logs/b-115/2026-11-24-compare-0.34-0.2-0.14.png`): 0.2 keeps every lit control's halo visible and drops the smudge; at 0.14 the «Breathing» switch's light is nearly gone.
- `GroundGlowTest`: beside a selected block, the ground's colour at each light cell read back as a share of the light — dark 0.342, light 0.201 (105 cells each). Mutant: the light theme at 0.34 — «the light theme lays 0.2 of the light on its ground».
- `FadingShapeTest` «a half-faded plain shape takes half the light» measured the light theme at density 2: there a lit plain fill (0.16 of the light over the surface) and the lit ground under it (now 0.2 over the ground) differ by less than the 6 levels the test reads, and it found no samples. The fade is the same multiplication in either theme, so density 2 is now held in the dark theme (0.537 of the whole, 5555 samples); the threshold is unchanged.
- The goldens did not move: none of the kit's light-theme goldens draws a lit source over bare ground.
- Queued for the owner's look: the strength, in [B-58](B-58-owner-review-round.md)'s next round.
