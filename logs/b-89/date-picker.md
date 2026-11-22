# B-89 — date picker: `date-picker` (FieldDatePicker and FieldDateRangePicker)

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldDatePicker` and
`FieldDateRangePicker` (`FieldDatePicker.kt`), components.json `date-picker` («ширина 328, день 32 × 32 в ячейке
42 × 38», radius 2, «шапка 80 с линией акцента, панель кнопок 44», «дата 28 / 36 · 300, дни 14 / 20», touch «ячейка
42 × 38: ниже нормы 48» — research D15, «язык и первый день недели задаёт приложение» — B-74), R4-Selection's «Выбор
даты» («Сегодня 19 в рамке, выбрано 24, наведение 26, фокус 11, недоступны 5 и 6») and «Диапазон: 17 – 24». The
engine (R5-Medium) has no date picker: every motion below is the kit's (D14), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held before `setContent`,
the window captured through its tagged root, frames 16 ms apart (32 ms for month and key strips), a per-frame log
(pixels changed by more than 6 in a channel from the frame before, with the changed box; every 32 × 32 day block
registered on the host with its place, kind, `s`, `p` and alpha; the focused node; the clicks), under
`/private/tmp/b89-date-picker/before/`:

- **the sample as it is** (`sample-<pass>/`): `FieldUiSample(Selection)` in 1280 × 900 dp scrolled to «Date and
  time» (a picker on the 24th and a range 17–24, today the 19th). Steps: rest; 26 tapped (`select-26`); the range
  restarted on 10 and ended on 14; next and previous month; the keyboard from 11 (Right, Down, Left, Enter, Tab).
  Passes `dark-d1`, `light-d1`, `dark-d2` (density 2), `rm-d1` (the header's «Reduced motion» on).
- **a lab as an app composes it** (`lab-<pass>/`): a `FieldHost` in a `FieldTheme` (breathing off), 720 × 470 dp,
  both pickers side by side, today the 19th, the 5th and 6th of every month unavailable, the month set by the app.
  Steps: a day selected by a tap and back (`select-26`, `select-24`); a press held 240 ms (`press-hold-12`); a press
  dragged off and cancelled (`press-cancel-12`); today selected and back (`select-today-19`, `back-to-24`); the mouse
  across days and away (`hover`); a mouse click on 26 (`mouse-click-26`); a tap on a disabled day
  (`disabled-tap-5`); next ×2 and previous ×2 (`month-*`); the keyboard from 11 — Right ×3, Down, Up ×2, Left ×4 onto
  the disabled 6th, Enter (`keys-11`); from 4 Right ×4 onto the disabled 5th (`keys-disabled`); across months from
  the 30th (`keys-across`); the range — a start on 10, its end on 14, another start on 20, its end before it on 12
  (`range-*`); months of 28, 30 and 31 days in 4, 5 and 6 weeks with the week starting Monday, Sunday and Saturday
  (`month-<y>-<m>-<mon|sun|sat>`: February 2027, February 2026, August 2026, November 2026); German names, a long
  headline, range headline and month title (`long-names*`); reduced motion (`rm-*`); the theme switched. Passes
  `dark-d1`, `light-d1` (everything), `dark-d2`, `light-d2` (all but the months, the names and reduced motion), and
  `keys-frames` (the arrow keys across a month, key down and key up apart, every frame).

What holds, looked at in every sheet: the page's layout in both pickers, both themes and at density 2 — the title,
the headline over the accent line, the month and its arrows, the weekdays, today framed, the selected block lit, the
unavailable days in `color.disabled`, the bar and its dividers (`lab-*/rest.png`); the week starts on the app's day,
the names turning with it and the first day under its weekday, in four, five and six weeks (`month-2027-2-mon` four
weeks, `month-2026-2-mon` five, `month-2026-8-mon` and `month-2026-11-mon` six; `-sun`, `-sat`); a press squashes the
block over 70 ms and the day is picked on the release, not the press (`press-hold-12.png`: picked at +272, after the
lift at +256); a mouse over a day tints it, never a selected one, and the tint follows the mouse off the day
(`hover.png`); a disabled day answers no tap and draws nothing (`disabled-tap-5.png`, diff 0); the arrows turn the
month (`month-next.png`); Up, Down, Left and Right move the ring by a day and a week, Enter picks
(`keys-11.png` +146…+716, +1286); the range starts, ends and restarts, its band across the cells and its ends the
selected block (`range-*.png`); reduced motion turns at once (`rm-select-26.png`); the sample draws as the lab.

## Findings

### F-date-picker-01 — selecting a day is a one-frame cut, on both days and the range's band (local; D14)

A tap on 26 with 24 selected: in the frame of the click 24's accent edge and fill are gone (its block no longer
registered) and 26 stands selected whole (`s` 0 → 1.00 in one frame, log) — `lab-dark-d1/select-26.png` +64,
`lab-light-d1/select-26.png` +64, `sample-dark-d1/select-26.png` +64; today the same (`select-today-19.png` +64,
`back-to-24.png` +64). In the range picker the band across the days between the ends appears and leaves with the ends
in one frame: `range-end-14.png` +64 (band 10–14 whole), `range-start-10.png` and `range-start-20.png` +64 (17–24 and
10–14 gone at once).

- The page draws no turn; the kit's selections turn over 160 ms on the smoothstep — the chip's `tw('chip' + i,
  s.chip[i], 160)`, the toggle button, the checks (F-buttons-02, F-checks-switch-01, D14). The day's block, its accent
  and its light turn with it; the band fades with the turn; the number's weight switches at once, as the page's `sty`.
- Local: `FieldDatePicker.kt` (`DayCell`'s `selected = if (selected) 1f else 0f`, `visible = selected || …`, the band
  drawn whole).

### F-date-picker-02 — a plain day's press block pops in whole and leaves in one frame (local)

A press on a day with no block (not selected, not today): the block with its edge stands whole in the first frame
(`p` 0, alpha 1: `press-hold-12.png` +32, `press-cancel-12.png` +32); a press that ends without a click — the finger
dragged off — removes it in the frame of the cancel while the press is still 1.0 (`press-cancel-12.png` +144 → +160:
`p1.00` then no block; `lab-dark-d2/press-cancel-12.png` the same).

- The class of F-buttons-01 (a shapeless control's press block comes and goes over the press's 70 ms).
- Local: `FieldDatePicker.kt` (`visible = … || (enabled && pressed)`, `kind` switched by `pressed`).

### F-date-picker-03 — crossing a month by the keys, the ring stands on the wrong day for two frames (local)

Right from November 30th: the month turns to December and the ring stands on December 30th for two frames before
it moves to the 1st (`lab-keys-frames/keys-r30.png` +48, +64; the 1st ringed at +80); Up from the 2nd the same into
October (`keys-u2`, log). The days are composed by their place in the loop, so the cell that held the focus — and
any press or hover it had — is reused for the same number of the next month, wherever it now stands.

- `cmp-ui-component` §3: state belongs to what it describes; a day's focus, press and hover are that date's.
- Local: `FieldDatePicker.kt` (the `for` over the days without a `key`).

### F-date-picker-04 — the arrow keys cannot pass an unavailable day (local; D14)

An arrow onto an unavailable day asks it for the focus, which it refuses (it is not focusable), and the focus stays
where it was: from the 7th Left ×4 never leaves the 7th (`lab-dark-d1/keys-11.png` +830…+1204, log `node62` ×9); from
the 4th Right ×4 never leaves the 4th (`keys-disabled.png`, log). Across a month it is worse: Down from November
29th onto December 6th (unavailable) leaves the ring on December 29th, a day the keys never went to
(`lab-keys-frames/keys-d29.png` +48…+160).

- The page draws two unavailable days in a row (5 and 6) and nothing of the keys. Decided here (D14): an arrow skips
  the unavailable days in its direction — by a day or a week — for up to a year; with none in a year the focus stays.
- Local: `FieldDatePicker.kt` (`move`).

### F-date-picker-05 — a long headline or month title crosses the padding, the arrows and the block's edge (local)

German names, as an app passes them: «Donnerstag, 7. September» runs past the right padding to 6 dp beyond the
block's edge; a longer range headline is cut at a space and reads as another range, «17. November – 24.» for
«17. November – 24. Dezember 2026», and «Donnerstag, 17.» for a start alone (`lab-dark-d1/long-names.png`,
`long-names-noend.png`); a month title of «Septembre et Novembre de l'année 2026» runs under the previous-month
arrow (`lab-light-d1/long-names.png`). The title and headline have the block's 328 to measure in from 16 dp in;
the month title has the same, under the arrows.

- `cmp-ui-component` §9, plakat-ui's rule the kit keeps: a word ends in an ellipsis; Compose's cut at a space under
  `maxLines = 1` looks finished. Decided here (D14): the title and the headline end in an ellipsis inside the 16 dp
  padding (296 dp); the month title in an ellipsis before the previous arrow's target (212 dp).
- Local: `FieldDatePicker.kt`.

### F-date-picker-06 — the month turns in one frame (reported: a look the design does not draw)

The arrows, or a key across a month, swap the whole grid and the title in one frame (`month-next.png` +64,
`sample-dark-d1/month-next.png`, log `changed=16637` in one frame). The page draws one month and the engine no picker;
a slide or a cross-fade of the grid would be a new look for the kit — the owner's call. Nothing in the frame is wrong:
the old month's last frame and the new one's first.

### F-date-picker-07 — Tab walks every day of the month (reported: the keyboard's model)

Tab from a day moves to the next day (`sample-dark-d1/keys`, log: Tab from 18 to 19), so reaching the bar's OK
takes up to 31 Tabs, and Shift+Tab as many back. The arrows already move within the grid. One Tab stop for the grid
— the selected day, else today, else the first available — with the arrows inside it (a roving focus, as WAI-ARIA's
date grid) would change how every keyboard user meets the picker: the owner's call. The page draws the ring on one
day (11) and no order.

## Not raised

- Long weekday names ellipsize («Dienst…», «Donn…») and stand edge to edge in their
  cells of 42 (`long-names.png`): `FieldDateNames.weekdays` are the short names by its KDoc.
- The 24th's light stays a frame on its place after the selection moves (`select-26.png` +64, `month-next.png` +64),
  and a month or a re-keyed picker can leave the old sources' light standing where no source is (`month-2026-8-sun.png`,
  `month-2027-2-sat.png`: a lit cell on the 7th, the 17th and the 24th with no block): known and reported — the light
  one frame behind a source that switches instantly, never redrawn when the last source switches off with no wave
  alive (`host/`).
- The pressed-then-cancelled day keeps a faint square of the medium's brightness while the wave lives
  (`press-cancel-12.png` +176…+432): known — shapes with alpha 0 drawing the medium's brightness (`shape/`).
- The hover tint is a cut (`hover.png` +48, +144, +240): known kit-wide.
- The theme switches in one frame (`theme-switch.png` +64): the app's switch.
- The focus ring moves a frame after the key (the `withFrameMillis` before `requestFocus`): 16 ms, the ring never
  wrong in between (`keys-11.png`).

## Fixed

Each in `FieldDatePicker.kt`, with a kept test in `FieldDatePickerMotionTest`, and a mutant killed after the commit
(the one line changed, the aimed test run, its `<failure>` read in the JUnit XML, the file checked out again):

| Finding | Commit | Kept test | Mutant | Killed by |
|---|---|---|---|---|
| F-date-picker-03 | `f88e5ba` | an arrow across a month never rings the old day's number in the new month | `key(date) {` → `run {` | «a frame rings December 30th: [Dec:30, Dec:1, …]» |
| F-date-picker-04 | `2cf1d69` | the arrow keys pass the unavailable days in their direction | the skip's `while (!enabled(to) && …)` → `while (false && …)` | «Right from the 4th, past the 5th and 6th ==> expected: <7> but was: <4>» |
| F-date-picker-02 | `1d42b2a` | a plain day's press block comes and goes over the press, not in one frame | `alpha = if (standing) 1f else shown` → `alpha = 1f` | «the block's alpha steps by 1.0 in a frame: [0.0, 0.0, 1.0, …, 1.0, 0.0 …]» |
| F-date-picker-01 | `4b5c626` | a day's selection turns over 160 ms, leaving one day and arriving on the other | `turn = rememberTurn(selected)` → `if (selected) 1f else 0f` | «the 24th leaving: the selection steps by 1.0 in a frame» |
| F-date-picker-01 | `4b5c626` | a range's band fades over the turn | `bandTurn = rememberTurn(band != null)` → `if (band != null) 1f else 0f` | «the band steps by 42 of 42 in a frame» |
| F-date-picker-05 | `58ea64c` | long names end in an ellipsis inside the padding and before the arrows | the headline's `widthIn(max = 296 dp)` dropped | ««Donnerstag, 24. September 2026» ends at 344.0 dp, its room at 312.0» |
| F-date-picker-05 | `58ea64c` | (same) | the month title's `widthIn(max = 212 dp)` dropped | ««Septembre et Novembre de l'année 2026» ends at 270.0 dp, its room at 228.0» |

- F-01: D14, the numbers: a day's selection turns over 160 ms on the smoothstep, instant under reduced motion — `s`,
  the block's alpha (`max(turn, press)` for a day that is not today) and so its light; a range's band fades over the
  same turn, drawn with the band it last stood on while it fades; the number's weight still switches at once.
- F-02: the block of a day with none at rest (not selected, not today) takes the press's 70 ms smoothstep as its
  alpha, instant under reduced motion, as the text button's (F-buttons-01).
- F-03: every day is composed under `key(date)`: a month turned by the keys disposes the old cells, so for the frame or
  two before the target takes the focus no day is ringed; a press or a hover no longer moves to another date.
- F-04: D14: an arrow skips the unavailable days in its direction, by a day or a week, for up to 366 days; with none
  available in that span the focus stays.
- F-05: D14: the title and the headline end in an ellipsis within `328 − 2 · 16 = 296` dp; the month title within
  `252 − 48 / 2 − 16 = 212` dp, before the previous arrow's target. `softWrap = false`, so no cut at a space.
- The four `FieldDatePicker_*` parity cells measure as before (97, 95, 6, 6 px). No public API changed, so no
  `updateKotlinAbi`.

### After

The same throwaway tests, re-run on `58ea64c`, to `/private/tmp/b89-date-picker/after/`:

- F-01: `after/lab-dark-d1/select-26.png` — 24's accent, fill and light fade as 26's arrive, crossing at +160 (log:
  `s0.50 a0.50` both), done at +240; `after/lab-light-d1/range-start-20.png` — the band 10–14 and its ends fade over
  +64…+224 as 20 turns in; `rm-select-26.png` instant (log: `s1.00` at +64); density 2 the same
  (`lab-dark-d2/log.txt`).
- F-02: `after/lab-dark-d1/press-cancel-12.png` — the block rises with the press (log `a0.13 … a1.00`, +64…+128) and
  fades after the cancel (`a0.87 … a0.02`, +192…+240); `rm-press-12` instant.
- F-03: `after/lab-keys-frames/keys-r30.png` — no ring at +48 and +64, the 1st ringed at +80; `keys-u2`, `keys-d29`
  the same (log `focus=-` then the target).
- F-04: `after/lab-dark-d1/keys-11.png` — Left from the 7th lands on the 4th, then 3, 2, 1 (log); `keys-disabled.png`
  — Right from the 4th lands on the 7th; `lab-keys-frames/keys-d29` — Down from November 29th lands on December 13th.
- F-05: `after/lab-light-d1/long-names.png` — «Donnerstag, 1. Septe…», «17. November – 24. D…», «Septembre et
  Novembre de l'an…» clear of the arrow.
- Everything else as before: the press and pick on the release, hover, today, disabled days, the month turn, the
  weeks and first days, the range's building, the sample, both themes, density 2.

## Not verified

- Android, iOS and the browser: not run (see the gate for what compiles).
- A real window's focus when the focused day is disposed (F-03): in the test runtime the focus is empty for a frame
  or two, then on the target.
- A real touchscreen and trackpad; right to left; a screen reader walking the grid.

## Gate

On `58ea64c` with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck --continue` (with `:field-core:compileKotlinWasmJs` and
`compileKotlinIosSimulatorArm64`) — 372 tests in `field-core` and `sample`, none failed or errored (read from the
JUnit XML); wasm and iOS compile; ktlint found import order and wrapping in `FieldDatePickerMotionTest`, formatted by
`ktlintFormat` in `0ab670a`, after which both ktlint checks are clean and the date picker's three test classes pass
again on the head. Android was not compiled.
