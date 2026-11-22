---
id: B-105
title: "The text field: the helper's room reserved, the line's light, the caret in the accent; the suggestions' height over `field.merge`"
status: done
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-105 — The text field: the helper's room reserved, the line's light, the caret in the accent; the suggestions' height over `field.merge`

The designer's **25**: the helper's room is always reserved and its text fades in over `overlay.fade`; nothing moves. **48**: a focused field's line lights (a source), a hovered one faintly. **43**: the caret is 2 dp in the accent where the platform lets its width be set, otherwise the system width in the accent. **29**: the search's open suggestion panel changes height over `field.merge`.

- AC: each with kept tests and killed mutants; goldens re-recorded only where the reserved helper room or the line's light moves them, each looked at and listed.

## Result

Looked at first in frames (a throwaway test, deleted: a `FieldHost` in a `FieldTheme`, breathing off, 420 × 560, a
text field with a word under it and a search bar with the sample's four devices; hover, focus, typing, a helper
arriving with an error, changing to a success, leaving; the search hovered, focused, «Ke», «y», Backspace, a letter
with no match; 16 ms frames, contact sheets and a per-frame pixel diff; dark and light at density 1, dark at density
2, dark under reduced motion), in `/private/tmp/b89-field/before/` and `…/after/`. Before: the helper pushed the word
under the field 20 dp down in its first frame and pulled it back when it went (`before/dark-d1/name-helper-in.png`
+16); a focused or hovered line lit nothing (`name-focus.png`, `name-hover.png`: 0 px under the mouse); and typing
«y» after «Ke» — three suggestions to two while the panel was open — **threw**: `ComboList` keyed its rows by place,
and since B-103 a dropped row is kept drawing from its last item, here the index 2 of a list of two
(`IndexOutOfBoundsException` in `ComboList`, the look test's first run).

**25 — the helper's room.** `FieldTextField` keeps a room of one line under the line whether there is a helper or not:
4 dp and `16 × fontScale`, so the field is 72 dp tall at font scale 1, not 52 or 72 by its helper. The helper's text
fades in over `overlay.fade` (150 ms, smoothstep) and out the same way, the leaving text drawn but out of the
semantics; a new text in place of another fades in from nothing; the colour follows the status at once, as the
prototype's `sty`. **Decided (D14):** the fade holds under reduced motion (the design's rule for a fade); a helper
longer than a line wraps and grows the room — the room is reserved for one line, not cut.

**48 — the line's light.** The text field's and the search's line is a light source (`FieldUnderline(colour, light)`,
the line's `emission`): fully while focused — open, for the search, is focused — and at 138 / 255 under a mouse, the
page's `#8A8A8A` half source against its `#FFFFFF` full one in R4-TextInputs' light mask. The focus light is the line's
own turn to the accent (160 ms), so it never lags the line; the hover's turns over `press.fade` (70 ms, the
designer's 27); under reduced motion both at once; a disabled field lights nothing. The ticks do not emit (the line's
light covers them); the combo field's line, which uses the same primitive, is unchanged. **Decided (D14):** the light
follows the focus whatever the status — an errored or successful field focused still lights in the accent, the light's
one colour; the page draws neither lit.

**43 — the caret.** Checked, not changed in look: Compose 1.12.1's `BasicTextField`, in every overload (`String`,
`TextFieldValue`, `TextFieldState`), takes the caret's colour as `cursorBrush` and no width; the width is the internal
`DefaultCursorThickness` — 1 dp in `TextFieldCursor.desktop.kt` and 2 dp in `TextFieldCursor.android.kt` (read from
foundation-desktop and foundation-android 1.12.1's bytecode); iOS (`TextFieldCursor.native.kt`) and the browser
(`TextFieldCursor.web.kt`) were not read. So, by the answer's second half, the kit keeps the platform's caret in the
accent: 2 dp on Android, 1 dp on the desktop. A caret drawn by the kit was rejected: `cmp-ui-component` §9 (B-59) — it
falls outside the field's scroll and off its letter under a `VisualTransformation`, and the fix there (the field
scrolling itself, the caret through the offset mapping) is a rewrite of both fields for a 1 dp difference on one
platform.

**29 — the suggestions' height.** `ComboList` keys its rows by the option's word (and which of equal words it is), and
an options panel (`PanelStyle.fadesContentOnly`) drops a row by fading its word over `overlay.fade` and then shrinking
its surface into the panel over `field.merge` (200 ms) — a row growing in, backwards; a word that comes grows in over
`field.merge` as B-103's rows do; the words that stay stand still. So the open panel's edge moves over `field.merge`
both ways and nothing throws. A list's or a card panel's removal (B-103: the row fades as one, then its gap closes) is
unchanged: with the gap at the panel's end, that closing drew nothing and the edge jumped a row once the word had
faded (a first try, `/private/tmp/b89-field/mid2/dark-d1/search-type-y.png`). **Decided (D14):** under reduced motion the rows change
at once, as a list's do.

