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

Every kept test is in `FieldBottomSheetBehaviourTest` and composes the sheet as an app does: a `FieldHost` of
390 × 600 with an «Open» button (the opener, its `FocusRequester` passed as `returnFocus`) and a «Behind» button,
the sheet filling it, rows «Row 1…n»; the clock held, real touch, mouse and key input.

| Finding | Commit | Kept test | Mutant | Killed |
|---|---|---|---|---|
| F-bottom-sheet-01, -02 | `78b2339` | `the focus moves in as it opens, stays in, and goes back to the opener as it closes` — the opener focused, opened: the focus off the opener; five Tabs each on a row; Escape dismisses and the opener has the focus 48 ms later | (a) `first.requestFocus()` removed; (b) the exit's `returnFocus?.requestFocus()` removed; (c) the trap's `focusProperties { onExit = … }` emptied | yes, all three: «the focus left the opener: [Open]»; «the opener has the focus back as the sheet goes ==> expected: <[Open]> but was: <[Row 3]>»; «Tab 4 on [Open]» |
| F-bottom-sheet-03 | `c5b72dc` | `leaving, its rows take no tap and no key` — the scrim tapped, «Row 2» tapped 48 ms later; a row tabbed to, Escape, Enter 48 ms later; `onClick` never called | (a) `.then(if (visible) Modifier else Modifier.leaving())` → `.then(Modifier)`; (b) the key half `.onPreviewKeyEvent { true }` removed | yes, both: «a row tapped while the sheet goes ==> expected: <0> but was: <1>»; «a key on a row while the sheet goes ==> expected: <0> but was: <1>» |
| F-bottom-sheet-05 | `1231ba9` | `grabbed while it springs back, it follows the finger` — a slow 50 dp drag let go; 48 ms into the spring a finger down and held 40 dp lower for 300 ms: the sheet stays more than 15 dp below its place | `onDragStarted = { going[0]?.cancel() }` → `{ }` | yes: «held by the finger at 434.0, the sheet's place 434.0» |
| F-bottom-sheet-06 | `91fed6a` | `reopened while a dragged-away sheet leaves, it moves without a jump` — dragged 200 px and dismissed, reopened 64 ms later: from the exit's last frame on, no step above 20 dp, home at the end | the fold `if (m <= 0.004f)` → `if (true)` (the drag reset in one frame) | yes: «the largest step 84.0 in [533.0, 449.0, …]» |
| F-bottom-sheet-04 | `8b08424` | `a flick down lets it go, a slow short drag does not` — 42 dp in 48 ms dismisses; 40 dp over 400 ms springs back | (a) `(drag > 0f && velocity > flick)` → `(false)`; (b) → `(drag > 0f && velocity > 0f)` | yes, both: «a flick ==> expected: <1> but was: <0>»; «a slow drag ==> expected: <1> but was: <2>» |
| F-bottom-sheet-07, -08 | `a71b217` | `rows that do not fit scroll inside it, and the last one is reached` — 16 rows: «Row 16» not displayed, two swipes up, displayed above the sheet's bottom 22 and tapped; `a finger drags it down through scrolling rows at their top, a wheel does not` — a wheel up at the top leaves it in place; a finger on «Row 3» held 60 dp down moves it more than 20; on past a third and let go, dismissed | (a) the rows' `.verticalScroll(rememberScrollState())` removed; (b) `onPostScroll` returning `Offset.Zero` always; (c) the wheel guard `!pressed[0] \|\|` removed | (a) yes: «… 'Row 16' … is not displayed!»; (b) yes: «held by the finger at 22.0, its place 22.0»; (c) **no** — on the desktop JVM a wheel at the top leaves no remainder to the nested-scroll parent (a probe without the guard: wheel up at the top, the sheet stays), so the guard is not held by a test; kept, as `FieldPullToRefresh` keeps the same guard for the browser's wheel |

How each is fixed (all in `FieldBottomSheet.kt`):

