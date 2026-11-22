# B-89 — tabs: `tabs` (and the segmented control under it)

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldSegmented` and
`FieldTabs` over it (`FieldSegmented.kt`; `FieldButtonGroup` in the same file was the buttons agent's), components.json
`tabs` («как сегментированный переключатель: высота 48», «полоса 7, линия 2», «тот же компонент») and `button-group`'s
second form («переключатель: высота 48, линия 2 на отметке 44», «полоса выбора 7 dp над линией, разделители 1 × 18»,
«полоса переезжает за field.morph»), R4-Actions' segmented control, R5-Medium's `seg` (`tw('seg', s.seg, 280)`, the
bar `X + pos · sw`, `sw + 2` wide, the pressed cell `accDim` at `held`, the selection on release, the labels'
colour switched at once by `sty`), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

A throwaway test (deleted before committing), `runSkikoComposeUiTest` with the clock held before `setContent`, the
window captured through its tagged root, frames 16 ms apart (48–96 ms for rest and key strips), a per-frame log
(pixels changed by more than 6 in a channel from the frame before, with the changed box, and the focused node), under
`/private/tmp/b89-tabs/before/`:

- **the sample as it is** (`sample-<pass>/`): `FieldUiSample()` in 1280 × 900 dp, the Actions section. Crops of the
  «Segmented, tabs and a group» group (Day / Week / Month in 320, All / Nearby / Mine in 420) and of the header (Dark /
  Light in 200, Cyan / Amber / Violet in 300, the sections' tabs across the window). Steps: rest (`rest-actions`,
  `rest-header`); a touch held 96 ms Day → Month (`seg-tap`); a fast double selection, Week then Month 64 ms later
  (`seg-double`); a press held 240 ms and released (`seg-hold`); the mouse pressing Week, dragged 90 dp off and
  released there (`seg-cancel-mouse`); a finger pressing Week and sliding onto Month (`seg-cancel-touch`); the
  keyboard — focus on Day, Right, Right, Enter, Left, Space, Tab, Right (`seg-keys`); Nearby → Mine (`tabs-tap`); the
  header's theme (`header-mode`), accent (`header-accent`, `header-accent-back`), a section (`header-section`), two
  sections 48 ms apart (`header-section-double`), the keyboard on the sections' tabs (`header-keys`). Passes
  `dark-d1`, `light-d1`, `dark-d2` (density 2, window 2560 × 1800 px), `rm-d1` (the header's «Reduced motion» on).
- **the sample at a phone's width** (`compact-<pass>/`): 390 × 844 dp, the header on three lines and the sections'
  tabs in their `horizontalScroll`: rest, Amber, Communication, a finger swiping the row 240 dp left and lifting
  (`swipe`), a tab tapped after it, a mouse wheel over the row, Tab through every section. Passes `dark-d1`, `light-d2`.
- **a lab as an app composes it** (`lab-<pass>/`): a `FieldHost` in a `FieldTheme` (breathing off): 2 segments in
  200, 6 tabs in 390, long labels («Notifications and alerts», «Account settings», «Privacy») in 320, `selected = -1`,
  `selected = 5` of 3, an empty list, a disabled control, tabs with `fillMaxWidth` in a 390 box, and tabs with no
  width in a `horizontalScroll` row. Steps: rest, a tap on an item of each, a double selection on the six, the
  keyboard on the six. Passes `dark-d1`, `light-d1`, `dark-d2`, `rm-d1`.

What holds, looked at in every sheet: the bar travels Day → Month over 280 ms on the engine's smoothstep from the
release, the light following it (`sample-dark-d1/seg-tap.png` +128…+400); the selected word turns the text colour and
the old one muted at the release, as the prototype's `sty`; a second selection mid-travel turns the bar from where it
stands (`seg-double.png` +80, `lab-*/six-double.png` +64); the press fills the cell with the accent fill over 70 ms,
the word the text colour while pressed, and a release plays the medium's waves (`seg-hold.png`). Reduced motion: the
bar stands at the selection in the frame of the release and the fill cuts (`sample-rm-d1/seg-tap.png` +112). Both
themes draw the line, the bar, the dividers and the light as the page does, the light theme's light darkening its
neighbourhood (`sample-light-d1/*`, `lab-light-d1/rest.png`). The disabled control draws its line and an outlined bar
in `color.disabled`, emits nothing and answers no tap (`lab-*/disabled-tap.png`). Density 2 doubles every size and
stroke (`sample-dark-d2/*`, `lab-dark-d2/*`). The header's theme switch changes the whole header in one frame, with no
frame of a wrong state, and the bar then travels Dark → Light (`header-mode.png`, log: 184 k pixels at +16, 18 k at
+32, then only the bar). At a phone's width the sections' row scrolls under a finger and the wheel, the bar and its
light moving with it, and Tab brings each section into view with its ring (`compact-*/swipe.png`, `wheel.png`,
`keys.png`). Six tabs in 390 keep their words whole (`six-tap.png`).

## Findings

### F-tabs-01 — a cancelled press leaves the word muted on the accent fill (local)

When a press ends without a click — the mouse dragged off the item, a finger slid onto the neighbour — the word turns
`color.muted` in the frame the press is cancelled while the fill under it is still whole, and it fades only over the
next frames: `WEEK` muted on the full accent fill at +128, +144 and on the fading fill to +208
(`sample-dark-d1/seg-cancel-mouse.png`; `seg-cancel-touch.png` +96…+192; `sample-light-d1/seg-cancel-mouse.png` the
same; `sample-dark-d2/seg-cancel-mouse.png` +128…+192).

- tokens.json `color.rules.onAccentFill`: «all text on a selected or pressed fill uses color.text; color.muted is not
  used there» (B-64). The same defect as F-nav-bar-rail-01.
- Local: `FieldSegmented.kt` (`SegmentItem`'s label: `selected || pressedNow`, not the fill that is drawn).

### F-tabs-02 — a selection outside the items draws a lit bar outside the control (local)

`selected = -1` places the bar one item before the first, outside the control: a lit stub at the crop's left edge
(`lab-*/rest.png`, the «AA BB CC» row); choosing the first item then runs the bar in from outside over 280 ms
(`lab-dark-d1/none-then-first.png` +16…+304). `selected = 5` of 3 puts the bar 200 dp to the right of its control,
lit, under the next column of the lab (`lab-*/rest.png`, the bar standing alone right of «DD EE FF»). An empty list
draws a bar across the whole width, lit, over no items (`lab-*/rest.png`, the bottom row).

- `cmp-ui-component` §9: «an index of -1 (nothing chosen: no mark, and the mark arrives from nothing with no run and
  no event)»; `ComputedValuesTest` held only that these do not throw. The same defect as F-nav-bar-rail-04.
- Local: `FieldSegmented.kt`.

### F-tabs-03 — the arrow keys do nothing in the control (local; D14)

The items are tabs (`Role.Tab`), but only Tab moves between them: Right twice from Day leaves the focus on Day
(`sample-dark-d1/log.txt` «seg-keys»: `focus=[DAY]` at +242 and +388), Right and Left in the six tabs move nothing
(`lab-*/log.txt` «six-keys»: `focus=[TWO]` after both), Right and Left in the header's sections' tabs move nothing
(«header-keys»). Enter and Space select. The navigation bar and rail answer the arrows since F-nav-bar-rail-05; the
nav-bar-rail agent reported this group without them (F-nav-bar-rail-06).

- `cmp-ui-component` §4: «Keyboard: arrows within a group»; the design draws the ring and no key (D14). Decided here,
  as the bar's rule: Left and Right move the focus to the neighbouring item (mirrored right to left), wrapping at the
  ends; they never select (Enter and Space do); the ring and its place do not change.
- Local: `FieldSegmented.kt`.

### F-tabs-04 — long labels run up against the dividers (local; D14)

A label longer than its cell takes the cell's whole width: its ellipsis touches the 1 × 18 divider, and the next
label starts on it — «NOTIFICATION…|ACCOUNT SET…» with no room on either side of the divider
(`lab-dark-d2/long-tap.png`, cropped in `zoom/long-d2-rest.png`; `lab-*/rest.png`). The words read as one.

- The design draws only short words (the page's «День / Неделя / Месяц» in cells of 118.67) and says nothing of a long
  one; `cmp-ui-component` §9: «a word ends in an ellipsis». Decided here (D14): a label longer than its cell keeps
  8 dp from each side of it — the ring's own inset from the cell's left (`RING_LEFT`) — and ends in an ellipsis inside
  that; a word that fits keeps the whole cell, centred where it was, so no word is cut that would fit.
- Local: `FieldSegmented.kt`.

### F-tabs-05 — with no width the control collapses into its words (local)

Under no width — tabs in a `horizontalScroll` row with no `width` — the items shrink to their words, jammed
together («XXYYZZ»), the line has nothing to fill and is not drawn, and the bar is a 2 dp stub that, once another item
is chosen, leaves for infinity (`lab-dark-d1/nowidth-tap.png` +0, +16…; `lab-*/rest.png`). The sample avoids it only
by giving its compact sections' row an explicit `COMPACT_TAB × n`.

- `cmp-ui-component` §9, «No width at all»: the answer is `max-content`, a row of equal cells the sum of what each
  wants (the widest word plus the margin, never under the target). Decided here: under no width each cell is the
  widest label plus 8 dp on each side (F-04's room), at least `touch.min` 48, and the control is `n` such cells plus
  the line's 2 dp.

### F-tabs-06 — an ellipsized label's ink stands up to 2 px past its box (reported: `type/`)

With the label's room tried at 4 dp (below), the first cell's ellipsis put ink at x = 103–104 px for a label box
ending at 102 (the kept long-label test's strip, read pixel by pixel; density 1). `FieldLabel` centres a line by
`getLineRight(0) − getLineLeft(0)` and draws the remainder of a pixel further; for an ellipsized line that width
appears not to cover the ellipsis's ink, so the line stands right of its box's centre. Not looked into further: with
the 8 dp room the ink stays 6 dp clear of the divider.

- Reported: `type/FieldLabel.kt`, shared by every component; a look the owner may not notice.
- Local: `FieldSegmented.kt`.

## Not raised

- The selected word turns at the release while the bar travels: the prototype's `sty('seg' + i)`.
- A second selection during the travel turns the bar where it stands, with a stop and no glide through: the
  `tween` restarts from the current value on the smoothstep.
- The pressed fill covers the divider at its right (`zoom/d2-128.png`): the kit's `FieldSegmented_Pressed_*` goldens
  hold the pressed cell within 3 px of the page.
- A tap whose press and release land in one frame shows no fill, and the labels turn a frame after it
  (`six-double.png` +16): the test's injection.
- Focus brought into view in the compact row takes a few frames of scroll (`compact-*/keys.png` +96): the scroll's own
  animation.
- Already known and reported elsewhere: the light a frame behind the travelling bar; the invisible event boxes taking
  the medium's brightness (the faint plates beside a press, `sample-dark-d2/seg-cancel-mouse.png` +64…+208); the
  swipe on the compact row starting on a tab pressing it for a few frames (`compact-dark-d1/swipe.png` +16…+144, the
  waves running up into the header); hover on shapeless controls.

## Fixed

Each in `FieldSegmented.kt`, with a kept test in `FieldSegmentedBehaviourTest`, and a mutant killed after the commit
(the one line changed, the aimed test run, its `<failure>` read in the JUnit XML, the file checked out again):

| Finding | Commit | Kept test | Mutant | Killed by |
|---|---|---|---|---|
| F-tabs-01 | `c692942` | a press that ends without a click keeps the word the text colour while its fill shows | the word's colour from `selected \|\| pressedNow` again | «frame 1, the fill 0 from the accent fill (at rest 163): expected text but was muted» |
| F-tabs-02 | `6051b3b` | a selection outside the items draws no bar, and the first one stands at once | `valid = true` | «-1, 5 of 3 and an empty list draw no bar: expected [] but was [(-8.0, 39.0), (500.0, 87.0), (0.0, 135.0)]» |
| F-tabs-02 | `6051b3b` | (same) | the snap never taken | «mid-way at 200.0» (the bar no longer travels at all) |
| F-tabs-02 | `6051b3b` | (same) | the eased place read before the bar is placed | «5 → 1 stands at once: expected [100.0, 200.0] but was [200.0, 500.0]» |
| F-tabs-03 | `5706fb3` | the arrows move the keyboard's focus along the row, wrapping, and select nothing | the arrows ignored | «Failed to assert (Focused = 'true')», the second item |
| F-tabs-03 | `5706fb3` | (same) | no wrap (`coerceIn`) | «Failed to assert (Focused = 'true')», the first item |
| F-tabs-03 | `5706fb3` | (same) | not mirrored right to left | «Failed to assert (Focused = 'true')», the right-to-left row |
| F-tabs-03 | `5706fb3` | (same) | key-up steps too | «Failed to assert (Focused = 'true')», the second item |
| F-tabs-04 | `40f35a7` | a long label keeps clear of the divider and the next word | no room (`LABEL_SIDE = 0`) | «pixels of a word within 7 dp of the divider: expected 0 but was 23» |
| F-tabs-04 | `40f35a7` | (same) | no room at the end | «… expected 0 but was 12» |
| F-tabs-04 | `37bca5e` | a word that fits its cell keeps the whole cell and is not cut | the room given to every label | «the word is whole: 108 for 108.0» (COMMUNICATION cut in a cell of 124) |
| F-tabs-04 | `37bca5e` | a long label keeps clear of the divider and the next word | the room given to none | «pixels of a word within 7 dp of the divider: expected 0 but was 23» |
| F-tabs-05 | `3af5aa6` | with no width the items take their widest word and the line runs under them | no label room in the width | «the word 118.0 in 103» (ellipsized) |
| F-tabs-05 | `3af5aa6` | (same) | no `touch.min` floor | «short words: touch.min: expected [48, 48] but was [26, 26]» |
| F-tabs-05 | `3af5aa6` | (same) | the line `fillMaxWidth` again | «the line runs under every item: expected 407.0, actual 0.0» |
| F-tabs-05 | `3af5aa6` | (same) | the words measured in lower case | «the word 118.0 in 104» |

- F-01: the word is `color.text` while `held > 0`, i.e. while any of the fill is drawn; it turns muted in the frame
  the fill is gone. The navigation bar's fix (F-nav-bar-rail-01), for its reason.
- F-02: the bar's place is an `Animatable` driven from an effect, the navigation bar's `barPosition` copied into this
  file rather than shared, so no other component's file is touched: no bar while `selected !in items.indices`; the
  first valid selection snaps it into place; later ones travel as before (280 ms smoothstep, instant under reduced
  motion). The disabled control's outlined bar follows the same rule.
- F-03: Left/Right move the focus through a `FocusRequester` per item, mirrored right to left (the row's places are),
  wrapping; the keys are consumed only when they move; the ring is drawn on the item moved to (the test compares the
  item focused and not, > 100 px; the ring's bottom edge stands half under the item's bottom); Enter and Space still
  select. The KDoc says so.
- F-04: D14, the number: a label that does not fit its cell keeps `LABEL_SIDE` = 8 dp (the ring's `RING_LEFT`) from
  each side of it; whether it fits is the word in capitals measured in `type.tab` against the cell. The first commit
  (`40f35a7`) gave every label the room, which cut «COMMUNICATION» (118 dp) in the sample's 128 dp section tab at a
  phone's width — `SampleAppTest` «at a phone's width … every section is reached» failed in the gate, «Communication
  cut». A room of 4 dp for every label was tried and rejected: the ellipsis then stood 1 px from the divider (F-06).
  `37bca5e` gives the room only to a label that overflows. A word that fits is centred where it was: the eight
  `FieldSegmented_*` goldens pass unchanged (the pressed pair at its known 3 px), and so do the screens' parity.
- F-05: under no width the cell is the widest label in capitals (`type.tab`, measured by a `TextMeasurer`, + 1 dp
  against rounding) plus 8 dp either side, at least `touch.min` 48; the control is `n` cells plus the line's 2 dp. The
  line and the row take that width (`width(pw)`, which under a bound is the old `fillMaxWidth`). The KDoc says so.
- No public API changed, so no `updateKotlinAbi`.

### After

The same throwaway test, re-run on `37bca5e`, to `/private/tmp/b89-tabs/after/`:

- F-01: `after/sample-dark-d1/seg-cancel-mouse.png` +128…+192 — `WEEK` stays the text colour over the fill and turns
  muted once it is gone (+208); `seg-cancel-touch.png`, `sample-light-d1/*`, `sample-dark-d2/*` the same.
- F-02: `after/lab-*/rest.png` — no bar on the `-1` row, the `5 of 3` row or the empty one (its line alone), nothing
  lit outside the controls; `none-then-first.png` — the bar stands on «AA» from the frame of the tap (log: changes at
  +16 and +32, then 0).
- F-03: `after/sample-*/log.txt` «seg-keys» — Day, Right to Week, Right to Month, Enter selects Month, Left to Week,
  Space selects Week, Tab to Month, Right wraps to Day, the ring on each (`seg-keys.png`); «header-keys» — Right and
  Left move along the sections' tabs; `lab-*/log.txt` «six-keys» — Right and Left move along the six. Density 2 the
  same.
- F-04: `after/zoom/long-d2-rest.png` — «NOTIFICATI…», the divider, «ACCOUNT S…», each with room on both sides;
  `after/zoom/compact-section.png` — the phone's «COMMUNICATION» whole in its 128 dp tab, as before.
- F-05: `after/lab-*/nowidth-tap.png` — «XX | YY | ZZ» in cells of 48 with dividers, the line under them, the bar
  travelling to «ZZ» over 280 ms.
- Everything else as before: the travel, the double selection, the press and release, both themes, density 2, reduced
  motion, the header and the compact row.

## Not verified

- Android, iOS and the browser: not run; see the gate for what compiles. The arrow keys on a hardware keyboard there:
  not tried.
- Right to left: held by the kept test's focus order only; no right-to-left frame was taken.
- A real touchscreen and trackpad: only the test's touch and mouse injection.

## Gate

On `37bca5e` with the scratch test deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck --continue` (with `:field-core:compileKotlinWasmJs`,
`compileKotlinIosSimulatorArm64` and `compileAndroidMain`) — 351 tests (335 in `field-core`, 16 in `sample`), none
failed or errored (read from the JUnit XML); both ktlint checks clean; the three other targets compile. The first gate
run, on `3af5aa6`, failed `SampleAppTest` «Communication cut», which `37bca5e` answers (F-04 above).
