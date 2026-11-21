---
id: B-79
title: "A pressed control's light reaches the side sheet's surface and the bottom app bar's plate"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-79 — A pressed control's light reaches the side sheet's surface and the bottom app bar's plate

The owner (2026-11-21): pressing the side sheet's close button, «only under the card it glows»; the same on the bottom app bar. Captured in the sample: the light lay on the ground around the sheet and above and below the bar, and none on the sheet or the plate around the pressed button.

- **The cause.** The standing side sheet's surface was a Compose `background`, outside the field, so the light never reached it and it covered the ground's light under it. The bottom app bar's plate is a field shape, but with its colour given (`color = colors.surface`), and the painter lights a fill only when no colour is given. The top app bar's and the navigation bar's plates were already lit, which is the engine's (research X7: a plate «which the medium moves and the light reaches»).
- **The decision.** Both are plain shapes with the surface's default fill, so `light.fill` (0.16) reaches them as it reaches a bar's plate. Unlit, they draw as before: the parity of both stands.

- AC: `SurfaceLightTest` reads the surface 12 dp beside a pressed button — the side sheet's close, a bottom app bar's action — and finds it brighter than at rest; before the fix it did not change by a level. Mutants: each surface back as it was fails its case by name.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSideSheet.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldBottomAppBar.kt`
