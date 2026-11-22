# B-89 — chip: `chip` (FieldChip and its assist, filter, input and suggestion kinds)

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldChip`,
`FieldFilterChip`, `FieldAssistChip`, `FieldInputChip` and `FieldSuggestionChip` (`FieldChip.kt`), components.json
`chip` («высота 34, ширина по подписи», radius 2, «отступ 12, значок 24, зазор 8 между чипами», «14 / 20», touch 48,
«виды: действие, фильтр, ввод, подсказка»), R4-Selection's «Чип» and «Виды» rows, R5-Medium's `chip` (a block
`s: tw('chip' + i, s.chip[i], 160)`, `p: held('chip' + i)`, the label's colour and weight switched at once by `sty`),
and B-80 (the filter chip's check and width over the turn), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

A throwaway test in each module (deleted before committing), `runSkikoComposeUiTest` with the clock held before
`setContent`, the window captured through its tagged root, frames 16 ms apart (32–48 ms for rest and key strips), a
per-frame log (pixels changed by more than 6 in a channel from the frame before, with the changed box; every chip
block registered on the host with its x, width, `s` and `p`; the focused node; the clicks), under
`/private/tmp/b89-chip/before/`:

- **the sample as it is** (`sample-<pass>/`): `FieldUiSample(Selection)` in 1280 × 900 dp, the «Chips» group
  (Vibration and Nearby selected, Add, Keyboard with its remove, Speaker). Steps: rest; Vibration unselected and
  selected by a tap; Nearby the same; Add, the Keyboard's remove and Speaker tapped; a mouse press on Vibration dragged
  90 dp off and released (`chip-cancel-mouse`); the keyboard along the row (Space, Tab, Enter, Tab ×4). Passes
  `dark-d1`, `light-d1`, `dark-d2` (density 2, window 2560 × 1800 px), `rm-d1` (the header's «Reduced motion» on).
- **a lab as an app composes it** (`lab-<pass>/`): a `FieldHost` in a `FieldTheme` (breathing off), 640 × 600 dp: the
  five kinds in a row; the five disabled (a selected chip and filter chip among them); long labels in widths of 140
  and 170 and a 64-letter filter chip in 600; eight filter chips with no width in a `horizontalScroll` row of 600; six
  in a `FlowRow` of 330; four input chips an app removes from a list by their remove. Steps: a chip and a filter chip
  selected and unselected by a tap (`chip-*`, `filter-*`); a press held 240 ms (`filter-hold`); a mouse press dragged
  off and released (`filter-cancel-mouse`, `chip-cancel-mouse`); two taps 48 ms apart (`filter-double`); the app
  turning the filter on, off, and on then off 64 ms later (`filter-by-app*`); the keyboard (`keys`: focus on the chip,
  Space, Tab, Enter, Tab to the input chip and its remove, Enter on it); the input chip's remove and body tapped;
  a tap on a disabled chip; the long chips selected; the scroll row's chips selected and the row swiped; the flow's
  chips selected (the row re-wraps); an input chip removed from the list; reduced motion on (select, unselect, a
  cancelled press); the theme switched. Passes `dark-d1`, `light-d1`, `dark-d2`, `light-d2`.

What holds, looked at in every sheet: the filter chip's check arrives and leaves with the selection's turn, 160 ms on
the smoothstep from the click — its place opens 12 → 38 dp, the icon fading in from 60 % of its size, and the chip
widening with it, the following chips moving with its end (`lab-dark-d1/filter-select.png` +80…+240, log: w 69 → 95);
the light follows the fill. A press squashes the block over 70 ms and the word is the text colour while pressed;
the click comes on the release, never on the press (`filter-hold.png`: the turn starts at +304, after the lift). Two
taps 48 ms apart turn the block back from where it stood (`filter-double.png`, s 1 → 0.90 → 1). A toggle by the app
turns like a tap (`filter-by-app-off.png`). Space and Enter toggle, Tab walks the row, the ring stands 3 dp outside
the chip and follows it as it widens (`keys.png` +502…+662). A disabled chip draws the disabled block, its words and
check in `color.disabled`, emits no light and answers no tap (`disabled-tap.png`, diff 0). Under reduced motion the
check, the width and the fill stand in the frame of the click (`rm-filter-select.png` +64). Both themes and density 2
draw the same (`lab-light-*`, `lab-dark-d2`, `sample-light-d1`, `sample-dark-d2`). With no width in a horizontal
scroll each chip is as wide as its words (B-59 holds; `hscroll-select.png`), and a chip widening there pushes the rest
along; the row swipes under a finger (`hscroll-swipe.png`). Long labels end in an ellipsis inside the padding, and an
input chip's label stops before its remove (`long-rest.png`).

## Findings

### F-chip-01 — a press that ends without a click leaves the word muted on the pressed fill (local)

A mouse press on an unselected chip dragged off the chip: the word turns `color.muted` in the frame the press is
cancelled while the pressed fill under it is still whole, and it fades only over the next frames — «Vibration» muted
on the full fill at +176 and +192 (`p` 1.00) and on the fading fill to +256 (`lab-dark-d1/chip-cancel-mouse.png`;
`sample-dark-d1/chip-cancel-mouse.png` the same; `lab-light-d1/chip-cancel-mouse.png`; `lab-dark-d2/*`). A filter or
assist chip's icon turns muted with it.

- tokens.json `color.rules.onAccentFill`, «all text on a selected or pressed fill uses color.text» (B-64), the rule
  the B-89 agents keep: the word stays the text colour while any of the fill is drawn (F-tabs-01,
  F-nav-bar-rail-01).
- Local: `FieldChip.kt` (`ChipImpl`'s `text` and the leading icon's tint read `selected || pressed`).

### F-chip-02 — unselecting turns the word and the check muted while the selection's fill fades (local)

A selected chip unselected — by a tap, Space, or the app — turns its word muted and 400, and a filter chip its check
muted, in the frame of the click, while the accent edge and fill are still whole (`s` 1.00) and fade over the next
160 ms: «Nearby» and its check muted on the accent fill from +64 to +192 (`lab-dark-d1/filter-unselect.png`;
`lab-light-d1/filter-unselect.png`, where the muted word on the light accent fill is plainly low in contrast;
`sample-dark-d1/chip-unselect.png` «Vibration» +64…+144; `filter-by-app-off.png` +32…+192).

- The same rule as F-chip-01 (B-64). The prototype's `sty` switches the colour at once, but its static page never
  draws a muted word on the fill, and B-64 made the rule the owner's; the weight still switches at once, as `sty` does.
- Local: `FieldChip.kt`.

### F-chip-03 — the remove's focus ring is a 48 dp square across the label (local; D14)

Tab onto an input chip's remove draws the focus ring around its 48 × 48 touch target: a square crossing the label's
last letters («Keyboa|rd»), standing 7 dp above and below the 34 dp chip and past its end (`lab-dark-d2/keys.png`
+972…+1182, cropped in `zoom/d2-remove-ring.png`; `sample-dark-d2/keys.png` +538, `zoom/sample-d2-keys-17.png`).

- The design draws the focus of the chip as a whole («Фокус») and no focus for the remove; `cmp-ui-component` §4: a
  ring hugs what it marks. Decided here (D14): the remove's ring stands inside the chip around its 36 × 34 area —
  `fieldFocusRing`'s inset form, the stroke centred 3 dp in, the corner the chip's radius — so it marks the remove
  without crossing the label or leaving the chip; the 48 dp target is unchanged.
- Local: `FieldChip.kt`.

### F-chip-04 — the chip's end jumps as its word turns 500 (local; D14)

A chip with no width is as wide as its word at the weight it has now; the word turns 500 in the frame of the click, so
the chip's end and every chip after it in a row step by 0.5–1 dp at once, before (or, for a chip with no check,
instead of) any turn: «Vibration» 80 → 81 at +64 (`lab-dark-d1/chip-select.png`, log), «Afternoon» 86.5 → 87 at
density 2 and every chip after it moving 0.5 (`lab-dark-d2/hscroll-select.png`, log), «Nearby» 68.5 → 69 before the
check opens (`lab-dark-d2/filter-by-app-flip.png`); back again on unselecting.

- The prototype's chips are boxes of 104 and never move; «ширина по подписи» says nothing of the weight. Decided here
  (D14): a chip with no width is as wide as its word at the wider of its two weights, so a selection never moves its
  end; a bounded chip is unchanged.
- Local: `FieldChip.kt`.

### F-chip-05 — the filter chip's check place steps back and forth by a pixel (local)

The check's place is three pieces — the padding's spacer, the icon's box and the gap — each a fraction of the turn in
dp, each rounded to whole pixels on its own; their sum is not monotonic in the turn, so the chip's end and its word
step backwards by a pixel while the check is leaving, and some frames do not move at all: widths 74, 74, 73, 72, 73,
71, 70 as `s` falls 0.21 → 0.05 (`lab-light-d1/filter-by-app-flip.png`, log; `lab-dark-d1/filter-by-app-flip.png`
72 → 73 at +176, diff 0 at +128).

- B-80: the chip «widens with it rather than jumping»; the place is one length, `12 − 4f + 24f + 6f` dp.
- Local: `FieldChip.kt`.

### F-chip-06 — a removed input chip vanishes in one frame (reported: a look the design does not draw)

An app removing an input chip from its list on the remove's click: the chip is gone in the next frame and the chips
after it jump left by its width and gap (`lab-dark-d1/list-remove.png` +64; log: «Trackpad» 230 → 131 in one frame).
The design draws no exit for a chip, and the chip cannot draw its own: the app removes it from the composition. An
exit (the chip shrinking to nothing as the filter's check does, the row closing behind it) would be an API the kit
does not have — a `FieldChipRow` or an `AnimatedVisibility`-like wrapper. The owner's call.

### F-chip-07 — the remove gives no sign of its own press (reported: a look the design does not draw)

The remove's shape is invisible (`visible = false`): a press on it squashes nothing and its icon stays
`color.muted`; only the medium's wave shows it (`lab-dark-d1/input-remove-tap.png` +32…+128,
`sample-dark-d1/input-remove.png`). The page draws the remove at rest only. A press tint on the icon (`color.text`
while pressed, as a pressed chip's own icon) would be D14; it changes the kit's look, so it is the owner's call.

## Not raised

- The word turns the text colour and 500 at the click, the fill turning after it: the prototype's `sty`.
- A long label in a bounded filter chip re-ellipsizes letter by letter as the check takes its room
  (`long-filter-select.png` +64…+240); and «Notifications and alerts», whole at 400 in 170 dp, ends «…aler…» at 500.
  The room shrinks with the check; the ellipsis follows it.
- A chip widening in a `FlowRow` moves the next chip to the next line in one frame (`flow-select.png` +176): the
  app's layout.
- A second toggle during the turn starts a 160 ms smoothstep from where the block stands, slow at its start
  (`filter-double.png`): the tween as D14 set it.
- Known and reported elsewhere: the ellipsized centred label standing right of its box — here «Notifications and…» in
  a chip of 140 ends 3.5 dp past its box and starts 5.5 dp in (`zoom/d2-long-centred.png`), more than the 2 px
  measured for the tabs (F-tabs-06, `type/FieldLabel.kt`); the invisible remove's plate taking the medium's
  brightness while pressed (`input-remove-tap.png` +80…+128); the waves under a press; hover on shapeless controls.

## Fixed

Each in `FieldChip.kt`, with a kept test in `FieldChipBehaviourTest`, and a mutant killed after the commit (the one
line changed, the aimed test run, its `<failure>` read in the JUnit XML, the file checked out again):

| Finding | Commit | Kept test | Mutant | Killed by |
|---|---|---|---|---|
| F-chip-01 | `f2f9167` | a press that ends without a click keeps the word the text colour while its fill shows | `onFill = selected \|\| pressed` (the fill not read) | «frame 1, the press fill 1.0 still drawn: expected text (0.925…) but was muted (0.620…)» |
| F-chip-02 | `a3d6ea9` | unselected, the word stays the text colour while the selection's fill fades | `onFill` without `s > 0` | «frame 1, the selection's fill 1.0 still drawn: expected text but was muted» |
| F-chip-05 | `10f88b6` | a filter chip's end only moves one way as its check comes and goes, at whole pixels | the place summed from three pieces rounded each | «narrowing, never wider (64 ms): [… 74, 74, 74, 73, 72, 73, 71 …]» |
| F-chip-03 | `dbb56e2` | the remove's focus ring stands inside the chip around the remove | the shape's own ring again (`ring = false` dropped) | «ring pixels above the chip: expected 0 but was 72» |
| F-chip-03 | `dbb56e2` | (same) | the new ring outside the remove's box (`inset = null`) | «ring pixels above the chip: expected 0 but was 68» |
| F-chip-04 | `943f056` | a chip with no width keeps its end as its word turns 500, a filter chip moves by its check alone | no reserve in the centred chip | «density 1.0: the chip's width and the next chip's place: [(80, 80), (81, 81) …]» |
| F-chip-04 | `943f056` | (same) | no reserve in a filter chip's label box | «density 1.0: the filter chip 80.0 → 107.0, expected 26 ± 0.5, actual 27» |
| F-chip-04 | `943f056` | (same) | the reserve measured at 400 only | «density 1.0: the filter chip 80.0 → 107.0 … actual 27» |

- F-01, F-02: the word and a leading icon are `color.text` while the chip is selected or pressed, or while any of the
  press fill (`held`, the shape's 70 ms smoothstep, instant under reduced motion) or the selection's fill (`s`) is
  drawn; the weight still turns at once, as the prototype's `sty`. The tabs' and the navigation bar's rule (B-64).
- F-03: D14, the number: the remove's ring is `fieldFocusRing`'s inset form on the remove's 36 × 34 box, the stroke
  centred `focus.offset` (3 dp) in, the corner `shape.radius`; it shows for the keyboard's focus only, as the shape's
  own ring did; the 48 dp target and its semantics are unchanged.
- F-04: D14: `FieldChip` and `FieldFilterChip` are as wide as their word at the wider of 400 and 500 (a
  `TextMeasurer` measuring both); the centred label is centred in that room, a filter chip's label box is at least
  that wide; a bounded width wins. Assist, input and suggestion chips never turn 500 and are unchanged. The ten
  `FieldChip_*` parity cells, at fixed widths, pass as they were.
- F-05: the leading place is one `Layout`, `12 + 26f` dp rounded once, the icon's clipping box `24f` wide at the
  icon's start.
- No public API changed, so no `updateKotlinAbi`.

### After

The same throwaway tests, re-run on `943f056`, to `/private/tmp/b89-chip/after/`:

- F-01: `after/lab-dark-d1/chip-cancel-mouse.png` — «Vibration» stays the text colour on the fading fill (+176…+256)
  and turns muted once it is gone (+272); `sample-dark-d1/chip-cancel-mouse.png` the same.
- F-02: `after/lab-light-d1/filter-unselect.png` — «Nearby» and its check stay the text colour while the fill fades
  (+64…+224), the weight 400 from the click, muted at +240; `lab-dark-d1/filter-unselect.png`,
  `sample-*/chip-unselect.png`, `filter-by-app-off.png` the same.
- F-03: `after/zoom/d2-remove-ring.png`, `after/zoom/sample-d2-keys-17.png` — the ring a small square inside the
  chip around the close icon, clear of «Keyboard», nothing above, below or past the chip.
- F-04: `after/lab-*/log.txt` «chip-select» — «Vibration» 81 dp in every frame, selected or not, at densities 1 and 2;
  the scroll row's chips after a selected one move only with its check.
- F-05: `after/lab-*/log.txt` «filter-by-app-flip» — widths 69, 70, 72, 75, 74, 74, 73, 73, 72, 71, 70, 70, 69: one
  way out and one way back.
- Everything else as before: the check's arrival and leaving, the press, the double toggle, the keyboard, disabled,
  long labels, the scroll row and the flow, reduced motion, both themes, density 2.

## Not verified

- Android, iOS and the browser: not run; see the gate for what compiles.
- A real touchscreen and trackpad: only the test's touch and mouse injection.
- Right to left: no frame taken.

## Gate

On `943f056` with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck --continue` (with `:field-core:compileKotlinWasmJs`,
`compileKotlinIosSimulatorArm64` and `compileAndroidMain`) — 363 tests in `field-core` and `sample`, none failed or
errored (read from the JUnit XML); the three other targets compile; ktlint found import order and wrapping in
`FieldChip.kt` and its test, formatted by `ktlintFormat` in `3803395`, after which both ktlint checks are clean and
`FieldChipTest` and `FieldChipBehaviourTest` pass again on the head.
