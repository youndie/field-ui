---
id: B-91
title: "An overlay's surfaces take no light from the page beneath it"
status: done
priority: P1
size: M
stage: stage-5-owner
---

# B-91 — An overlay's surfaces take no light from the page beneath it

Found in [B-89](B-89-look-and-motion-pass.md), F-side-sheet-05: a selected control under a modal side sheet lights the sheet's surface as a glowing square (the sample's «Breathing» switch beside the sheet's close button; 7 063 px of the sheet change with the switch on against off). The same holds for every overlay drawn in the host: the dialog, the bottom sheet, the drawer, the snackbar, menus.

- **The decision and its reason (D14).** A shape inside an overlay (a modal's surface and what it holds) takes light only from sources inside the same overlay; the page's light stops at the overlay's surface as at an opaque sheet. The design draws overlays only over a dark scrim and is silent on light under them; a light that shines through a sheet reads as a defect.
- Rejected: dimming the page's light under the scrim only — the sheet's own surface would still glow.
- Not in this item, queued for the owner in B-58: whether a press inside a modal sends its waves through the page under the scrim (F-side-sheet-06, F-dialog-06).

- AC: the side sheet, the dialog and the bottom sheet over a lit page: their surfaces unchanged by a page source turned on (a kept test with a killed mutant); the page's own light unchanged; goldens unchanged.

## Result (2026-11-22)

- **Seen first** (`OverlayLightTest`'s frames before the fix, `/private/tmp/b89-host/b91-before/`): a page block
  under each overlay's surface, selected or not, the overlay open over it. With the block selected the side sheet's
  surface showed a glowing square at its place (`side-sheet-on.png`), as did the dialog's and the bottom sheet's; the
  surface's pixels differed in **17 961** (side sheet), **16 765** (dialog), **14 784** (bottom sheet), **13 403**
  (modal drawer) and **7 077** (snackbar) px between the page source on and off.
- **The cause.** The host had one light, every source's, and every shape drew it: a surface over a source could not
  hide it.
- **The decision**, as the item states it (D14). An overlay marks its content with `FieldOverlay`
  (`field-core/src/commonMain/kotlin/io/github/youndie/field/host/FieldHost.kt`), which gives it a `FieldLayer`; a
  shape reads the layer it stands in and registers in it (`shape/FieldShape.kt`). The host fills, besides the page's
  light, a light of its own for each overlay with a source in it, from those sources alone (`FieldHostState.fillLights`,
  a `LightLayer` each, with the page's spare-image rotation), and a shape in an overlay draws that light, or none
  (`lightImage(layer)`). Nothing else changed:
  - the page's light is every source's, an overlay's included, as before: the ground round an overlay and the page's
    shapes beside it are lit as they were;
  - the medium is the screen's one (D5) and its brightness is drawn from the page's images on every shape, an
    overlay's too; whether a press in a modal sends its waves under the scrim stays queued in B-58, as the item says.
- **Marked as overlays**: the modal side sheet, the dialog, the bottom sheet, the modal navigation drawer, the
  snackbar, and the menus: `FieldMenu`'s panel (`MenuPanel`) and the option list every other menu-like popup draws
  (`ComboList`: the combo field's, the split button's and the search's suggestions). Each marking wraps the component's
  outermost layout in `FieldOverlay { … }` and nothing else (the diff without whitespace is the wrapper and its import;
  ktlint re-wrapped six lines that the extra indent pushed past 120). Not marked, and not listed by the item: the FAB
  menu's items and the tooltips, which stand beside their source rather than over the page.
- **Kept test** `OverlayLightTest` (`field-core/src/desktopTest/kotlin/io/github/youndie/field/components/`): for the
  side sheet, the dialog, the bottom sheet, the modal drawer and the snackbar, the surface's pixels (2 px in from its
  edge) with the page's source beneath on and off — **0 px apart** for each; the page's light (`host.light.alpha`) the
  same with the side sheet open and closed; beside the snackbar, which has no scrim, a page block in the source's reach
  is lit (more than 1 000 px apart from the source off) and drawn the same with the snackbar shown and not.
- **Mutants**, each after committing, the `<failure>` read from the JUnit XML, `git checkout -- <file>`:
  `FieldOverlay` providing no layer — killed (four cases, the numbers above); an overlay's shapes drawing the page's
  light in `lightImage` — killed (the same four); the page's shapes drawing no light — killed (the snackbar case: the
  block beside unlit); the marking removed from the side sheet, the dialog, the bottom sheet, the snackbar and the
  drawer, one at a time — each killed by its own case only. The menus' marking has no pixel test: their panels are
  popups, which the test's single-root capture does not reach.
- **After-frames** `/private/tmp/b89-host/b91-after/` (`side-sheet-on.png`, `dialog-on.png`, `bottom-sheet-on.png`,
  `drawer-on.png`, `snackbar-on.png`): no square on any surface; the ground's light still shows round the snackbar.
- **Goldens**: every golden and reference unchanged — the gate passed with none re-recorded.
- **Gate** on `260b030`: `:field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck`
  — 389 tests in `field-core` and 16 in `sample`, none failed; `:field-core:compileKotlinWasmJs
  :field-core:compileKotlinIosSimulatorArm64 :field-core:compileAndroidMain` compile.
- **B-05's bench** (`:field-core:frameBench`) draws the engine's scene through the painter, without the host, so neither
  B-90 nor B-91 is in its path; it was run before (`7fdff71`) and after (`d553c0b`) as the brief asks, and differs by
  this Mac's noise only (the breathing frame's work p95 is red in both, as in B-05's own runs).

Before:

| Scenario | frames | medium p50 | light p50 | images p50 | compute p50 | compute p95 | record p50 | record p95 | work p95 | raster p50 | raster p95 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| breathe | 160 | 0.000 | 0.110 | 0.078 | 0.201 | 0.265 | 0.198 | 0.297 | 0.551 | 9.840 | 10.296 |
| breathe-light-layer | 160 | 0.001 | 0.113 | 0.083 | 0.208 | 0.246 | 0.109 | 0.156 | 0.396 | 9.645 | 10.717 |
| tap | 480 | 0.358 | 0.193 | 0.091 | 0.665 | 0.846 | 0.272 | 0.369 | 1.184 | 12.798 | 14.099 |
| wake | 480 | 0.242 | 0.188 | 0.070 | 0.520 | 0.606 | 0.237 | 0.286 | 0.882 | 12.520 | 13.790 |
| swell | 480 | 0.089 | 0.211 | 0.079 | 0.397 | 0.504 | 0.236 | 0.288 | 0.798 | 13.201 | 14.610 |
| control | 480 | 0.374 | 0.222 | 0.067 | 1.673 | 1.856 | 0.239 | 0.305 | 2.125 | 13.032 | 15.096 |

- control: work p95 rose by 0.940 ms over tap for a 1.000 ms busy wait — the harness sees it
- verdict: breathe p95 0.551 ms against 0.5 — red
- verdict: breathe-light-layer p95 0.396 ms against 0.5 — green
- verdict: worst wave p95 1.184 ms against 2 — green

After:

| Scenario | frames | medium p50 | light p50 | images p50 | compute p50 | compute p95 | record p50 | record p95 | work p95 | raster p50 | raster p95 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| breathe | 160 | 0.000 | 0.099 | 0.065 | 0.172 | 0.267 | 0.146 | 0.360 | 0.617 | 8.788 | 11.927 |
| breathe-light-layer | 160 | 0.001 | 0.093 | 0.046 | 0.144 | 0.204 | 0.071 | 0.121 | 0.327 | 8.126 | 9.029 |
| tap | 480 | 0.301 | 0.159 | 0.063 | 0.539 | 0.657 | 0.204 | 0.277 | 0.903 | 10.587 | 11.795 |
| wake | 480 | 0.191 | 0.153 | 0.059 | 0.414 | 0.473 | 0.183 | 0.221 | 0.687 | 10.150 | 10.964 |
| swell | 480 | 0.070 | 0.172 | 0.049 | 0.300 | 0.402 | 0.173 | 0.209 | 0.602 | 10.707 | 11.898 |
| control | 480 | 0.299 | 0.176 | 0.051 | 1.537 | 1.670 | 0.183 | 0.225 | 1.867 | 10.575 | 11.959 |

- control: work p95 rose by 0.964 ms over tap for a 1.000 ms busy wait — the harness sees it
- verdict: breathe p95 0.617 ms against 0.5 — red
- verdict: breathe-light-layer p95 0.327 ms against 0.5 — green
- verdict: worst wave p95 0.903 ms against 2 — green

- **Cost of an overlay's light**: while an overlay holds a source (the modal drawer always does: its selected item's
  bar), the host fills a second light over its whole bounds at each tick and draws its image — on the desktop the
  breathing fill is about 0.1 ms (the bench's `light p50`) and its images under 0.1 ms. Not measured on a phone.
- Not verified: Android, iOS and the browser (common code only; the iOS, wasm and Android targets compile); the sample's
  own «Breathing» switch under the sheet (the sample's screens belong to a parallel worktree; the kit-level test stands
  for it); the menus' popups.