- F-01, F-02: as `FieldModalSideSheet`: an invisible focusable holder in the handle's strip takes the focus a frame
  after the sheet composes open; `focusProperties { onExit = { cancelFocusChange() } }` and `focusGroup()` hold it
  while open; a new `returnFocus: FocusRequester? = null` takes it back as the exit starts (or on disposal while
  open). **Public API change**: `FieldBottomSheet` gained `returnFocus` before `content`; the ABI dumps were updated
  (`:field-core:updateKotlinAbi`) in the same commit. Callers by position with a trailing lambda are unaffected.
- F-03: while leaving, `Modifier.leaving()` on the sheet's column consumes every pointer event in the initial pass
  and every key in preview.
- F-04: released with a downward speed above 500 dp/s (`FLICK`, designed here, D14) and any drag, it is dismissed;
  the distance rule (a third) stays.
- F-05: the spring back is kept as a `Job` and cancelled when a drag starts (or a finger's scroll drags it).
- F-06: reopened with a drag offset, the offset is animated to 0 over the opening's duration and smoothstep; a sheet
  that has fully gone starts from 0 as before.
- F-07, F-08: the rows sit in a `Column(Modifier.weight(1f, fill = false).verticalScroll(…))` between the handle's
  22 and the bottom 22; a `NestedScrollConnection` on the sheet takes what the rows leave at their top while a pointer
  is down (the drag), gives way first when pushed back up, and lets go on the fling through the same rule as the
  drag. The mouse keeps the sheet's `draggable` (`MouseGestureTest` «Bottom sheet drag down» passes).

Goldens and references: none re-recorded. `FieldBottomSheetTest` (the R4 page's phone, open and pressed, both
themes) stays at 0 px in every cell with the rows inside the scroll's clip.

After-frames, looked at (the same lab and sample passes, `/private/tmp/b89-bottom-sheet/after/`; the frames above are
under `before/`):

- F-01: `after/dark-d1/escape-after-open.png` — Escape right after the opener's tap takes it down (`log.txt`
  `escape-after-open`: `dismissed=1` at +16); `after/sample-dark-d1-mouse/log.txt` — after open the focus is on the
  sheet's holder and three Tabs land on its rows, none on the page behind.
- F-02: in the lab and the sample no `returnFocus` is passed, so the focus still ends nowhere there (F-11); with one,
  the kept test above.
- F-03: `after/dark-d1/exit-click.png`, `log.txt` `exit-click`: `acted=0` through the exit.
- F-04: `after/probes-d1/log.txt` `flick dismissed=1`, `p-flick` leaving from 414.
- F-05: the lab's `p-regrab` first drag is now fast enough to be a flick and leaves; the slow case is the kept test.
- F-06: `after/probes-d1/p-reopen.png`, `log.txt` `p-reopen`: 504, 506, 511, 519 (the exit's last frame), 519, 517,
  514 … 412 — it turns back where it stood.
- F-07: `after/dark-d1/long-swipe.png` — the swipe scrolls the rows under the handle's strip to «Row 16», the rows
  clipped at the strip and above the bottom 22.
- F-08: `after/probes-d1/p-scroll-top-drag.png`, `log.txt` `p-scroll-top-drag` — a finger on the consumer's own
  scrolled rows at their top drags the sheet down and lets it go (`scroll-top dismissed=1`).
- Everything else as before, frame for frame where comparable: the open and the scrim close (`open`, `scrim-close`
  logs equal), the mouse's drags, reduced motion, both themes, density 2.

Gate, on the branch's head with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest
:sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue --rerun-tasks` — exit 0, 310 tests, none
failed (read from the JUnit XML), both ktlint checks clean.

## Not verified

- The browser, iOS and Android: not run; the change is common code. The wheel guard (F-08's (c)) is for a wheel that
  hands a remainder on, which the desktop JVM's does not.
- A screen reader during the exit: the rows keep their semantics click while the sheet leaves (only pointer and keys
  are taken); the sheet has no semantics Dismiss or pane title (the kit's overlays have none either, the dialog's
  pane title aside).
- The keyboard bringing a row below the fold into view: `verticalScroll` answers bring-into-view, but no test tabs to
  a hidden row.
- The sample's touch pass: its first tap on «Bottom sheet» after the semantics scroll opened nothing, before and
  after, so that pass's open, Tab and Escape steps ran with no sheet; its later taps did open it.