| Answer | Commit | Kept test (`FieldTextFieldDesignerTest`) | Mutant | Killed by |
|---|---|---|---|---|
| 29 | `cb863d4` | «the open panel's height changes over field merge as the suggestions change» (the drawn edge, every 16 ms, both ways) | rows keyed and drawn by place again | `IndexOutOfBoundsException: Index 2 out of bounds for length 2` |
| 29 | `cb863d4` | (same) | `fadesContentOnly = false` for the options | «no jump: [197, … 197, 150, 150, 150, 149, …]» |
| 25 | `c018e3e` | «the helper's room is kept and its text fades in and out while nothing moves» | the room's `heightIn(min = 16 × fontScale)` → `0.dp` | «the room kept. Expected <72.0> … actual <56.0>» |
| 25 | `c018e3e` | (same) | `animateTo(1f, fade)` → `snapTo(1f)` | «between nothing and the whole for 0 frames: [0.0, 209.1, 209.1, …]» |
| 48 | `bb856f5` | «a focused field's line lights its ground, a hovered one faintly» (the source's strength and the lit ground under the line, field and search) | the line's `emission` → `null` | «hovered, a source ==> expected: not <null>» |
| 48 | `bb856f5` | (same) | `maxOf(focus, h × HOVER_LIGHT)` → `h × HOVER_LIGHT` | «over frames, as the line turns: [0.0, 0.0, …]» |
| 48 | `bb856f5` | (same) | the search's `.hoverable(hover, enabled)` dropped | «the search hovered ==> expected: not <null>» (Compose's text field sends no hover of its own) |
| 43 | `64e373f` | «the caret is the platform's width in the accent, in the field and the search» (density 1 and 2) | `cursorBrush = SolidColor(colors.text)` | «the caret's columns in the accent at density 1.0 (search false): [] ==> expected: <[1]> but was: <[0]>» |

**Goldens and cells.** None moved, none re-recorded. The component references are rendered with the page's light hidden
(`scripts/design-references.mjs`, `unlit`) and the parity fixtures have no `FieldHost`, so the line's light reaches
neither side: the lit page cannot be met cell by cell, and the engine's light is the kit's (D4). The reserved room adds
20 dp under a field without a helper inside cells as tall as the page's crop (80 and 84): every `FieldTextField_*` and
`FieldSearch_*` cell measures as before (0, 2, 68, 81; 0–7, 85–96), and the sample's forms place their fields at fixed
offsets, so `ScreenUnlit_S3Form_*`/`D3Form_*` are unchanged.

After (`after/`): `dark-d1/name-helper-in.png`, `-change.png`, `-out.png` and `light-d1/…` — the helper fades in over
+48…+176 and out, the word under the field still in every frame; `name-focus.png` — the halo grows with the line's
turn; `name-hover.png` — a faint halo from +80; `search-hover.png`, `search-focus.png` — the same under the search;
`search-type-y.png` — «Kettle» fades over +48…+176, its surface shrinks over +224…+400 with the panel's edge;
`search-backspace.png` — «Kettle» grows back over +16…+176; `dark-d2/` the same at twice the pixels; `dark-rm/` — the
light and the panel at once, the helper fading.

Seen, not changed:

- After the word's fade the shrink starts two frames later (+192, +208 still), the latency of every kit tween started
  by a composition (B-89 F-text-field-13).
- In the shrink's last frame the remaining row's bottom edge is drawn whole in one frame (+416), as a row growing in
  is left out until it has a height (B-89 F-list-03).
- The engine's light round a 300 × 2 line reaches its 48 dp, wider than the page's blurred 332 × 34 mask (D4).

Not verified: iOS's and the browser's caret width (their `DefaultCursorThickness` was not read; B-89 recorded 2 dp on
iOS from the source); the light, the helper's fade and the panel on wasm, iOS and Android, which were compiled only;
a real mouse and a real window (the hover was the test runtime's).

Gate on `64e373f`: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck
:sample:ktlintCheck :field-core:checkKotlinAbi --continue` — 463 tests in 115 classes in `field-core` and 32 in 7 in
`sample`, none failed (read from the JUnit XML), both ktlint checks clean, the ABI unchanged (every change is
internal); `:field-core:compileKotlinWasmJs :field-core:compileKotlinIosSimulatorArm64 :field-core:compileAndroidMain`
compile.
