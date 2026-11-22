# B-89 — bottom sheet: `bottom-sheet`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldBottomSheet` and
`FieldSheetItem` (`FieldBottomSheet.kt`), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets
(frames 16 ms apart, 32 ms where a frame carries a pointer move), a per-frame pixel diff (pixels changed by more than 6
in a channel from the frame before, with the changed box) and, in the lab, every frame's sheet block and handle prims
from the host, the scrim's brightness at one point, the focused node and the calls of `onDismiss` and of the items, to
`/private/tmp/b89-bottom-sheet/before/` (each pass's `log.txt`):

- **the sample as it is**: `FieldUiSample(SampleSection.Containment)` in a 1280 × 900 dp window, scrolled to
  «Overlays», the sheet opened by «Bottom sheet» into the window's overlay slot: dark by the mouse at density 1 and 2,
  light by touch at density 1 (`sample-<pass>/`): opened (`open.png`, and its bottom 260 dp at full size
  `open-last-bottom.png`), three Tabs and Escape (`tabbed`, `escape`), closed by the scrim (`scrim-close`), dragged
  down past the threshold from «Rename» (`drag-past`), the header's «Reduced motion» on, opened and closed
  (`rm-open`, `rm-close`);
- **a lab as an app composes it**: a `FieldHost` of 390 × 600 on the ground in a `FieldTheme` (breathing off, so the
  diff shows the sheet), an «Open» button (the opener) and a «Behind» button at its top, the sheet filling it with the
  sample's three rows. Passes `dark-d1`, `light-d1`, `dark-d2`, the mouse in `mouse-dark-d1`/`-d2`, and whole-gesture
  probes in `probes-d1`/`-d2`. Steps: opened from the opener by a tap (`open`), at rest (`rest`), three Tabs and an
  Escape (`tabbed`, `escape-from-tab`), the scrim tapped (`scrim-close`), Escape right after the opener's tap
  (`escape-after-open`); touch: a short drag released back (`drag-short`), a longer one (`drag-past`), a flick of 40 dp
  in 32 ms (`flick`, `p-flick`), a drag up (`drag-up`), a grab while it springs back (`regrab`, `p-regrab-*`); the mouse:
  short and past the threshold (`mouse-short`, `mouse-past`); a row tapped 48 ms into an exit (`exit-click`); a drag
  past the threshold and the sheet reopened 64 ms later (`p-reopen`); grown from a source rectangle and folded back
  (`source-open`, `source-close`); 16 rows (`long-open`, `long-swipe`) and 16 rows in the consumer's own
  `verticalScroll` (`scroll-open`, `scroll-drag-*`, `p-scroll-top-drag`); the corners and the handle at rest at
  8 × (`zoom-*.png`); the theme switched while open (`theme-switch`); reduced motion on: opened, closed, dragged
  (`rm-open`, `rm-close`, `rm-drag-past`), and off while open (`rm-off-open`).

What holds, looked at in every sheet and read from the logs: without a source it comes up from under the bottom edge
over `field.morph` (280 ms, smoothstep), 600 → 412 in the lab, its content and handle moving with the block in every
frame (the handle 10 below the block's top in each), the scrim fading in with it to 50 % black over the header too in
the sample (the header's ground 20 → 10); it goes back down the same way and leaves the composition under the edge.
The scrim's tap, an Escape from inside and a drag past a third (mouse, 96 dp) call `onDismiss` once. A short drag is
released back over `field.merge`, a drag up does not move it. Rows press as the page draws (B-28). Both themes draw
the same geometry in their colours; density 2 draws everything exactly twice (the lab's prims are equal at 1 and 2,
the sample's sheet 376 px tall at 2 against 188 dp). Under reduced motion it cross-fades where it stands over 150 ms,
the scrim with it; switching it off while open moves nothing (`rm-off-open`, zero diff).

## Findings

### F-bottom-sheet-01 — the keyboard's focus never enters the sheet: Escape does nothing and Tab walks the page behind (local)

Opening moves no focus: it stays on the opener behind the scrim. Escape there does nothing, as the sheet's key
handler sits on the sheet and only hears keys from inside it (`dark-d1/escape-after-open.png`, `log.txt`
`escape-after-open`: `open=true` for 320 ms after the key). Tab goes first to the page under the scrim («Behind» in the
lab, «Side sheet» in the sample: `sample-dark-d1-mouse/log.txt` `after Tab 1: node75`), and in the touch pass from
nowhere to the page's first controls (`sample-light-d1-touch/log.txt`), where Enter acts on a page the sheet covers.

- `cmp-ui-component` §9, Overlays and focus (B-63): the focus moves into an overlay and stays; the scrim is a pointer
  target only. The kit's `FieldDialog` and `FieldModalSideSheet` already do both (B-30, B-29); the sheet is the odd one.
- Local: `FieldBottomSheet.kt`.

### F-bottom-sheet-02 — closed, the focus is left nowhere and nothing gives it back to the opener (local)

Escape from a focused row, or a drag that dismisses from a row, leaves no focused node (`dark-d1/log.txt` `focus after
escape: -`, `sample-dark-d1-mouse/log.txt` the same after `escape` and `drag-past`): the next Tab starts from the
window's top. The sheet takes no `returnFocus` as the dialog and the modal side sheet do.

- `cmp-ui-component` §9: focus returns to the opener on close; Compose cannot read where it stood, so the overlay
  takes `returnFocus: FocusRequester? = null` (the kit's `FieldDialog`, `FieldModalSideSheet`, `FieldMenu`).
- Local: `FieldBottomSheet.kt`; adds a parameter to the public API.

### F-bottom-sheet-03 — leaving, its rows still act (local)

While the sheet goes down after the scrim's tap, «Rename» tapped 48 ms into the exit called its `onClick`
(`dark-d1/exit-click.png`; `log.txt` `exit-click`: `acted` 0 → 1 at +80 with `open=false`). In an app, «Forget» answers
after the user has let the sheet go. The keyboard can do the same: a focused row takes Enter during the exit.

- `cmp-ui-component` §4, Overlays: its actions stop answering as the exit starts (the snackbar's F-snackbar-02).
- Local: `FieldBottomSheet.kt`.

### F-bottom-sheet-04 — a fast flick down springs back (local)

A flick of 40 dp in 32 ms (about 1 250 dp/s) ends 22 dp down, short of a third of 188, and the sheet springs back
(`probes-d1/p-flick.png`, `log.txt` `p-flick`: 434 → 412, `flick dismissed=0`). The gesture that lets a sheet go on
every phone does nothing here; only a slow drag of 63 dp does.

- The drag is the kit's (D14, B-28: «a drag down past a third of its height»); a release moving down fast is the same
  gesture done quickly. The number chosen is in the fix.
- Local: `FieldBottomSheet.kt`.

### F-bottom-sheet-05 — a grab while it springs back is ignored (local)

Released short, the sheet springs back on a coroutine that writes the offset every frame until it is home; a finger
put down on it meanwhile and moved 40 dp is overwritten: the sheet keeps going up under the finger, 429 → 412, and
stays there while the finger holds it 40 dp lower (`probes-d1/p-regrab-b.png`, `log.txt` `p-regrab-b`, `-c`).

- `cmp-ui-component` §4, Drags; a drag follows the finger from its first move (B-82 class: a gesture that does not
  take).
- Local: `FieldBottomSheet.kt`.

### F-bottom-sheet-06 — reopened while a dragged-away sheet leaves, it jumps 84 dp in one frame (local)

Dragged past the threshold, the sheet leaves from where the finger let it go; reopened 64 ms later, its drag offset
is reset to 0 in one frame: 511 → 427 (`probes-d1/p-reopen.png` +64 → +80, `log.txt` `p-reopen`, a 34 705 px frame).

- The class of B-63/B-71: geometry jumping. Local: `FieldBottomSheet.kt`.

### F-bottom-sheet-07 — content taller than the screen covers it, and its rows past the edge cannot be reached (local, and reported: the top gap)

With 16 rows the sheet is the host's whole height, 0…600: rows 13–16 are laid below the edge and drawn nowhere, a
swipe on the rows moves nothing, and no scrim is left to tap (`dark-d1/long-open.png`, `long-swipe.png`; `log.txt`
`long-open`: `sheet=(0,0 390x600)`, `rows=12` on screen; `long-swipe`: zero diff).

- components.json `bottom-sheet`: «высота по содержимому» — the design draws two rows and says nothing about content
  that does not fit; `cmp-ui-component` §9: what does not fit scrolls, a target out of reach is a defect. Local: the
  rows scroll inside the sheet between the handle and the bottom 22.
- Reported, the owner's look: whether a full sheet keeps a band of scrim above it (a phone's sheets keep one to tap
  out) is a look the design does not draw.

### F-bottom-sheet-08 — with scrolling content, a drag down on it never moves the sheet (local)

With rows in a scroll (the consumer's, `scroll-open`; and after F-07 the sheet's own), a touch drag down on them at
their top neither scrolls nor moves the sheet: only the 22 dp strip with the handle and the 22 at the bottom answer
the drag (`probes-d1/p-scroll-top-drag.png`, `log.txt` `p-scroll-top-drag`: y 256 in every frame, `scroll-top
dismissed=0`). The scroll takes the gesture first and the sheet's `draggable` sees it consumed.

- `cmp-ui-component` §4, Drags: a container that is pulled through a scrolling child takes what the child leaves,
  through a nested-scroll connection, for touch; the mouse does not scroll by dragging in Compose and keeps the
  sheet's own drag.
- Local: `FieldBottomSheet.kt`.

### F-bottom-sheet-09 — the block's bottom edge and corners are drawn along the screen's bottom (reported: parity, host/)

At rest the block ends exactly at the window's bottom, so its 1.5 dp edge runs along the screen's bottom and its two
lower corners round off there (`dark-d1/zoom-bottom-left.png`, `zoom-bottom-right.png`;
`sample-dark-d1-mouse/open-last-bottom.png`). The engine draws its sheet 4 dp past the screen
(`R5-Fab`: `h = … (c.H + 4 - g.sheetY …)`), so the edge and the corners are never seen; D4 says the engine wins.

- Not fixed here: `FieldBottomSheetTest` holds the R4 page's phone at 0 px, where the phone's own 1 dp border stands
  on the same line, and a block 4 dp longer is drawn past the phone's box because the host does not clip a block to
  its composable (known, host/). Moving it moves those four cells; the owner's call with the parity numbers.

### F-bottom-sheet-10 — let go past the threshold, it stops for two frames before it leaves (reported: a curve the design does not draw)

The finger's speed is dropped at release: the exit is the open's smoothstep run backwards from rest, so the sheet
holds still for two frames and then accelerates (`mouse-dark-d1/log.txt` `mouse-past`: 508, 508, 508, 510, 515, …;
`sample-dark-d1-mouse/log.txt` `drag-past` +336…+352; `probes-d1/p-reopen` +16…+32). The design draws no drag; a
release that keeps the finger's velocity is a different exit curve from the one the open uses, and so the owner's.

### F-bottom-sheet-11 — the sample gives the sheet no way back to its opener (reported: the sample)

After F-02 the sheet returns the focus only to a `returnFocus` it is given; the sample's Containment page passes none
(nor to its dialog and modal side sheet), so in the sample the focus still ends nowhere after a keyboard close.

### Seen, already known or not a defect, not reported

- Grown from a source, the rows fade in while the block's left edge is still up to 15 dp in from them, so «Connect»
  stands half outside the block at a third of its alpha for a frame (`light-d1/source-open.png` +256, block at x 31,
  text at 16; +272, x 17). R5-Fab, the growth's oracle, does the same with its text at 24: at m 0.9 its block is at
  31.8 and its rows at a third of their alpha. As designed.

- The first touch down on a row presses it and lights a wave for a few frames before the drag takes it (`drag-past`
  +32…+64): a scroll starting on a clickable (shape/ `fieldClickable`).
- Under reduced motion the block, faded below 0.5, shows the medium's brightness through it (`rm-open` +48…+96):
  shapes with alpha 0 still drawing the medium (shape/).
- After a theme switch the light takes its new colours a frame late (`theme-switch` +32): host/.
- The motion starts two frames after `visible` changes (the tween's first frame records its start): latency, no frame
  of a wrong state.
- The sample's first touch tap on «Bottom sheet» after the page was scrolled by its semantics action did not open it
  (`sample-light-d1-touch/open.png`, nothing happens; the next taps did): the harness's scroll, not the sheet.

## Fixes

(Filled in as each fix lands.)
