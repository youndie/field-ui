# B-89 — side sheet: `side-sheet`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldSideSheet` and
`FieldModalSideSheet` (`FieldSideSheet.kt`), components.json `side-sheet` («ширина 256, не шире 320, высота окна»,
«заголовок 48, линейка 2, строки 48», «модальный или рядом с содержимым»), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held before `setContent`,
wrote contact sheets of 16 ms frames, a per-frame log (pixels changed by more than 6 in a channel from the frame
before, with the changed box; the sheet's bounds by its `paneTitle`; the focused node; the checkbox's state, the
rows' clicks) to `/private/tmp/b89-side-sheet/before/`:

- **the sample as it is**: `FieldUiSample(SampleSection.Containment)` in a window of 1280 × 900 dp, the page scrolled
  to «Overlays», the modal sheet opened by the «Side sheet» button and drawn in the sample's overlay slot
  (`sample-<pass>/`, the right 560 dp of the window; `frames-<step>/` the sheet's corner at full size). Steps: open
  (`open`), four Tabs (`tabbed`), a press held on the checkbox and let go (`press-check`, with `-diff-N.png` the
  difference from rest × 8), a press held on the close button and let go off it (`press-close`), Escape
  (`escape`), a tap on the scrim (`scrim-close`), the close button (`close-button`), the checkbox tapped at +64 of
  the exit (`leaving-tap`), the focused checkbox given Space at +48 of the exit (`leaving-key`), the opener tapped
  half way out (`reopen-mid`), the standard sheet's close button held (`press-standard`), and with the header's
  «Reduced motion» on, open and close (`rm-open`, `rm-close`). Passes `dark-d1-mouse`, `light-d1-touch`,
  `dark-d2-mouse`.
- **a lab as an app composes it** (`lab/`): a `FieldHost` in a `FieldTheme` (breathing off), an «Open» button that
  is the sheet's `returnFocus`, a selected `FieldSwitch` where the sheet will stand, and the modal sheet with rows
  (`FieldButton`s) and a checkbox. Cases: twelve rows in a screen 400 tall, wheeled and swiped (`long-*`); screens
  320, 240 and 180 wide (`narrow-*`); a row tapped where it stands at +64 of the exit, Enter on a focused row at +48
  of the exit, six Tabs and six Shift+Tabs, and the focus on closing (`leaving-*`); the covered switch on against
  off, dark and light (`under-*`); density 2 open and close (`d2-*`); reduced motion (`rm-*`).

What holds, looked at in every sheet: the slide in from the end over `field.morph` with the scrim's 50 % black
fading with it, smoothstep both ways (`sample-dark-d1-mouse/open.png`, `escape.png`: the sheet's left 1277 → 1024 dp
over +48…+304, back over +32…+256; the scrim pixel 0b1014 → 05080a and back); the close button and the header's end
off screen while the sheet's end is (the slide, not a late button: `frames-open/0208.png`); a press on the checkbox
or the close button sending its wave and light over the sheet's surface (`press-check-diff-6.png`,
`press-close-diff-6.png`; B-79 holds on the modal sheet as well); Escape, the scrim and the close button each
closing it; a tap on the fading scrim reaching nothing under it (`reopen-mid`: the opener under the scrim does not
reopen it); a tap on the sheet staying the sheet's; the focus moving in onto the holder after the first frame, Tab
going on to the close button and the rows; both themes; density 2 doubling every size (`sample-dark-d2-mouse/open-last.png`,
`lab/d2-*.png`); in windows narrower than 256 the sheet taking the window's width and sliding from its end
(`lab/narrow-240-open.png`, `narrow-180-open-last.png`). The side sheet takes no drag and the design draws none, so
there is no spring for a grab to cancel.

## Findings

### F-side-sheet-01 — a leaving modal sheet's rows still answer taps and keys (local)

While the sheet slides out, its content keeps its input: a row tapped where it stands at +64 of the exit is clicked
and takes the focus (`lab/log.txt` `leaving` `tap`: `clicks=10`, focus `row0` from +96 to +288), Enter on a focused
row at +48 clicks it (`after key: clicks=20`), and in the sample Space on the focused «Only nearby» at +48 of the
exit toggles it (`sample-dark-d1-mouse/log.txt` `leaving-key`: `check=On` → `Off` at +114, the sheet half out). The
close button tapped during the exit calls `onDismissRequest` again.

- `cmp-ui-component` §4 Overlays: «its actions stop answering as the exit starts»; the bottom sheet's `c5b72dc`
  for the same class.
- Local: `FieldSideSheet.kt` (`FieldModalSideSheet`).

### F-side-sheet-02 — the focus stays trapped in the leaving sheet until its slide ends (local)

The trap (`onExit = { cancelFocusChange() }`) holds while the sheet leaves, and `returnFocus` is asked only when the
sheet leaves the composition, 288 ms after `open` went false: through the exit the focus stays on the sheet's
close button or row (`sample-dark-d1-mouse/log.txt` `escape`: focus `node213`, the close button, until +240;
`lab/log.txt` `leaving` `tap` and `close-focus`: the opener is focused at +304, the ring drawn from +320,
`lab/d2-close.png`). Every key of those 288 ms goes to the leaving sheet (F-side-sheet-01).

- The dialog's and bottom sheet's rule (`78b2339`): back to the opener as it goes, not once it has gone.
- Local: `FieldSideSheet.kt`.

### F-side-sheet-03 — content taller than the window is cut at its bottom, out of reach (local)

The rows stand in a plain `Column` from 60 dp down: in a screen 400 tall, rows 7…12 of twelve are cut or laid past
the edge, a wheel and a finger's swipe over the sheet move nothing (`lab/long-open-last.png`, `long-swipe-last.png`;
`lab/log.txt` `wheel`, `swipe`: `changed=0` every frame; row 12's bounds empty), and a Tab onto a row below the
edge focuses what cannot be seen. The standard sheet's content is the same `Column`.

- components.json `side-sheet`: «высота окна» — the sheet is the window's height, so its rows must scroll in it;
  the bottom sheet's `a71b217` for the same class.
- Local: `FieldSideSheet.kt` (`SheetInside`).

### F-side-sheet-04 — under reduced motion the sheet and its scrim cut in one frame (local)

With reduced motion on, the modal sheet and the scrim appear and go in a single frame
(`sample-dark-d1-mouse/rm-open.png`, `log.txt` `rm-open`: 14 413 px at +32, then 0; `rm-close`: 4 720 px at +32,
then 0; `lab/rm-*.png`). The sheet's motion is a morph (the KDoc: «slides in from the end over `field.morph`»), and
the design's reduced-motion rule for a morph is `reducedMotion.morph`: «cross-fade, 150 ms» (tokens.json), which the
bottom sheet and the FAB follow (`FieldTokens.ReducedMotion.MORPH_CROSSFADE_MS`).

- Design: tokens.json `reducedMotion.morph`. The KDoc's «at once under reduced motion» was a D14 choice the design's
  own rule already answers.
- Local: `FieldSideSheet.kt`.

### F-side-sheet-05 — the light of a selected control under the modal sheet draws on the sheet (reported: host/ light)

A selected control covered by the modal sheet still lights the sheet's surface at its place, with a square of its
body: the sample's header «Breathing» switch draws a glowing patch at the sheet's top right, by the close button
(`sample-dark-d1-mouse/open-last.png`, `frames-open/0208.png`, `0272.png`; `sample-light-d1-touch/escape.png` +64;
`sample-dark-d2-mouse/open-last.png`). The lab proves its source: the same frame with the covered switch on and off
differs in 7 063 pixels on the sheet in dark and 7 468 in light, all round the switch's place
(`lab/under-Dark-diff.png`, `lab/under-Light-on.png`). Nothing on the sheet is selected there.

- The class of B-79/B-83 turned over: light reaching a surface it should not. The light mask is the host's and
  knows no layer: a surface over a source cannot hide it. The same would hold for the dialog and the bottom sheet
  (not composed in this pass).
- Reported: `host/` (the light mask), with the overlays' order as its input.

### F-side-sheet-06 — a press in the modal sheet sends its wave across the covered page (reported: host/ medium; a look the design does not draw)

A press on the sheet's checkbox or close button moves the edges of the page under the scrim with the same rings
(`sample-dark-d1-mouse/press-check-diff-6.png`: rings over «TEXT INPUTS» and its rule left of the sheet's edge;
`press-close-diff-6.png`). One medium per screen (D5) carries it there; the design draws no modal over the field, so
whether a modal surface stops the medium is the owner's.

- Reported: `host/` / `engine/` medium, a look the design does not draw.

### F-side-sheet-07 — Tab stops at the last control, and Shift+Tab at a holder that draws nothing (reported: a kit-wide focus decision)

In the open sheet Tab goes close button → rows → checkbox and then stays on the checkbox (`lab/log.txt` `leaving`
`tab 4…6: check`; sample `after Tab 2…4: Only nearby`); Shift+Tab goes back to the close button and then onto the
focus holder the sheet moves the focus into on opening, which draws no ring, and stays there (`shift-tab 4…6:
node313`). The trap cancels the exit instead of wrapping round, and the holder is a Tab stop. The dialog and the
bottom sheet move the focus in onto the same holder with the same trap (`FieldDialog.kt`, `FieldBottomSheet.kt`
`78b2339`), so changing the side sheet alone would make the three overlays differ.

- `cmp-ui-component` §4 Keyboard: «every focusable surface draws the ring, or Tab moves blind».
- Reported: one decision for every modal overlay (wrap round, and a holder that leaves the Tab order once the focus
  has moved on).

## Not raised

- The scrim swallowing taps while it fades is the kit's (the bottom sheet does the same) and reaches nothing under
  it, which is right.
- In a window narrower than the sheet's 256 there is no scrim left to tap; Escape and the close button remain. The
  design's sheet is a desktop one (components.json «desktop»).
- The sample passes no `returnFocus` (known), so after closing it the focus is nowhere (`focus after escape: -`).

## Fixed

Each in `FieldSideSheet.kt`, with a kept test in `FieldSideSheetBehaviourTest` and a mutant killed after the commit
(the one line changed, the aimed test run, its `<failure>` read in the JUnit XML, the file checked out again):

| Finding | Commit | Kept test | Mutant | Killed by |
|---|---|---|---|---|
| F-side-sheet-02 | `ebdea77` | the focus goes back to the opener as the sheet starts to leave, not once it has gone | no `returnFocus?.requestFocus()` as `open` turns false | that test and «the focus moves in, stays in, and goes back to the opener» |
| F-side-sheet-01 | `9bbe2a7` | a leaving sheet's rows answer no tap and no key | the leaving pointer filter consumes nothing | «a tap on a leaving row: expected 1 but was 2» |
| F-side-sheet-01 | `9bbe2a7` | (same) | the leaving key filter returns `false` | «Enter on a leaving row: expected 1 but was 2» |
| F-side-sheet-03 | `2f40f8a` | rows taller than the window scroll under the rule, by the wheel and by the focus | no `verticalScroll` | «row11 is not displayed» |
| F-side-sheet-03 | `2f40f8a` | `KitSweepTest` (the standard sheet in a vertical scroll) | `boundedHeight` hands the unbounded constraint on | «SideSheet \| vscroll \| … Vertically scrollable component was measured with an infinity maximum height» |
| F-side-sheet-04 | `8a5f8f2` | under reduced motion the sheet fades in and out where it stands over 150 ms | a tween of 0 ms under reduced motion | «not yet all there 64 ms in: 0.184 → 0.333 → 0.333» |
| F-side-sheet-04 | `8a5f8f2` | (same) | the slide kept under reduced motion | «where it stands, no slide: expected 544 but was 770» |

No public API changed (`returnFocus` was already a parameter of `FieldModalSideSheet`), so no `updateKotlinAbi`.
The goldens `FieldSideSheet_{Modal,Standard}_{Dark,Light}` pass unchanged with the rows in a scroll.

### After

The same two scratch tests, re-run on `8a5f8f2`, to `/private/tmp/b89-side-sheet/after/`:

- F-side-sheet-01: `after/lab/log.txt` `leaving`: the row tapped at +64 of the exit and Enter at +48 leave
  `clicks=00` (before `10`, `20`); `after/sample-dark-d1-mouse/log.txt` `leaving-key`: «Only nearby» stays `On`
  through the exit (before `Off` at +114).
- F-side-sheet-02: `after/lab/log.txt` `leaving` `tap`: the opener is focused from the first frame of the exit
  (before from +304); the sheet still slides out over the same frames (`after/lab/leaving-tap.png`).
- F-side-sheet-03: `after/lab/long-swipe-last.png` — a finger's swipe scrolls the twelve rows under the rule to
  row 12 and the checkbox (before nothing moved); `long-open.png` the rows from 60 down as before.
- F-side-sheet-04: `after/sample-dark-d1-mouse/rm-open.png`, `rm-close.png`, `after/lab/rm-open.png`,
  `rm-close.png` — the sheet and the scrim fade in and out over ~150 ms where the sheet stands (before one frame).
  In the middle of the fade the sheet's block is brighter than at rest (`after/lab/rm-close.png` +64…+112,
  `rm-open.png` +96…+128) and settles over ~50 ms after it: the block's medium brightness is not scaled by its
  alpha, the known `shape/` defect («shapes with alpha 0 still drawing the medium's brightness»); the bottom
  sheet's reduced-motion fade shares it. The kept test does not compare the mid-fade frame with the ground for that
  reason.
- Everything else as before: the slide and scrim with motion, the press's wave and light on the modal and the
  standard sheet (`after/sample-dark-d1-mouse/press-check*.png`, `press-standard-frame-6.png`), both themes,
  density 2, the narrow windows; F-side-sheet-05…07 unchanged (`after/lab/under-*`: 7 063 and 7 468 px).

## Not verified

- The browser, iOS and Android: not run; the changes are common code with no platform part.
- The lab's wheel case sent the wheel without moving the mouse onto the sheet first and scrolled nothing in
  either phase; the wheel is proved by the kept test, which moves onto the sheet first.
- A real touchscreen or trackpad: only the test's touch and mouse injection.
- A screen reader: only the semantics tree was read (focus and `paneTitle`). No overlay of the kit has a semantics
  Dismiss action (`cmp-ui-component` §9); not raised here, as it is the same for the dialog and the bottom sheet.
- The dialog and the bottom sheet were not composed: F-side-sheet-05 and -07 are said to hold for them from the code.

## Gate

On `8a5f8f2` with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck --continue` — 307 tests (291 in `field-core`, 16 in `sample`), none
failed or errored (read from the JUnit XML); both ktlint checks clean.
