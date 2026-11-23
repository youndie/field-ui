# B-89 — buttons: `button`, `button-group`, `toggle-button`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldButton` (four
styles, with an icon, disabled, loading), `FieldIconButton`, `FieldToggleButton`, `FieldIconToggleButton`,
`FieldButtonGroup` and the segmented control (`button-group`'s second form, `FieldSegmented`), 2026-11-22.

## How it was looked at

A throwaway test (deleted before committing) composed `FieldUiSample(SampleSection.Actions)` in
`runSkikoComposeUiTest` with the clock held, and wrote contact sheets of frames 16 ms apart and a per-frame pixel
diff (pixels changed by more than 6 in a channel from the frame before) to `/private/tmp/b89-buttons/`:

- **passes**: dark and light, motion and reduced motion, density 1 and 2 (`dark-mo-d1`, `light-mo-d1`,
  `dark-rm-d1`, `dark-mo-d2`, `light-rm-d2`);
- **per pass**: the area at rest for 2 s (`rest-*`); a touch press held 160 ms and released, 400 ms after, on
  Filled, Tonal, Outlined, Text, the icon button, With icon, Disabled and the group's Copy (`press-<name>-*`); the
  two toggles pressed 96 ms, twice each, turning off and on (`toggle-<name>-<k>-*`); a mouse entering and
  leaving the text button, the icon button, the icon toggle and Tonal (`hover-*`); keyboard focus on each
  (`focus-*`); Space down and up on Tonal (`key-tonal-*`); the segmented control to Week, Month, Day
  (`seg-<i>-*`); the theme switched from the header (`theme-*`);
- **a quick click** on each toggle, off and on (`quick-<k>-<mode>.png`): what a mouse click or a short tap does;
- **loading that ends**, which the sample's never does: a filled, an outlined and a text button with
  `loading` set false at three phases of the breath, motion and reduced, density 1 and 2 (`loading-end-*`), in a
  `FieldHost` in a `FieldTheme` as the sample composes them;
- a probe in `field-core` reading the host's primitives and pixels after a press (below, F-buttons-05).

What was right and stays: the filled, tonal and outlined press and release (the 70 ms squash and tint, the wave
to the neighbours, the release), the disabled button (no change pressed, 0–2 px apart besides the loading
button's light), the group (its buttons never grow together), the keyboard ring on every control and the
keyboard's press, the segmented bar's 280 ms travel and its light, the theme switch (one frame, no frame of a
wrong state), and every look at density 2, the same as at 1.

## Findings

### F-buttons-01 — a shapeless button's press block pops in and vanishes in one frame (local, fixed)

The text button, the icon button and the icon toggle have no shape at rest. A press switched their primitive to the
pressed block at once: on the first frame the whole block with its edge stood there (in the light theme a white
plate, `press-text-light-mo-d1.png` dn+16), the label turned from the accent to the text colour in the same frame,
and the press's 70 ms tween ran only over the squash and the tint. On release the block left in one frame while the
press was still easing out (the host's primitive at 16 ms after release: `k=g al=0.0 p=1.0`), and the light it had
been lighting stood one more frame with no shape under it — a blurred cloud where the button had been
(`press-text-dark-mo-d1.png` up+16, `press-icon-dark-mo-d1.png` up+16, `toggle-bell-1-dark-mo-d1.png` up+16).
The diff: the text button 3 964 px at dn+16 and 11 857 at up+32 against 0 and 452 for Tonal; the icon button
1 880 and 9 885.

The design: the Actions page draws the pressed text and icon button as the pressed block («Нажатие»); the engine
tweens a press over 70 ms (`held`) and has no shapeless button, so how the block arrives and leaves is the kit's
(D14). **Decided**: the block comes and goes with the press's own tween — its alpha is the eased press (70 ms,
smoothstep, instant under reduced motion), and the word's colour follows the same value; a hovering mouse keeps
the surface at full alpha under it as before. No new number.

### F-buttons-02 — a toggle button's selection snaps in one frame (local, fixed)

`FieldToggleButton` and `FieldIconToggleButton` turned `selected` from 0 to 1 and back in one frame. A press held
for 70 ms hid it under the press's own tint; a click shorter than that, a key, or a code change did not: the block
went from the surface to the accent edge, fill and light in one frame (`quick-1-light.png` +16, `quick-3-dark.png`
+16: the icon toggle's selected block replaced by the plate). The chip — the same block, turned selected — turns
over 160 ms as the prototype's `tw('chip' + i, s.chip[i], 160)` does, and the switch over 160 ms.

**Decided** (D14; no prototype has a toggle button): the toggle button's selection turns over the chip's 160 ms,
smoothstep, instant under reduced motion (`tw` without `keep`). The icon toggle keeps its block while the
selection eases out, and its icon's colour follows. Queued for the owner with the other D14 motion.

### F-buttons-03 — a loading button's contour snaps back when loading ends (local, fixed)

While loading, the contour breathes out to 2 dp (`1 + sin(t · 5.236 − π/2)`). The engine's loading always ends at
3.6 s, three whole breaths, where the breath is 0; the kit's ends when the caller says, at any phase, and the
contour jumped from up to 2 dp to 0 in one frame (`loading-end-900-mo-d1.png` ld+48 → end+16; the diff 17 301 px at
end+16 of which the swell is part, 68 944 at density 2).

**Decided** (D14): from wherever the breath stands when loading ends, it eases to 0 over `field.morph` (280 ms,
smoothstep) — the morph token the kit uses for its other shape changes; the swell still leaves at once. Under
reduced motion the breath is 0 throughout and nothing changes.

### F-buttons-04 — a text-style button shows nothing of its loading (local, fixed)

`FieldButton(style = Text, loading = true)` stayed invisible: its shape is drawn only pressed or hovered, and an
invisible primitive emits no light (`emits` needs `al ≥ 0.05`), so there was no breath, no light and no pulse on
it — only the bar, when a `progress` is given (`loading-end-*-mo-d1.png`, «Txt»). components.json `button`:
«загрузка: контур дышит до 2 dp», for every style; the icon button already shows its surface while loading.
**Decided**: a loading text button shows its surface as a hovered one does, breathing and lit, as the icon
button does.

### F-buttons-05 — an invisible shape takes the medium's brightness (reported: `shape/`)

After any press near them, the text button, the icon button, an off icon toggle (and the segmented control's
invisible event boxes) show a faint plate of their own outline while the wave passes, up to about 3 s
(`press-icon-dark-mo-d1.png` up+112 … up+400, `press-text-dark-mo-d1.png` up+32 … up+400, the «( )» rings at the
neighbours at up+48 … up+96). Probe (`field-core`, a host of 400 × 200): the icon button's centre is `#0B1014` at rest,
`#0F1418` 400 ms after a release, `#0C1115` at 1 s, back at 3 s, while its primitive is `k=g al=0.0`.

Cause: `drawShapeLight` (`field-core/.../shape/FieldShape.kt`) draws the medium's brightness clipped to the outer
contour (and, for a plain `g` with no colour, the light) whatever the primitive's `al`; the engine's `layer` skips a
primitive with `al < 0.004` entirely. A one-line guard there would fix every invisible shape in the kit; it is shared
code, so it is reported.

### F-buttons-06 — the light is a frame behind a source that turns at once (reported: `host/`)

Under reduced motion every press turns its block in one frame, as it should, and the light round it arrives a
frame later: the diff is 3 722 px at dn+16 (the block) and 8 553 at dn+32 (the light), the same on release
(`press-*-dark-rm-d1.diff.txt`, all eight). Where the source disappears, its light stands one frame with nothing
under it (`press-text-dark-rm-d1.png` up+16). With motion the sources now fade (F-buttons-01), which hides it here;
under reduced motion and for any source switched in one frame it stays. The host computes the light on its tick
after the primitive changed (`FieldHostState.put` wakes the clock; the drawn frame still holds the last tick's
images), as B-85 found for a moving source.

### F-buttons-07 — hover on a shapeless control is a cut (reported: a look the design does not draw)

The surface under a hovering mouse arrives and leaves in one frame on the text button, the icon button and the icon
toggle (`hover-*`: 3 792, then 3 938 px on leaving; the icon 1 862 and 1 862). D18 decided what hover shows, not
how it moves; tweening it would be a kit-wide choice (chips, rows, menu items and the bars' icon buttons hover the
same way), so it is not decided here.

**Fixed by [B-107](../../docs/backlog/B-107-hover-fab-and-bar-overflow.md)** (the designer's 27): the surface and every shapeless control's hover tint come and go over `press.fade`.

### F-buttons-08 — the sample's loading button cannot be stopped (reported: `sample/`)

The Actions section's «Loading» button loads for ever with a looping bar: a viewer can never see a loading end
(the swell, F-buttons-03), and the demo cannot be stopped — the class of B-78. The sample is not this group's file.

## Fixes

Each fix is in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldButton.kt`, held by
`FieldButtonMotionTest` (`field-core/src/desktopTest/.../components/`), which reads what the host draws — the
primitive's alpha, selection and outset frame by frame — after a real touch (`performTouchInput`). Each test was run
red against the code before its fix, and each mutant was run after its commit, read from the JUnit XML, and reverted.

| Finding | Commit | Kept test | Mutant (after the commit) | Killed |
|---|---|---|---|---|
| F-buttons-01 | `085ffb0` | `a shapeless button's press block comes and goes over the press, not in one frame` | the text button's `alpha = if (shapeless && !plate) shown else 1f` → `alpha = 1f` | yes: «t: the block's alpha steps by 1.0 in a frame» |
| F-buttons-02 | `e7fe586` | `a toggle button's selection turns over 160 ms on a quick click` | the turn's `tween(TOGGLE_TURN_MS, …)` → `tween(0, …)` | yes: «l: the selection steps by 1.0 in a frame» |
| F-buttons-03 | `9a3965d` | `a loading button's contour eases back when loading ends`; `FieldButtonBehaviourTest`'s loading test now reads the outset after the ease | `if (from > 0f && !reduced)` → `if (from > 5f && !reduced)` (no ease) | yes: «the contour steps by 1.999 dp in a frame» |
| F-buttons-04 | `ee83416` | `a loading text button shows its surface, breathing and lit` | `plate = hovered \|\| (loading && enabled)` → `plate = hovered` | yes: «the surface shows ==> expected 1.0 but was 0.0» |

**After-frames**, looked at, beside the before-frames in `/private/tmp/b89-buttons/before/`:

- F-buttons-01: `after-01/press-text-light-mo-d1.png` — the block fades in over dn+32 … dn+80 and out over
  up+48 … up+96, its word turning with it, and no cloud of light without a shape at up+16; the text button's diff at
  dn+16 is 92 px (was 3 964) and at release no frame above 10 156 spread over five frames (was 11 857 in one).
  `after-01/toggle-bell-1-dark-mo-d1.png`: the icon toggle turned off eases out. Under reduced motion
  (`after-01/press-*-dark-rm-d1`) the block is instant, as it must be, and F-buttons-06's one-frame light remains.
- F-buttons-02: `after-02/quick-1-light.png`, `after-02/quick-3-dark.png` — the selection turns over 160 ms. A
  click still shows the press's tint first and then the turn, with a lighter frame between (+64 … +112) where the
  70 ms press has eased out and the 160 ms turn has not yet caught up: the engine's chip, which the number comes
  from, does the same (`q1 = max(s, 0.9 · p)` over the same two tweens).
- F-buttons-03: `after-03/loading-end-*-mo-d1.png` — the contour comes back over 280 ms. The light still goes
  out in one frame at the end, as the engine's `e = max(press, loading · 0.6)` does.
- F-buttons-04: `after-04/loading-end-600-mo-d2.png` — «Txt» stands on its surface while loading, breathing and
  lit. When loading ends its surface leaves in one frame, as the icon button's always has and as hover does
  (F-buttons-07); not changed here.

## Gate

`LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue`
at `ee83416`, read from the JUnit XML: `field-core` 252 cases in 93 classes, `sample` 16 cases, no failure, none
skipped; ktlint clean. No goldens moved (`FieldButtonTest`, `FieldToggleButtonTest` and the screens' parity green),
and the public API is unchanged, so no `updateKotlinAbi`.

## Not verified

- wasm and iOS were not run; the changes are common code with no platform branch.
- The findings were read in the test runtime on the desktop JVM only, never in a window (B-89's rule).
- F-buttons-07 and F-buttons-08 are not fixed; F-buttons-05 and F-buttons-06 need shared code (`shape/`, `host/`).
