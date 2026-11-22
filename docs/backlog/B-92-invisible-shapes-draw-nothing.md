---
id: B-92
title: "A shape at alpha 0 draws neither the medium's brightness nor the light"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-92 — A shape at alpha 0 draws neither the medium's brightness nor the light

Found in [B-89](B-89-look-and-motion-pass.md), F-buttons-05 and seen by eight other agents: `drawShapeLight` draws the medium's brightness (and, for an uncoloured plain shape, the light) whatever the shape's alpha, while the engine skips any primitive with alpha under 0.004. Faint plates of invisible shapes appear for about 3 s after a nearby press — text and icon buttons at rest, an off icon toggle, the segmented control's event boxes, a tooltip's action, the FAB sheet's folded handle (`#0F1418` against `#0B1014`); a fading sheet is brighter mid-fade than at rest.

- **The decision and its reason.** The light and the medium passes are scaled by the shape's alpha and skipped under the engine's 0.004, as the engine's `layer` does (D3).
- Rejected: hiding invisible shapes from the host — a fading shape must fade its light with it.

- AC: an invisible shape beside a press draws 0 px of brightness (kept test, killed mutant); a half-faded shape draws half; every golden unchanged.

## Result (2026-11-22)

- **Seen first** (a throwaway test composed as the buttons' section composes them — a filled button pressed for 96 ms
  beside a text button, an icon button, and plain shapes at `al` 0, 0.5 and 1 and a block at 0.7 — dark and light, at
  density 1 and 2; contact sheets `/private/tmp/b89-alpha/before/{dark,light}-d{1,2}.png`, numbers in the `.txt`
  beside each). The invisible plain shape under the pressed button showed the wave's rings over its outline until
  700 ms after the release (`dark-d1.txt`: 1 038 px at up+400, 398 at up+700, 0 from 1 s), the text button's outline
  until 160 ms (2 312 px); the same in the light theme and at density 2, four times the pixels.
- **The cause.** `drawShapeLight` (`field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt`)
  drew the medium's brightness on every block, ground block and plain shape, and the light on a plain shape and a
  line, whatever the primitive's `al`; only a block's light kept the engine's `al > 0.5`. The engine's `layer`
  (`reference/design-system/canvas/R5-Medium.dc.html`) skips a primitive under `al` 0.004 before anything is drawn.
- **What the engine does with `al`, read again.** Only two gates: `if (al < 0.004) continue`, and a block joins the
  light's clips only at `al > 0.5`. It does not scale the passes: it resets `globalAlpha` to 1 after the bodies and
  draws the light (at `fillA`, `edgeA`) and the medium's brightness (at 1) once per layer, over the union of the
  layer's contours. So the item's «scaled by the shape's alpha … as the engine's `layer` does» is half right: the skip
  is the engine's, the scaling is not.
- **The decision**, kept as the item states it, with its reason corrected. Both passes are skipped under `al` 0.004
  (`FieldEngineConstants.ALPHA_SHOWN`, which the engine's own port in `draw/FieldPainter.kt` now names too) and drawn
  at the shape's `al` above it; the body is skipped under 0.004 as well. The kit draws the passes per shape over its
  own body, not once per layer: a shape fading over a lit neighbour of its layer would add a second whole pass there
  (`(1 − al) · L + L`, the sheet «brighter mid-fade than at rest» of F-side-sheet-04 and the dialog's first frames),
  and at `al` the two sum to the engine's one (`(1 − al) · L + al · L`). Where a fading shape stands over the ground,
  the engine draws the whole pass from `al` 0.004 on — the plate this item removes, at any alpha but 0 — and the kit
  draws `al · L`. That is a departure while a shape fades, none at rest (`al` 0 or 1, every golden): a fading
  shape's light and brightness now fade with it instead of arriving whole at its first visible frame. A block's
  `al > 0.5` gate stays, so its light arrives at half at 0.5 instead of whole.
- **Kept test** `FadingShapeTest` (`field-core/src/desktopTest/kotlin/io/github/youndie/field/shape/`), dark at
  density 1 and light at density 2:
  - an invisible plain shape, block and line beside a pressed button (inside its light's reach and the wave's): over
    the press's 21 frames, **0 px** apart from the same scene without the shape (before the fix: 18 335 px for the
    plain shape, dark, density 1 — the first case, where the test stops);
  - the medium's brightness on a shape at `al` 0.5, from a tap sent to the host on it (no source, so no light moves;
    the test checks the ground there does not change), as a share of the same at `al` 1, over the samples where the
    whole adds at least 6 levels: **0.574** (plain) and **0.476** (block) dark, **0.525** and **0.439** light,
    bounds 0.4–0.6 (before the fix: 1.018, plain, dark);
  - the light a selected block casts on a plain shape at `al` 0.5, as a share of that at `al` 1, the shape's
    difference from the scene without it measured lit less unlit so that its body cancels: **0.536** dark, **0.540**
    light (before the fix: 0.158, dark — the whole pass less half the ground's light it hides). The shares are not exactly 0.5 because an 8-bit source-over composite of a pass over a half-mixed
    body is not linear in `al`.
- **Mutants** on `2b62757`, each after committing, the `<failure>` read from the JUnit XML, `git checkout -- <file>`:
  - the passes as they were (no skip, no scaling) — killed by all three tests (18 335 px; 1.018; 0.158);
  - the skip kept, the passes unscaled (the engine's two gates alone) — killed by both half-faded tests (1.018 and
    0.158); the invisible test passes, so the skip alone would have met the first criterion;
  - a plain shape's light unscaled (`LIGHT_FILL / al`) — killed by the light test (0.158);
  - the medium's brightness unscaled (`1.0 / al`) — killed by the medium test (1.018);
  - the skip in `drawShapeLight` removed, the scaling kept — **survived**: at `al` 0 the scaled passes draw nothing,
    and between 0 and 0.004 at most `0.004 · 0.7 · 255` ≈ 0.7 of a level. The skip (and the body's) is kept as the
    engine's `continue`, not for a difference a test can see.
- **After-frames** `/private/tmp/b89-alpha/after/` (the same sheets): the plain shape at `al` 0 and the text button
  show the pressed button's light on the ground beneath them over the press (as before, the ground's) and nothing of
  their own from up+160 on; the half-faded plain shape shows the wave at half.
- **Goldens**: every golden and reference unchanged — the gate passed with none re-recorded; the prototype's scene
  drawn by its components against the engine's own paint (`FieldLightTest`) is still 30 px apart.
- **Gate** on `2b62757`: `:field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck` green
  (413 tests, 0 failures in the JUnit XML); `:field-core:compileKotlinWasmJs :field-core:compileKotlinIosSimulatorArm64
  :field-core:compileAndroidMain` compile.
- Not verified: Android, iOS and the browser (common code only; the iOS, wasm and Android targets compile); the
  sample's sheets' fades frame by frame (the kit-level test stands for them); a phone.


## The designer's answer (2026-11-22)

The kit is right: light and wave strength are multiplied by the shape's opacity; the prototype's threshold was a simplification (`tokens.json` `layers.light`). Not a departure any more.
