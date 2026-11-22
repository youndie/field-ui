# B-89 — list: `list`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldList` (`FieldList.kt`)
and the panel it draws, `SwipePanel` / `PanelLayout` (`FieldPanel.kt`), components.json `list-item`, 2026-11-22,
desktop JVM on the Mac. The panel's engine part (`engine/FieldContainers.kt`, `swipeList`) was read, not changed.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets of
16 ms frames, a per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before, with the
changed box) and, in the lab, every frame's registered row prims (`x, y, w × h, s, p, it, ib`) to
`/private/tmp/b89-list/before/` (logs `lab-log.txt`, `sample-log.txt`; probes in `/private/tmp/b89-list/probe-out/`):

- **a lab as an app composes it**: a `FieldHost` of 390 × 480 (the swipe prototype's screen) in a `FieldTheme`, a
  `FieldList` of five rows 358 wide at (16, 64), clickable (a click toggles the row's selection) and deleting (the
  app removes what `onDelete` names), cropped to y 40…400. Steps (`<pass>-<step>.png`): at rest and the theme
  switched (`rest`, `theme-switch`), a touch held and let go (`press`), a tap selecting and a tap unselecting
  (`select`), a mouse over row 1, row 2 and out (`hover`), a touch swipe of 80 let go (`swipe-short`), of 140 left
  and right (`swipe-past`, `swipe-right`), flicks of 160 in two moves and 60 in one (`flick-past`, `flick-short`),
  two rows swiped away one after the other (`two-rows`), a row held mid-drag while the row above it is deleted
  (`drag-across-delete`), the last row and the only row (`last-row`, `only-row`), a row the app keeps (`kept`),
  the same by mouse (`mouse-short`, `mouse-past`), items added by the app in the middle, at the end and at the top
  (`app-add`), removed by the app (`app-remove`), Tab, Tab, Delete, Tab (`keyboard-delete`), and a list of 20 in a
  `verticalScroll` dragged by a finger, flung and wheeled (`long-scroll`). Passes `dark-d1`, `light-d1`, `dark-d2`;
  reduced motion on (`dark-d1-rm-*`: press, select, swipes, add).
- **the sample as it is**: `FieldUiSample(SampleSection.Containment)` in a 1280 × 900 dp window, scrolled to the
  «List, swipe a row to delete» group and cropped from its header to under «Restore» (`sample-<pass>-<step>.png`):
  at rest, a swipe of 80 let go, of 150, a mouse drag of 160, the last two rows swiped away, «Restore» from empty,
  and in `dark-d1` the header's «Reduced motion» switched on and a row swiped away under it (`rm-swipe-past`).
  Passes `dark-d1`, `light-d1`, `dark-d2` (the density-2 sheets in parts `-p0…`).

What holds, looked at in every sheet and read from the logs: a press squashes the row in its slot with no gap and
moves no neighbour (B-72; `dark-d2-press.png`, the rows' y unchanged while held); a selected row parts with
`card.gap` above and below over `field.split`, its neck under the finger narrowing and breaking, and grows back over
`field.merge` (`select`); a dragged row follows the finger, its gap reaching `card.gap` at 36 dp, lit at 24, the
trash fading in from 40 over 24 and standing 48 in from the right (12 from the left for a row dragged right); let go
short of 110 it glides back over `field.merge`, past it flies off over `field.split`, its place closes over
`field.merge` and only then is the app told (`swipe-past`: told at +672); flicks, the last row, the only row (the
panel goes to height 0), two rows in a row, a mouse drag and a kept row (grows back) all do so; added rows grow in
over `field.merge` with their words fading in over the last 30 %; a finger scrolling the long list scrolls it, and
the wheel too; both themes draw the same geometry in their colours; at density 2 every size is doubled with no unit
error; under reduced motion a release returns or deletes at once and an added row is there at once.

## Findings

### F-list-01 — a row held while a row above it is deleted stays torn off and lit for good (local)

`PanelLayout` keys each row's composition by its index (`key(i)`), so when a row above leaves the list every row
below it gets a new composition, and with it a new pointer-input node, focus node and content. A row a finger is
dragging at that moment loses its gesture: it stays where it was dragged, lit as a dragged row, and ignores the
finger's moves and its lifting (`dark-d1-drag-across-delete.png`; `lab-log.txt` `drag-across-delete`: row 0 let go
past 110, row 2 dragged by 60 and held; once the app removes row 0 (+672) the held row stands at x −44, `s` 1.0,
through `move2` and `up2` to the end, +1216; the same in `light-d1` and `dark-d2`). The finger in the list still
works on any other row; this one is stuck until the list recomposes it again. Keyboard focus on a row below a
removed one is lost the same way, and a row's own content state starts over.

- The class of B-76 (an ordinary gesture on swipe-to-delete breaks); `cmp-ui-component` §3, state that survives
  the layout: content keyed by its place, not by its item, starts over when the list moves.
- Local: `FieldPanel.kt` (`PanelLayout`'s `key(i)`).

### F-list-02 — reduced motion switched while the list is shown does not reach a release (local)

A row's gesture is one `pointerInput` keyed by the row, the host and whether it drags; it calls the `settle` and
`remove` of the composition it started in, which read that composition's `reducedMotion`. Switching reduced motion
on in the sample's header and swiping a row away flies it off over `field.split` and closes its place over
`field.merge` as with motion (`sample-dark-d1-rm-swipe-past.png`: +160…+364 the row still travelling); switched
off, a release would delete at once. Delete, Backspace and the reader's action, built afresh in each composition,
are right.

- Reduced motion is the theme's (D6), and the components.json/KDoc rule: «under reduced motion … a row returns,
  leaves and arrives at once». The same cause as the pull to refresh's `827eb0b`.
- Local: `FieldPanel.kt` (`SwipePanel`'s `grow`, `remove`, `settle`).

### F-list-03 — a row arriving draws a line, or takes the panel's top edge, for two frames before it grows (local)

An added (or kept) row enters the engine with `born` 0 and a height of 0 for the composition's frame and the first
frame of its tween, and the engine joins it to its neighbours: the divider under it doubles the one above
(`dark-d1-app-add.png` +16; `lab-log.txt` `app-add` +16 «diff=708 box=18,135..371,136»), a row added at the top
replaces the panel's top edge by a divider for +528…+544 before it grows from +560 (`zoom/top-32.png` against
`zoom/top-33.png`), and «Restore» on the sample's emptied list draws a line where the panel will be for two frames
(`sample-dark-d1-restore.png` +76, +92) before the rows grow. The prototype's restored rows have the same frame of
0, one frame long (`R5-Swipe` `scene`: `r.born = t`, `p = 0` at its first frame); here it is two.

- The class of B-71/B-77: a frame of the wrong state.
- Local: `FieldPanel.kt` (what `SwipePanel` hands the engine).

### F-list-04 — a row the app removes outright vanishes, and the rows under it jump up, in one frame (reported: a look the design does not draw)

The kit grows an added row in over `field.merge` (the KDoc, D14) but has no exit for a row the app removes itself
(not by a swipe): `dark-d1-app-remove.png` +16, 22 160 px in one frame, nothing after. The prototype removes rows
only by the swipe. Closing an outright removal's place over `field.merge`, as a swiped row's, would keep the item's
row composed after the app dropped it (its content drawn from a copy) — an API and look decision for the owner.

### F-list-05 — a finger that starts scrolling a long list presses the row under it for two frames (reported: shape/)

In a `verticalScroll`, a finger put down on a row and dragged up presses the row (`p` 0.1, its accent outline
drawn) at +48 and +80 before the scroll takes the pointer and the press is cancelled (`dark-d1-long-scroll.png`
+48…+112; `zoom/ls-2.png`; `lab-log.txt` `long-scroll` `p0.1`). The press comes from `fieldClickable`'s
`clickable` (shape/), which presses at once rather than after the tap delay a scrolling container should give it;
every clickable control of the kit inside a scroll would do the same.

### F-list-06 — a row deleted from the keyboard leaves focus nowhere (reported: a behaviour the design does not draw)

Tab to «Keyboard», Delete: the row flies off and its place closes, and focus goes with it; the next Tab starts again
at the first row (`dark-d1-keyboard-delete.png` +856). A keyboard user deleting several rows tabs back each time.
Moving focus to the next row (or the previous at the end) is a decision for the owner.

### F-list-07 — «Restore» during a row's exit is undone by the late `onDelete` (reported: the sample; the API)

`onDelete` is called once the row has flown off and its place closed (B-26). The sample's «Restore» clears and
re-adds the items in one snapshot, so a row already leaving keeps leaving (`sample-dark-d1-rm-swipe-past.png`
+316…+364) and the sample then removes it on `onDelete`: «Restore» pressed in that half second restores everything
but that row. The app cannot cancel a pending removal. Read from the code and the frames up to the call; the
removal after it was not captured.

### F-list-08 (from F-card-04) — a dragged row stands still through the slop, then jumps by it in one frame (local)

`rowGesture` waits for `awaitHorizontalTouchSlopOrCancellation` and then sets `dx` from where the pointer went down,
so the row stays put while the finger travels the slop and then moves by all of it, with its gap (0 → 6.7 dp, the
rows under it pushed down) and its light (`s` 0 → 0.83) in the same frame: `probe-out/probe-slop.png` and
`probe-out/lab-log.txt` `slop`, a finger moving 4 dp a frame: x 16 through +144, −4 at +176; the same by mouse
(`dark-d1-mouse-short.png`, `lab-log.txt` `mouse-short` +80 → +112). The prototype has no slop and follows from the
first move; the kit keeps one, to tell a click from a drag.

- The class of B-81: geometry jumping. D14: the row follows the pointer from where the slop ends, as Compose's own
  `draggable` counts, so the first frame moves it by the slop's overshoot only; a release then deletes past 110 dp
  of the row's own travel.
- Local: `FieldPanel.kt` (`rowGesture`).

### F-list-09 (from F-card-03) — a row selected or unselected turns lit or unlit in one frame (local)

A row's selection reaches the engine as a boolean (`SwipeRow.selected` → `s` 1), so the accent edge, fill and light
come and go in one frame while the parting is tweened (`dark-d1-select.png` +96 on, +576 off). The card agent
turned the card's selection over 160 ms, as the chip (`TURN_MS`, the prototype's `tw('chip', …, 160)`) and the
toggle button turn the same block (F-card-02, D14), and found the panel's rows the odd ones out.

- D14, with the card, the chip and the toggle button: the row's `s` turns over 160 ms, smoothstep, and at once
  under reduced motion; the parting keeps `field.split` / `field.merge`.
- Local: `FieldPanel.kt` (what `SwipePanel` and `PanelLayout` hand the row's shape); the engine's `SwipeRow` is not
  changed.

### F-list-10 (from F-card-05) — the card panel draws the list's plate beside a dragged row (reported: the page against the engine)

`PanelLayout` draws the swipe prototype's plate (`c`, the surface at `|dx| / 24`) under the first dragged row of any
panel. For the list it is the prototype's (the ground the trash stands on, `dark-d1-swipe-past.png`); for the card
panel the Containment page draws a dragged card on the ground with nothing beside it (the card agent's
`FieldCard_Dragged_Dark` reading, `light-d1-row-drag.png`). Not seen in this pass's frames (no card panel was
composed); read from the code, which draws it whatever `style.deletes`. Gating it on `style.deletes` is one line, but
the page and the engine disagree, which D4 leaves to the owner: reported.

### F-list-11 (from F-card-06) — a row's content taller than its row runs under the next row (reported: B-25's decision)

`PanelRow` lays its content unclipped and the next row is drawn over it (the card agent's `extra-d1-narrow.png`, a
three-line name cut by the row under it). B-25 decided «content taller than a row is the caller's to fit». Not seen
in this pass's frames (every name here fits); read from the code. A clip moves glyph edges and with them the
panel's goldens (`cmp-ui-component` §8), and an ellipsis changes what the kit draws: the owner's.

### Seen, already known or not a defect, not reported

- The hover tint comes and goes in one frame (`hover`): the design draws no tween; the kit-wide hover cut.
- A row flying off is drawn past the panel's side over whatever stands there (in the sample, the page's margin):
  the host's missing clip.
- With two rows dragged, the trash stands under the first one, not the finger's (`two-rows` +320…+480): the
  prototype's `under` is the first dragged row too.
- The neck of a row set apart by a click or a key stands where the last finger was (`fx` kept): the prototype keeps
  `s.fx` too.
- The sample's «Restore» tints the row that grows under a mouse left over the list (`sample-dark-d1-restore.png`):
  a real hover.

## Fixes

(Filled in after the fixes.)

## Not verified

(Filled in after the fixes.)
