# B-89 — divider-scrollbar: `divider`, `scrollbar`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldDivider` and
`FieldSectionHeader` (`FieldDivider.kt`) and `FieldVerticalScrollbar` (`FieldScrollbar.kt`), 2026-11-22, desktop JVM
on the Mac.

## How it was looked at

One throwaway test (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets of
every 16 ms frame, a per-frame pixel diff of the sheet's region (pixels changed by more than 6 in a channel from the
frame before, with the changed box) and, for the scrollbar, the thumb read from the pixels in every frame (its columns
and rows inside the 8 dp lane, the mean colour, the colour at its core) beside the scroll states' values, to
`/private/tmp/b89-divider-scrollbar/before/` (each pass's `log.txt`):

- **the sample's scrollbar**: `FieldUiSample(SampleSection.Navigation)` in a 1280 × 900 px window, the page scrolled
  to «Scrollbar» (a 352 dp column of twenty 28 dp lines beside the bar, 200 dp tall). Passes: dark by the mouse at
  density 1 (`sample-bar-dark-d1/`) and 2 (`sample-bar-dark-d2/`, a 640 × 450 dp window), light by the mouse
  (`sample-bar-light-d1/`), the header's «Reduced motion» on (`sample-bar-rm-dark-d1/`), light and dark-d2 by touch
  (`sample-bar-touch-light-d1/`, `sample-bar-touch-dark-d2/`). Mouse steps: rest, the pointer onto the thumb
  (`hover`), pressed and held still (`press`), dragged 3 dp a frame for 30 frames (`drag`), released, left, three
  wheel notches over the content (`wheel-content`), two over the bar (`wheel-bar`), a press above the thumb
  (`track-click`), a drag that starts on the track below it (`track-drag`), the theme switched from the header
  (`theme-switch`); `context-*.png` the group around it. Touch steps: a drag of the thumb 3 dp a frame for 28 frames
  (`touch-drag`), a tap on the track (`touch-tap-track`).
- **the sample's dividers and headers**: `SampleSection.Containment` scrolled to «Divider and section header», in dark
  and light at density 1 and dark at 2 (`sample-dividers-*/`): at rest, and «Restore» of the list above pressed so its
  wave runs across the «Carousel» and «Divider and section header» rules and the divider (`wave-restore.png`); the
  navigation drawer's «Sections» header while its selected item's light moves from «Home» to «Search»
  (`sample-drawer-header-*/select-search.png`); the phone screens of `SampleSection.Screens`, the settings screen's
  dividers and headers under the wave of its theme switch (`screen-desktop-list-*/phones.png`,
  `phone-settings-wave.png`), and the desktop list screen's detail card with its scrollbar
  (`screen-desktop-list-*/context-rest.png`).
- **a lab as an app composes it**: a `FieldHost` of 900 × 700 dp in a `FieldTheme` (breathing off), a 280 dp column in
  a `verticalScroll` beside `FieldVerticalScrollbar`, 300 dp tall; under it two `FieldSectionHeader`s (one longer than
  its 420 dp column) and two `FieldDivider`s (one inset 16). Passes `lab-dark-d1`, `lab-light-d1`, `lab-dark-d2` and
  `lab-font2-dark-d1` (font scale 2). Steps: scrolled to the end (`to-end`), the content shrunk to 600 while scrolled
  (`shrink-600`), to 290 so it fits (`shrink-fits`), grown to 1000 (`grow-1000`) and to 100 000 (`grow-100000`), the
  24 dp thumb of that dragged 2 dp a frame (`long-drag`), a content of 301 (one pixel to scroll) and its thumb dragged
  (`short-301`, `short-drag`), the headers and dividers (`headers.png`, `whole.png`). And a lazy column of rows of 24
  and 160 dp wheeled a notch every other frame for 72 frames (`lab-lazy-uneven-dark-d1/wheel.png`).

What holds, looked at in every sheet and read from the logs. **The scrollbar**: 4 dp of the line at rest (x 4..7 of
the probe, the lane's start), 8 under the mouse from the frame after the pointer enters (`hover.png`), 8 of the accent
and lit while dragged, back to 4 when the pointer leaves; after a touch drag it is 4 again, no hover left on
(`sample-bar-touch-light-d1/log.txt`). Its length is the share that shows (200 of 560: 71 dp), at least 24 dp at
100 000 (`grow-100000`), 299 of 300 at one pixel to scroll (`short-301`), at density 2 exactly twice (8/16/48 px,
`lab-dark-d2/log.txt`). The wheel over the content glides it with the content, frame by frame, in the same frame
(`wheel-content`). A press above the thumb pages back, below it pages on (`track-click`, `touch-tap-track`); a drag
that starts on the track moves the thumb from where it stands (B-46's «a drag anywhere on it»). It vanishes when the
content fits and comes back when it grows; while the content shrinks at its end the thumb stays at the bottom and
grows upward. Both themes draw the same geometry in their colours (`sample-bar-light-d1/hover.png`); reduced motion
changes only the light's breath (`sample-bar-rm-dark-d1/`). A lazy column's thumb moves on monotonically, faster over
short rows than long ones, as its length is estimated from the rows that show (B-46; `lab-lazy-uneven-dark-d1/log.txt`).
**The divider** is 1 dp (2 px at density 2) of `color.divider`, static, inset where it is given an inset; **the section
header**'s rule carries a passing wave as the engine's line does (`wave-restore.png`: the «Carousel» rule swells under
«Restore»'s wave; `phone-settings-wave.png`: «Theme» and «Network»), and takes the light of a selected neighbour; its
text ends in an ellipsis when it is longer than its column (`lab-*/headers.png`).

## Findings

### F-divider-scrollbar-01 — at font scale 2 the section header's rule runs through its words (local)

The header is a fixed 24 dp: the label's line of 16 and the rule 22 below its top. At font scale 2 the label is 32
tall and the rule crosses its letters' feet: «NETWORK» and «A SECTION HEADER FAR LONGE…» stand on a line drawn
through them (`lab-font2-dark-d1/headers.png`).

- `cmp-ui-component` §9: at font scale 2 a fixed height grows when its text needs it, so at scale 1 nothing moves.
- Designed here (D14): the rule stands 22 dp below the label's top or 6 dp under the label's bottom, whichever is
  lower (6 = the design's 22 less the line of 16), and the header is as tall as the rule's bottom.
- Local: `FieldDivider.kt`.

### F-divider-scrollbar-02 — a grabbed thumb slides out from under the finger, and a press on it is not a grab (local)

The thumb's drag counts from the end of the touch slop, so the thumb trails the pointer by the slop for the whole drag:
by touch the finger moves 84 px and the thumb 66 (`sample-bar-touch-light-d1/log.txt` `touch-drag`: 185 of 360
scrolled over a room of 128.6 px), at density 2 168 px against 150 (`sample-bar-touch-dark-d2/log.txt`); by the
mouse 90 against 87 (`sample-bar-dark-d1/log.txt` `drag`). The thumb ends 18 px above the finger that holds it
(`touch-drag.png`, the last frames). And a press on the thumb held still is no grab: by the mouse it stays the line for
the eight frames of `press.png`, and turns the accent only after the first move.

- components.json `scrollbar`: «при захвате акцент и свет» — grabbed, the accent and the light; a thumb that is held
  stays under what holds it (Compose's own desktop scrollbar takes the drag at once).
- Designed here (D14): a press on the thumb grabs it at once (8 dp, the accent, the light) and the drag counts from
  the press, so the thumb keeps its place under the pointer; a drag that starts on the track beside the thumb still
  waits for the slop (it is a tap until it moves) and counts from there, as B-46 has it.
- Local: `FieldScrollbar.kt`.

### F-divider-scrollbar-03 — the wheel over the scrollbar scrolls nothing (local)

Two notches with the pointer on the bar leave the content where it is (`sample-bar-dark-d1/log.txt` `wheel-bar`:
214 of 360 in all 24 frames), while three notches over the content glide it by 30 px (`wheel-content`). Over a bar a
desktop user expects the wheel to scroll what it shows, as every platform's scrollbar does.

- Designed here (D14): the bar takes the wheel for its content, with the platform's own wheel settings (the
  content's `ScrollableState`, as the content itself is scrolled).
- Local: `FieldScrollbar.kt`.

### F-divider-scrollbar-04 — when the content changes its size the thumb is a frame behind it (local)

The thumb's length and place are computed in composition from the scroll state, and the content's new size reaches
the state in the layout that follows: in the frame where the content has its new size the thumb still has the old
one. Shrunk from 1000 to 600 at its end, the content is scrolled to 300 of 300 at +48 while the thumb is still the
90 px of 300/1000 (`lab-dark-d1/log.txt` `shrink-600`); shrunk until it fits, the thumb stands one frame over a
content that has nothing to scroll (`shrink-fits`: `scroll=0/0` with the thumb at +48); grown, it appears a frame
late (`grow-1000`, `grow-100000`). The same at density 2 (`lab-dark-d2/log.txt`).

- B-85's class: a drawing lagging its source. The wheel and drags do not lag (the offset changes before the frame's
  composition), only a change of the content's size.
- Local: `FieldScrollbar.kt` — the thumb's geometry read where it is laid out, not where it is composed.

## Seen and already known (not re-reported)

- Let go, the thumb is a frame of a lit line before the line (`sample-bar-dark-d1/release.png` +48, core `#4BA7C8`),
  and with breathing off and no wave the light it emitted while grabbed stays drawn after it lets go
  (`lab-dark-d1/long-drag.png` from +608, `lab-*/headers.png`'s glow over the bar's foot): the light one frame
  behind a source that switches instantly, and never redrawn when the last source switches off with no wave alive.
- The width's switch (4 → 8 → 4), the accent's arrival, the thumb's appearing and vanishing, and a press beside the
  thumb jumping the content a page in one frame (`track-click`: 214 → 14 at +128) are one-frame cuts where the design
  draws no tween; B-46 chose them («the width switches at once», queued in B-58 #26, answered by B-73) — the owner's
  call, with the kit's other value changes.

## Notes

- The desktop list screen's detail card composes a scrollbar that never shows: its content fits the card
  (`screen-desktop-list-dark-d1/log.txt`: the column's range `0/0`). Not a defect; the sample's only visible
  scrollbar is the Navigation section's.

## Fixed

The after-frames are the same passes on the fixed code, in `/private/tmp/b89-divider-scrollbar/after/` (the before
pass `sample-bar-dark-d1/` was re-recorded from the scrollbar of `d8dc926` after a probe overwrote it).

- **F-01** — `2865fc3`: `FieldSectionHeader` is a layout: the label at its top, the rule at the lower of 22 dp and
  the label's bottom + 6, the header as tall as the rule's bottom; under no width it is as wide as its words. At scale
  1 the rule's rows are 22–23 and the header 24, as before (`FieldDividerTest`'s goldens did not move); at font scale 2
  the rule is at 38–39 and the header 40 (`after/lab-font2-dark-d1/headers.png`).
  Test: `FieldDividerBehaviourTest` «the rule stands under the label at any font scale…» reads the rule's rows from the
  pixels past the words and the label's box from its text node. Mutant: the rule at 22 whatever the label — killed
  («the rule at 22 under the label's 32.0»).
- **F-02 and F-04** — `618dd8c`: the gesture is one `awaitEachGesture`. A press on the thumb grabs it at once (8 dp,
  the accent, the light) and the drag counts from the press; a press beside it is a tap until it passes the slop, then
  a drag from where the slop ends (B-46's track drag), and a tap that ends inside the bar pages towards it. The thumb's
  length and place are computed in a `layout` modifier from the scroll state of that frame; while the content fits the
  thumb is measured but not placed, so not drawn, in the same frame. After: by touch 84 px of finger move the thumb
  83.9 px (`after/sample-bar-touch-light-d1/log.txt`, 235 of 360), at density 2 168 against 168.3
  (`after/sample-bar-touch-dark-d2/`), by the mouse 90 against 90.0 (`after/sample-bar-dark-d1/`, 252 of 360); a
  mouse press held still is the accent from the frame after it (`after/sample-bar-dark-d1/press.png`); every content
  change shows in the frame the content changes (`after/lab-dark-d1/log.txt`: `shrink-600`, `shrink-fits`,
  `grow-1000`, `grow-100000` all at +48; the same at density 2).
  Tests: `FieldScrollbarBehaviourTest` «a press on the thumb grabs it, and the thumb stays under the finger as it
  drags» (held still: 8 of the accent; 30 dp of finger is 150 of 800, the thumb at rows 30–69) and «a content that
  changes its size moves the thumb in the same frame» (clock held, one frame after each change: 600 → the thumb
  133–199, 150 → none, 1000 → 0–39); the drag test of B-46 now holds the whole 60 dp (300 exactly, not 190–310).
  Mutants: no grab on press — killed («held still, grabbed: 8 of the accent»; also B-46's «the accent while
  grabbed»); the drag counted from the slop again — killed («the thumb under the finger … expected 150 but was 45»;
  B-46's «expected 300 but was 200»); the scrollbar of `d8dc926` with the new tests — the four new or tightened
  tests fail, the same-frame one at «the thumb of the same frame».
- **F-03** — `92916a5`: the bar carries `scrollable` over its content's `ScrollableState` (the `ScrollState` or the
  `LazyListState`), not reversed as a column is, so the platform's wheel settings apply over the bar as over the
  content; the gesture above consumes a drag before it, so a touch drag on the bar is still the thumb's. After: two
  notches over the bar scroll 222 → 242 (`after/sample-bar-dark-d1/log.txt` `wheel-bar`).
  Test: «the wheel over the bar scrolls the content» (three notches on, three back). Mutants: no `scrollable` —
  killed («scrolled by the wheel: 0»); reversed like a raw scrollable — killed (the same).

No public API changed (`FieldScrollAdapter` and the thumb are internal); no `updateKotlinAbi`. Not run: wasm and iOS
(the code is common; the wheel through `scrollable` and the gesture through `awaitEachGesture` are common Compose).

Gate on the worktree: `:field-core:desktopTest :sample:desktopTest` — 331 tests, 0 failures, 0 skipped (JUnit XML);
`:field-core:ktlintCheck` found the new code's indentation and chains, formatted by `ktlintFormat` in `83b54ad`, then
`:field-core:ktlintCheck :sample:ktlintCheck` green, and the divider's, scrollbar's and the QA sweeps' tests green again
on the formatted code.
