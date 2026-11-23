# B-89 — app-bars: `top-app-bar`, `bottom-app-bar`, `toolbar`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldTopAppBar`
(`FieldTopAppBar.kt`), `FieldBottomAppBar` and `FieldToolbar` (`FieldBottomAppBar.kt`), 2026-11-22, desktop JVM on
the Mac.

## How it was looked at

One throwaway test in `sample` (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact
sheets of every 16 ms frame, a per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before,
with the changed box) and the plate's colour 2 dp beside the pressed target, to `/private/tmp/b89-app-bars/before/`
(each pass's `log.txt`):

- **the sample as it is**: `FieldUiSample(SampleSection.Navigation)` in a 1280 × 900 px window, breathing switched off
  by its header switch (on in the light pass). Passes: dark by the mouse at density 1 (`sample-dark-d1-mouse/`) and 2
  (`sample-dark-d2-mouse/`), light by touch (`sample-light-d1-touch/`), «Reduced motion» on (`sample-rm-dark-d1-mouse/`),
  a phone's window of 390 × 844 in light by touch (`sample-narrow-light-d1-touch/`). Steps: the window (`window.png`,
  `window-bottom.png`), each bar at rest (`top-rest`, `bottom-rest`, `toolbars-rest`), the top bar's Search hovered
  and pressed 320 ms and released (`top-search-hover`, `top-search-press`), the bottom bar's Search, Delete and FAB, the
  toolbar's Edit and More, the vertical toolbar's Search and Edit (each `-hover` by the mouse, `-press`), Tab through
  the whole window 60 times with a shot of every bar button focused (`focus.png`), and last the top bar's Menu, whose
  release opens the modal drawer (`top-menu-press`).
- **a lab as an app composes them**: a `FieldHost` on the ground in a `FieldTheme` (breathing off): a top bar with a
  back button and an action whose `scrolled` follows a scrolling column under it, a bar without a navigation button,
  one with a long title and five actions, a large one with buttons and a large one with a long title, a bottom bar
  with six actions and the FAB, a toolbar of seven actions with one disabled. Passes: `lab-dark-d1`, `lab-light-d1`,
  `lab-dark-d2`, `lab-rm-dark-d1` (reduced motion), `lab-narrow-dark-d1` (260 dp wide), `lab-narrow-light-d2`,
  `lab-fontscale2-dark-d1` (font scale 2). Steps: at rest (`lab-rest.png`), the column wheeled under the bar and back
  and dragged by touch (`scroll-under`, `scroll-back`, `scroll-drag`), presses by mouse and touch on the top bars'
  back, more and long bar's last action, the large bar's back, the bottom bar's last action and FAB, the toolbar's
  first and last (`lab-*-press`, `lab-*-hover`), Tab 24 times with a shot of each focused button (`focus.png`).

