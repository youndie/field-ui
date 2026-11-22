# B-89 — card: `card`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldCard` and
`FieldCardPanel` (`FieldCard.kt`; the panel is laid out by `SwipePanel` in `FieldPanel.kt`, which the list shares),
2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets, a
per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before, with the changed box), every
frame's registered card and row prims (`k x,y w×h s p it ib lr`), the impulses alive, and the contrast of the
subtitle's strongest glyph pixel against its ground (`cr`, read from the frame inside the unmerged text node's bounds)
to `/private/tmp/b89-card/before/` (logs `lab-log-<pass>.txt`, `sample-log-<pass>.txt`):

- **a lab as an app composes it**: a `FieldHost` of 420 × 780 in a `FieldTheme` on the ground, holding the sample's
  «Keyboard / Connected» card (300 wide, `onClick` toggling `selected`), the disabled «Watch» card, a panel of three
  rows of 56 (`onClick`, `separated` on the middle row by a switch), a card with a long title and subtitle and a panel
  with a long row. Passes `dark-d1`, `light-d1`, `dark-d2` (density 2) and `dark-rm-d1` (reduced motion), every step
  at 16 ms: a held press that selects and one that unselects (`press-select`, `press-unselect`), a click in one frame
  (`quick-select`, `quick-unselect`), a press dragged off the card (`press-cancel`), the mouse over and out
  (`hover`), focus and Enter (`key`), the theme switched while selected (`theme`), the disabled card pressed
  (`disabled-press`), a row pressed (`row-press`), a row dragged 80 dp by touch and by mouse and let go (`row-drag`,
  `row-drag-mouse`), a row dragged 160 dp left (`row-drag-far`), a row set apart and back (`separate`), the long
  card and row (`long`, `longpanel`), reduced motion switched on with a row apart, the row joined, switched off
  (`rm-toggle`). Then `scroll-d1`: six cards and a panel in a `verticalScroll`, a touch swipe of 240 dp started on a
  card (`swipe`) and a row dragged sideways with a vertical drift inside it (`row-in-scroll`); and `extra-d1`: two
  cards laid flush in a `Column`, a panel row selected and unselected by the app (`panel-select`), a long row in a
  180 wide panel (`narrow`).
- **the sample as it is**: `FieldUiSample(SampleSection.Containment)` in a 1280 × 900 dp window, cropped to the
  «Cards» group, dark and light at density 1, dark at density 2: at rest, «Keyboard» pressed and let go (selects,
  `select`) and again (`unselect`), «Mouse» dragged 80 dp (`row-drag`), the header's «Reduced motion» switched on,
  the card pressed under it, and switched off (`rm-press`) (`sample-<pass>-<step>.png`).

What holds, looked at in every sheet and read from the logs: the card is the page's block, 88 tall, its words 16 in;
a long title wraps and the card grows (`dark-d1-long.png`); pressed, it squashes in place over 70 ms with the accent
edge and fill and a tap's ring, and lets go the same way; selected, it lights its surroundings and breathes; a mouse
over it changes nothing (D18, `dark-d1-hover.png`: zero diff); the disabled card takes no press and lights nothing
(`dark-d1-disabled-press.png`: zero diff); a press dragged off the card cancels and plays its release; the panel's rows
join with dividers, a pressed row stands as a block of its own over its slot, a dragged row tears with `card.gap`, a
neck centred under the finger narrowing to its break at 75 % (the page's «Отрыв» drawn the same way:
`../../field-core/src/desktopTest/snapshots/design/FieldCard_PanelTearing_Dark.png`), lights fully past 24 dp with
the stronger reach, and grows back over `field.merge`; cards never delete, a row dragged past 110 dp comes back; a
separated row parts over `field.split` and joins over `field.merge`; under reduced motion everything is there at once,
no wave, no neck, and switching it off moves nothing (`dark-d1-rm-toggle.png`, `sample-dark-d1-rm-press.png`); in a
scroll the cards' blocks follow their content in the same frame (`lab-log-scroll-d1.txt`: prim y = node y in every
frame) and neither a swipe nor a sideways drag clicks; both themes draw the same geometry; at density 2 every prim
stands at the same dp as at 1 and the sheets are the d1 ones doubled.

## Findings

### F-card-01 — on release the subtitle turns muted while the card still stands on the accent fill (local)

