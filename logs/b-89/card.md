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

### F-card-08 — a light whose last source switches off with no wave alive stays lit (reported: `host/`)

When the last source on a host stops emitting while no impulse lives — any selection change under reduced motion,
or a selection the app takes away without a press — the unselected block keeps its light: the glow round it, the
accent cast on its edge and fill, and its muted subtitle standing on that cast at 5.07 (`dark-rm-d1-press-unselect.png`
up+144 on and every later step of that pass, `lab-log-dark-rm-d1.txt`: `s 0.00 p 0.00`, `cr` 5.07 against 6.89 before
the card was first selected; `extra-d1-panel-select.png` off+144…off+256, a panel row unselected by the app, `cr`
10.84 against 14.75). It stays until something else wakes the clock with a source or a wave. Cause:
`FieldHostState.run` sleeps without a tick when `anySource()` is false, so the wake-up sent by the source going off
never refills the light, and `images` and `lightFrame` keep the last lit frame. Not the known one-frame lag: the frame
never comes. Reported for `host/`.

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

| Finding | Commit | Kept test (`FieldCardBehaviourTest`) | Mutant | Killed |
|---|---|---|---|---|
| F-card-01 | `18fe5b8` | `a card's words turn over with the fill they stand on, frame by frame` — two real presses (one selecting, one unselecting), 24 frames each; in every frame the subtitle's laid-out colour (unmerged text node, `GetTextLayoutResult`) is `text` exactly while the block's drawn `max(p, s)` is at least 0.5, `muted` otherwise | `onFill = selected \|\| drawnPress >= ON_FILL_FROM` → `selected \|\| (pressed && enabled)` (the state, as before) | yes: «frame 1: [p=0.0 s=0.0 text] ==> expected: <Color(0.6196…)> but was: <Color(0.9254…)>» |
| F-card-02 | `fd7fc53` | `a card's selection turns over 160 ms, at once under reduced motion` — the app selects and unselects; the block's `s` frame by frame: no step of 0.25 or more, five frames or more between 0.05 and 0.95, settled; under reduced motion at its target in the first frame | `tween(TURN_MS, …)` → `tween(0, …)`; on the final code `drawnSelection = if (reduced) selectTarget else turn.value` → `turn.value` | yes, both: «the selection steps by 1.0 in a frame: [0.0, 1.0, …]»; «under reduced motion at once: [0.0, 1.0, …]» |
| F-card-02, after | `abf0b3e` | `a press that selects hands its fill to the selection, with no dip between them` — a real press by touch and by mouse held 200 ms and let go; for 20 frames the block's `max(p, s)` stays above 0.99 | `if (turn.value < held) turn.snapTo(held)` removed | yes: «the card stays on its fill from the press into the selection: [1.0, 1.0, 0.867, 0.564, 0.234, 0.352, 0.5, …]» |

How each is fixed:

- F-card-01: `FieldCard` eases its own copy of the press over the shape's 70 ms (`PRESS_MS`, smoothstep; the target
  itself under reduced motion), which runs in step with the block's, and reports the accent fill
  (`LocalFieldOnAccentFill`) once the drawn press or the drawn selection is half-way (`ON_FILL_FROM` 0.5, the
  `cmp-ui-component` §4 rule the panel's rows already follow). The press's target follows the shape's (`pressed &&
  enabled`), no longer `onClick != null`.
- F-card-02: the selection is an `Animatable` turned over 160 ms, smoothstep (`TURN_MS`: the prototype's
  `tw('chip', …, 160)`, the chip's and the toggle button's), snapped under reduced motion. **Decided** (D14; the page
  draws the selected card still), queued for the owner with the other D14 motion. The first version (`fd7fc53`)
  made the sample's own click worse, and its after-frames showed it: a held press that selected eased out over 70 ms
  while the selection eased in over 160, and the card dipped towards rest for three frames, its subtitle muted for two
  (`max(p, s)` 1.0 → 0.23 → 1.0). `abf0b3e` starts the selection from where the press stands, so a press hands its
  fill straight to the selection; unselecting needs nothing, as the slower selection already covers the faster
  press.

Goldens: none re-recorded. `FieldCardTest`'s parity against the Containment page reads the same pixels (every state
is a still one). No public signature changed (the ABI dump was not updated).

After-frames, looked at (the same lab and sample passes, `/private/tmp/b89-card/after/`; the frames above are under
`before/`):

- F-card-01: `after/dark-d1-press-unselect.png`, `after/light-d1-press-unselect.png`, `after/sample-dark-d1-unselect.png`
  — «Connected» stays the text colour while the card stands on its fill and turns muted once the fill is under half:
  the lowest muted contrast in any frame of any pass is 5.22 (dark) and 5.32 (light) on a third-lit fill, against
  4.50…4.69 on the full fill before (`after/lab-log-*.txt`, `after/sample-log-*.txt`); on a press the word turns with
  the fill at dn+80, not at dn+16 (`after/dark-d1-press-select.png`); a cancelled press the same
  (`after/dark-d1-press-cancel.png` mv+224).
- F-card-02: `after/dark-d1-quick-select.png`, `after/dark-d1-quick-unselect.png` — the selection turns over ten
  frames, `s` 0.03, 0.10, 0.22, 0.35, 0.50 … 1.0, the light with it; `after/light-d1-press-select.png`,
  `after/sample-dark-d1-select.png` — a press that selects stays on its fill from the press into the selection (`s` 1.0
  from up+160 while `p` eases out); `after/dark-rm-d1-*.png` — under reduced motion every change in one frame, as
  before.
- Everything else as before: the press, the tap's ring, hover, the disabled card, the theme switch, density 2, the
  panel (untouched).

Gate, on the branch's head with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest
:sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue --rerun-tasks` — 291 tests in 101 classes,
none failed (read from the JUnit XML). ktlint found the three new tests' long lines; `ktlintDesktopTestSourceSetFormat`
wrapped them (`style` commit), and both checks are clean on a second run, with `FieldCardBehaviourTest`'s 10 tests
green after it.

## Not verified

- The browser, iOS and Android: not run; the change is common code with no platform part. F-card-07 depends on how
  each platform delays a press in a scroll, and was seen on the desktop JVM only.
- A screen reader: only the semantics tree was read; nothing about it changed.
- F-card-03…08 are for the shared panel, `shape/`, `host/` and the owner; nothing was changed for them.