What holds, looked at in every sheet and read from the logs. The design draws a small and a large top bar, no centred
or medium one and no collapse: the small bar is 56 tall, its title 56 in after a navigation button and 16 without
(B-65), centred on the 54 dp row; the large bar 112 with its title's 40 dp line at 62. A long title ends in an
ellipsis on one line in both. The line turns accent over `field.morph` once the column under it is scrolled, the
change starting on the scroll's first frame and visible from the fifth (smoothstep), done in 240 ms, and back the same
way (`lab-dark-d1/scroll-under.png`, `scroll-back.png`, `scroll-drag.png`); under reduced motion it turns in the first
frame (`lab-rm-dark-d1/log.txt`). Pressed, every button of the three bars draws the page's pressed block, its wave
and its light, and the light reaches each bar's plate around it, as B-79 made it (the plate 2 dp beside a held button
from 22/29/34 to 28/50/60 in dark, 251/252/253 to 219/234/242 in light; `sample-*/log.txt`), and leaves with the
release's tween; under reduced motion the press is instant. The bottom bar is 72, its actions from 8 in and 48 apart,
its FAB of 48 16 from the end; the toolbar a capsule 56 across with 12 at either end, a row or a column; the pressed
block at a capsule's end stays inside its edge (`lab-dark-d2/lab-toolbar-tadd-press.png`). On the bottom bar and the
toolbars a mouse tints the button by `--press` at 8 % and the keyboard's ring stands on its shape's edge
(«Наведение», «Фокус»); a disabled toolbar action is skipped by Tab. Both themes draw the same geometry in their
colours; density 2 draws everything exactly twice (the sample's Menu 96 px for 48 dp at 56, 542; its title at 160 px for 80 dp).

## Findings

### F-app-bars-01 — the top bar's buttons show nothing under a mouse, and their focus ring stands off the shape (local)

A mouse over the top bar's navigation button or an action changes no pixel: `top-search-hover` and `top-menu-hover`
in every mouse pass, `lab-back-hover`, `lab-long-more2-hover` (`lab-back-hover.png`: the arrow under the pointer for
160 ms, nothing drawn). The same `FieldIconButton` on the bottom bar or a toolbar is tinted under the pointer
(`lab-toolbar-tsearch-hover.png`, `sample-dark-d1-mouse/bottom-delete-press.png` after the release). Focused from the
keyboard, the top bar's buttons draw the off-bar ring, 3 dp outside a 44 dp shape that is not drawn, reaching the
bar's line, where the other bars draw it on the shape's edge (`lab-dark-d1/focus.png`, `tab5 Back`, `tab6 More`,
`tab7 Menu` … against `tab15 BSearch`).

- The cause: `FieldTopAppBar` does not provide `LocalFieldBar`, which `FieldBottomAppBar` and `FieldToolbar` do (B-34),
  so its buttons take the off-bar look: a hover plate of the surface on a plate of the surface, which shows nothing.
- The design: R4-Navigation draws the hover («Наведение, desktop») and the focus («Фокус») of the buttons on the
  bottom bar and the toolbar and none on the top bar; D14, the top bar's buttons are the same buttons on a bar's
  surface and take the same look.
- Local: `FieldTopAppBar.kt`.

### F-app-bars-02 — at font scale 2 the large title runs out of its bar, cut by the line and the next screen (local)

At font scale 2 the large bar stays 112 while its title's line is 80 at 62: the title runs 30 dp past the bar's bottom,
the bar's line is drawn through its letters and whatever stands under the bar covers their lower half
(`lab-fontscale2-dark-d1/lab-rest.png`: «Devices» and «A large title …» cut through; `log.txt`:
`heading 'Devices' … 380..460` in a bar ending at 430).

- `cmp-ui-component` §9: a fixed height grows only when its text needs it, so at scale 1 nothing moves.
- Designed here (D14): the large bar is at least 112 and as tall as its title needs, 62 above the title's line and 10
  below (112 − 62 − 40, the design's own room), so at scale 1 it is 112 as drawn.
- The small bar's 28 dp line at scale 2 is 56 in a 54 dp row: the line box is cut by 2 dp, no glyph (the sheet shows
  «Devices» whole); left as it is.
- Local: `FieldTopAppBar.kt`.

### F-app-bars-03 — with more actions than room, targets shrink under 48, vanish or are covered by the FAB (reported: a look the design does not draw)

Each bar lays its actions in a plain `Row`, so when they and the rest do not fit, Compose squeezes the last ones:

- the top bar at 260 dp with a navigation button and five actions: the title gets no width at all (`heading … size=0`,
  not even an ellipsis) and the last action is 16 dp wide, its icon cut and its pressed block a sliver
  (`lab-narrow-light-d2/lab-rest.png`, `lab-long-more2-press.png`; `lab-narrow-dark-d1/log.txt`: `More2 244..260`);
- the bottom bar at 260 dp with six actions: the FAB stands over the fifth action, hiding it and taking its clicks, and
  the sixth is 12 dp wide past the FAB (`lab-narrow-light-d2/lab-bottom-home-press.png`; `BCreate 196..244`,
  `BHome 248..260`);
- the toolbar at 260 dp with seven actions: the capsule ends at the window's edge and the actions past it are 0 wide,
  unreachable (`lab-narrow-light-d2/lab-rest.png`; `TAdd 0×0`).

At the design's widths and the sample's (390, three actions) none of this shows. The design draws no bar with more
actions than room and no overflow (`top-app-bar`, `bottom-app-bar`, `toolbar` in components.json and R4-Navigation),
and every answer changes what the kit draws: an overflow «More» menu of the actions that do not fit (Material's), a
row of actions that scrolls sideways under its own edge, or the limit written in the KDoc for the app to keep. The
owner's call; until then a target out of reach is the app's to avoid. Not fixed here.

**Fixed by [B-107](../../docs/backlog/B-107-hover-fab-and-bar-overflow.md)** (the designer's 40 (a)): actions given as a list of `FieldBarAction` that do not fit go into an overflow menu.

## Fixes

Both in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldTopAppBar.kt`, held in
`FieldTopAppBarBehaviourTest`; after-frames from the same throwaway test in `/private/tmp/b89-app-bars/after/<pass>/`.
No golden or reference moved: `FieldTopAppBarTest` (rest, scrolled, large, both themes) passes unchanged, as neither
fix changes a bar at rest at font scale 1. No public API changed.

### F-app-bars-01 — the top bar's buttons take the bar's look (`25d9fd8`, `982f62e`)

`FieldTopAppBar` provides `LocalFieldBar` to its navigation button and its actions, as the bottom bar and the toolbar
do: a mouse tints the button by `--press` at 8 %, the keyboard's ring stands on the shape's edge.

- Test `the bar's buttons are tinted under a mouse and ringed on their edge`: for the navigation button and an action,
  a column 12 dp into the target changes in at least 20 of 31 pixels under the mouse; focused, the column on the
  shape's edge changes, the one 2 dp outside the target does not.
- Mutants: the actions' `LocalFieldBar provides false` — killed (`a mouse over the button tints it: 0 px of 31
  changed`); the navigation button's — killed (`Menu under a mouse is tinted: 0 px of 31 changed`).
- After: `after/lab-dark-d2/lab-back-hover.png` (the back button tinted from the first frame under the pointer),
  `after/lab-dark-d1/focus.png` (`tab5 Back`, `tab6 More`, `tab7 Menu`, `tab8 Search` ringed on the edge as `tab15
  BSearch` is), `after/sample-dark-d1-mouse/top-search-hover.png`.

### F-app-bars-02 — the large bar grows with its title (`9ecb7c5`)

The large bar is `heightIn(min = 112)`, its title padded 62 above and 10 below (`LARGE_TITLE_BOTTOM`, the design's
112 − 62 − 40) instead of offset by 62 in a fixed 112; the line follows the bar's bottom. At scale 1 the bar is 112
and the title where it was; at scale 2 the bar is 152 with the title's 80 dp line whole above it.

- Test `at font scale 2 the large bar grows to hold its title`: the title's line is taller than 40, stands 62 from
  the bar's top and 10 above its bottom.
- Mutant: the large bar back to `height(112)` — killed (`the title's line grows with the font scale: 40.0`: the fixed
  bar squeezes the line it used to let run out).
- After: `after/lab-fontscale2-dark-d1/lab-rest.png` («Devices» and «A large title …» whole, each above its line).

## Gate

`LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue`
on the branch's head (`9ecb7c5`): green, 329 tests and 0 failures read from the JUnit XML, ktlint clean.

## Not looked at

- **The wasm and iOS samples**: only the desktop JVM in the test runtime.
- **A scroll-hiding bar**: the design has none, the kit has none, so there is nothing to look at.