`FieldCard` sets the words' colour (`FieldTheme.onAccentFill`) from the press and the selection as states, while the
block draws them as values tweened over 70 ms. A press let go on a card that does not stay selected (the second
click of the sample's «Keyboard», any press on a card without `selected`, a press cancelled by dragging off) turns
«Connected» muted in the frame of the release while the card stands pressed and accent-filled for two more frames
and fades over the next three: muted on the accent fill for 64 ms, at 4.68, 4.69, 5.03, 5.65 measured in the dark
theme and 4.50, 4.51, 4.80, 5.47 in the light (`dark-d1-press-unselect.png` and `light-d1-press-unselect.png`
up+144…up+192; `lab-log-*.txt` `press-unselect`; the sample the same, `sample-dark-d1-unselect.png` up+144…up+208,
`sample-log-dark-d1.txt`; `dark-d1-press-cancel.png` mv+160…mv+192). The other way, a press turns the words to the
text colour two frames before the fill starts (`dark-d1-press-select.png` dn+16, dn+32: p 0, «Connected» white on
the resting card).

- tokens.json `color.rules.onAccentFill` and B-64: no `muted` on a selected or pressed fill, under 4.5:1 there;
  `cmp-ui-component` §4: the word turns over when its ground is halfway. The panel's rows already turn on the drawn
  values (`FieldPanel.kt`, `PanelRow`: `s ≥ 0.5 || p ≥ 0.5`).
- Local: `FieldCard.kt`.

### F-card-02 — a card's selection turns in one frame (local)

`FieldCard` hands the block `selected = if (selected) 1f else 0f`: a selection changed by a click shorter than a
frame or by the app goes from the resting block to the accent edge, fill
and light in one frame and back (`dark-d1-quick-select.png` +16: 26 002 px, the light at +32; `quick-unselect` +16:
25 841 px; `lab-log-dark-d1.txt`: `s` 0 → 1 in one frame). A held press hides it under the press's own fill, so the
sample's click shows little (`sample-dark-d1-select.png` up+144).

- The design draws the selected card still; the engine turns every state over a tween (`tw`), and the kit's chip and
  toggle button (B-89 F-buttons-02) turn their selection over 160 ms, smoothstep, instant under reduced motion. The
  same block turned selected: the kit decides the same (D14), queued for the owner with the other D14 motion.
- Local: `FieldCard.kt`.

### F-card-03 — a panel row selected by the app turns in one frame (reported: `FieldPanel.kt`, shared with the list)

`FieldCardPanel(selected = …)` passes the boolean to the engine row (`SwipeRow.selected` → `s = 1`), so a row selected
or unselected stands lit or unlit in one frame (`extra-d1-panel-select.png` on+16, off+144: about 20 500 px each;
`lab-log-extra-d1.txt`). Same class as F-card-02; the cause is in `SwipePanel` (`FieldPanel.kt`), which `FieldList`
shares, and in `SwipeRow`'s boolean (engine/). Reported.

### F-card-04 — a dragged row stands still through the slop and then jumps 20 dp in one frame (reported: `FieldPanel.kt`)

`rowGesture` waits for `awaitHorizontalTouchSlopOrCancellation` and only then sets `dx` from where the pointer went
down: the row stays at 24 while the pointer travels the slop, then moves to 44 in one frame, its gap 0 → 7 dp (the
row under it 13 dp down) and its light 0 → 0.83 in the same frame (`dark-d1-row-drag.png` mv+144 → mv+176;
`lab-log-dark-d1.txt` `row-drag`; by mouse the same, `row-drag-mouse` mv+160 → mv+192; in the sample,
`sample-dark-d1-row-drag.png`; inside a scroll, `scroll-d1-row-in-scroll.png` mv+112 → mv+144). The prototype's row
follows the pointer from the first move. The cause is the panel's gesture, shared with the list's swipe: reported.

### F-card-05 — the card panel draws the swipe prototype's action plate under a dragged row (reported: `FieldPanel.kt`; the page against the engine)

`PanelLayout` draws the prototype's plate (`c`, the surface at `|dx| / 24`) under the first dragged row whatever the
panel; it is the ground the list's trash stands on. The Containment page's «Перетаскивание» draws a dragged card on
the ground with nothing beside it (`FieldCard_Dragged_Dark.png`: `#0B1014` in the strip left of the card), and cards
never delete; the kit's card panel shows a strip of the surface beside the dragged row, plain in the light theme
(`light-d1-row-drag.png` mv+176 on, a white strip left of «Mouse»; parity does not see it: the surface stands 11–13
levels off the ground, under its threshold of 16). The draw is in `FieldPanel.kt` (`style.deletes` would gate it), and
where the engine and the page disagree it is the owner's (D4): reported.

### F-card-06 — a row's content taller than its row runs under the next row (reported: `FieldPanel.kt`; B-25's decision)

A row's content is laid in the row unclipped, and the next row is drawn over it: a three-line name in a 180 wide
panel shows two lines and the top of the third cut by the next row's block (`extra-d1-narrow.png`). B-25 decided
«content taller than a row is the caller's to fit»; what a caller sees when it does not is half a line. A clip, or an
ellipsis on the kit's side, is the owner's; the code is `PanelRow` in `FieldPanel.kt`, shared with the list.

### F-card-07 — a touch scroll started on a card presses it first (reported: `shape/`)

A swipe that starts on a card presses it while the pointer travels the scroll's slop: the card squashes, takes the
accent fill and its words turn over (`scroll-d1-swipe.png` dn+16…mv+160, `lab-log-scroll-d1.txt`: `p` 0.44, 0.98,
0.55, 0.02 on «Card 2» as it scrolls away), with a tap's ring; it does not click. `fieldClickable` (`shape/`) is
Compose's `clickable`, whose press is not delayed inside a scroll on the desktop JVM. A mouse wheel never presses; a
phone's touch scroll was not run. Reported for `shape/` and B-57.

### Seen, already known or not a defect, not reported

- Two `FieldCard`s laid flush keep both edges and do not grow together (`extra-d1-flush.png`): B-25 gives merging to
  `FieldCardPanel` (rows of one height) and draws a card on its own as a block; an API decision, recorded there.
- After a theme switch the light takes its new colours a frame late (`dark-d1-theme.png` +16, +32): the light one
  frame behind a source that switches instantly (host/).
- A row dragged past the panel's left edge is drawn past it and cut only by the host (`dark-d1-row-drag-far.png`):
  FieldHost not clipping a component's block to its bounds.
- In the last frame before a row joins, the neck is centred on where the finger let go and does not reach the left
  80 dp, which show the slit's edges for that frame (`dark-d1-row-drag.png` up+960): the engine's `swipeList`, ported
  1:1 (D3).
- A focus taken by a pointer shows no ring until a key is pressed (`*-key.png` f+16…f+48, the ring from dn+64): D18.
- Under reduced motion the pressed card is the pressed block with the brightness shift (`dark-rm-d1-press-select.png`):
  the shape's.
- A click whose press and release land in one test frame sends a tap and a release at the same place and time, which
  cancel: no ring (`*-quick-select.png`). A finger's press lasts longer than a frame; a test artefact.

## Fixes

Filled in below as each local finding is fixed.
