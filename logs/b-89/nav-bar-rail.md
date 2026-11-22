# B-89 — nav-bar-rail: `navigation-bar`, `navigation-rail`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldNavigationBar`,
`FieldNavigationRail` and their shared `NavItem` (`FieldNavigation.kt`), components.json `navigation-bar` («высота
64, пункт: ширина экрана / число пунктов», «линия 2 по верху, полоса выбора 7, значок 24», «полоса переезжает за
field.morph») and `navigation-rail` («ширина 96, пункт 72», «линия 2 по правому краю, полоса 7 × 56»), R4-Navigation
«Панель навигации / Боковая навигация, desktop», R5-Medium's `nav` (`tw('nav', s.nav, 280)`, the bar `8 + 130 · np`,
the labels' colour switched at once), [B-35](../../docs/backlog/B-35-navigation-bar-and-rail.md)'s decisions
(the rail at least as tall as its items; the bar's items tinted under a mouse as the rail's), 2026-11-22, desktop
JVM on the Mac.

## How it was looked at

A throwaway test (deleted before committing), `runSkikoComposeUiTest` with the clock held before `setContent`, the
window captured through its tagged root, frames 16 ms apart (48 ms for rest strips), a per-frame log (pixels changed
by more than 6 in a channel from the frame before, with the changed box, and the focused node), every bound fetched
again before each step, under `/private/tmp/b89-nav-bar-rail/before/`:

- **the sample as it is** (`sample-<pass>/`): `FieldUiSample(SampleSection.Navigation)` in 1280 × 900 dp; crops of
  the «Navigation bar» group (the bar 390 wide) and of the «Rail and drawer» group (the rail in a `Row` of the
  page's `verticalScroll`). Steps: rest (`bar-rest`, `rail-rest`); a mouse click Home → Search (`bar-click`) and
  Search → Settings (`rail-click`); a fast double selection, a second item 64–80 ms after the first
  (`bar-double`, `rail-double`); a finger pressing Settings and sliding sideways onto Search (`bar-cancel-touch`);
  the mouse pressing, dragging onto the neighbour and releasing there (`bar-cancel-mouse`, `rail-cancel-mouse`); a
  finger's tap in one frame (`bar-tap`); hover across the items (`bar-hover`, `rail-hover`); the keyboard — Tab from
  the top app bar's Search into the bar, Right, Right, Tab, Enter, Space, Tab (`bar-keys`), Tab into the rail, Down,
  Down, Enter, Tab (`rail-keys`). Passes `dark-d1`, `light-d1`, `dark-d2` (density 2, window 2560 × 1800 px),
  `rm-d1` (the header's «Reduced motion» on).
- **a lab as an app composes it** (`lab-<pass>/`): a `FieldHost` in a `FieldTheme` (breathing off) with a bar of 2
  items in 320, a bar of 5 with long labels («Notifications and alerts», «Account settings») in 390, a bar of 3 in
  200, a bar of 3 at the window's whole width; a rail of 3 in a 500 dp slot (`fillMaxHeight`), a rail of 5 in a
  200 dp slot with no modifier and one with `height(200.dp)`; a bar with `selected = -1`, an empty bar, a bar with
  `selected = 7`. Steps: rest, a click on the last item of each bar and of the rails, the first item of the `-1`
  bar, the keyboard in the 5-item bar. Passes as above.
- **the desktop screen** (`desktop-<height>/`): `DesktopSettingsScreen()` in a `FieldHost`, 1280 wide and 800, 300
  tall, a click on the rail's last item.

What holds, looked at in every sheet: the bar travels Home → Search over 280 ms on the engine's smoothstep, from
the release (the label turns at once, as the prototype's `sty`), the light following it (`sample-dark-d1/bar-click.png`
+144…+432; the measured left edge 32 → 162 px); a second selection mid-travel turns it from where it stands with
the engine's zero start velocity (`bar-double.png`: 162 → 188 at +160, back to 32 by +400), as `tw` does; the press
fills the cell with the accent fill over 70 ms and the word is the text colour while pressed; a release plays the
medium's waves in the cell. The rail does the same down its items (`rail-click.png`). Reduced motion: the mark
jumps at the release and the fill cuts (`sample-rm-d1/bar-click.png` +144). Both themes draw the plate, the line,
the mark and the light as the page does, the light theme's light darkening its neighbourhood (`brightSign −1`,
`sample-light-d1/*`, `lab-light-d1/rest.png`). Density 2 doubles every size and stroke, the ring and the gaps
included (`sample-dark-d2/*`, `lab-dark-d2/*`). The keyboard's ring stands 5 dp in on the bar's item and 6 dp on the
rail's (`bar-keys.png`, `rail-keys.png`), Enter and Space select. 5 items in 390 and 3 in 200 keep their icons and
end long labels in an ellipsis («NOTIFICATI…», «ACCOUNT S…»; `lab-*/five.png`, `narrow.png`); the wide bar's mark
spans its third of the width less 16 (`wide.png`).

## Findings

### F-nav-bar-rail-01 — a cancelled press leaves the word muted on the accent fill (local)

When a press ends without a click — the mouse dragged off the item, a finger slid onto the neighbour — the word
turns `color.muted` in the frame the press is cancelled, while the fill under it is still whole and only starts to
fade two frames later: `SETTINGS` muted on the full accent fill for three frames and on a fading one for two more
(`sample-dark-d1/bar-cancel-mouse.png` +160, +176, +192, +208; the cell's pixel reads `(25, 62, 76)`, the whole
`accentFill`, at +160 and +176 with the word muted; `bar-cancel-touch.png` +144…+192; `rail-cancel-mouse.png`
+160…+208; `sample-light-d1/bar-cancel-mouse.png` the same, the cell `(176, 207, 223)`).

- tokens.json `color.rules.onAccentFill`: «all text on a selected or pressed fill uses color.text; color.muted is
  not used there» (B-64).
- Local: `FieldNavigation.kt` (`NavItem`'s `content`: `selected || pressedNow`, not the fill that is drawn).

### F-nav-bar-rail-02 — the rail's accent line is not drawn when its height is not bounded (local)

The rail's 2 dp accent line along its right edge is a `fillMaxHeight()` box in the rail's `Box`; the rail's height
is only a `defaultMinSize`, so under a height with no bound — the sample's own «Rail and drawer» group, a `Row` in
the page's `verticalScroll` — `fillMaxHeight` has nothing to fill and the line is 0 tall. The sample's rail shows
its mark against nothing (`sample-*/rail-rest.png`, `rail-click.png`: no line at the plate's right edge, in every
pass), where the design and the kit's own references draw the line the rail's whole height
(`FieldNavigation_RailRest_Dark.png`). The references held it because their fixture gives the rail a height.

- components.json `navigation-rail`: «линия 2 по правому краю».
- Local: `FieldNavigation.kt`.

### F-nav-bar-rail-03 — a rail shorter than its items drops them off its plate and line (local)

Given less height than its items (a 200 dp slot for 5 items of 76), the rail takes the slot's height: its plate and
line end under the third item, the fourth and fifth stand on the ground with nothing under them, and a selection
there travels off the line onto the ground and lights it (`lab-dark-d1/short-rail.png` +208…+416, the mark beside
«MORE» under no line; `lab-light-d1/rest.png`, `lab-dark-d2/rest.png`). Both the rail with no modifier and the one
with `height(200.dp)` do it.

- B-35, chosen and queued for the owner: «a rail is at least as tall as its items» — `defaultMinSize` holds it only
  while the incoming maximum allows.
- Local: `FieldNavigation.kt`.

### F-nav-bar-rail-04 — a selection outside the items draws the mark outside the bar, lit (local)

`selected = -1` places the mark one item before the first, outside the bar: in the lab it stands, lit, over the
top of the rail beside it (`lab-light-d1/rest.png`: the horizontal accent bar over the third rail's top;
`lab-dark-d1/none-then-first.png` «before», the stub at the crop's left edge). Choosing the first item then runs the
mark in from outside over 280 ms (`none-then-first.png` +176…+400). `selected = 7` of 3 puts it 900 dp to the right,
off the bar, lit wherever that is. An empty bar draws a mark across its whole width, lit, over no items
(`lab-*/rest.png`, the middle bar of the right column). The rail does the same vertically (index −1: the mark above
the rail).

- `cmp-ui-component` §9: «an index of -1 (nothing chosen: no mark, and the mark arrives from nothing with no run
  and no event)»; the QA pass (`ComputedValuesTest`) held only that these do not throw.
- Local: `FieldNavigation.kt`.

### F-nav-bar-rail-05 — the arrow keys do nothing in the bar or the rail (local; D14)

The items are tabs (`Role.Tab`), but only Tab moves between them: Right twice from Home leaves the focus on Home
(`sample-dark-d1/log.txt` «bar-keys»: `focus=[Home]` after both), Down twice in the rail leaves it on Home
(«rail-keys»), Right and Left in the 5-item bar move nothing (`lab-*/log.txt` «five-keys»). Enter and Space select.

- `cmp-ui-component` §4: «Keyboard: arrows within a group»; the design draws the keyboard's ring and no key; what a
  key does is the kit's (D14). Decided here: Left/Right in the bar and Up/Down in the rail move the focus to the
  neighbouring item, wrapping at the ends; they never select (Enter and Space do, as now); the ring and its place
  do not change.
- Local: `FieldNavigation.kt`.

### F-nav-bar-rail-06 — the kit's other tab groups have no arrow keys either (reported: other components)

`FieldNavigationDrawer` and `FieldSegmented` (with `FieldTabs` over it) are `Role.Tab` groups the same way and
answer no arrow key (neither source handles a `Key.Direction*`). With F-05 the bar and the rail would be the only tab groups
of the kit with arrows. Read from their sources; not looked at frame by frame.

- Reported: for the nav-drawer and tabs agents, or the owner if the kit should stay without arrows.

## Not raised

- A second selection during the travel turns the mark where it stands, with a stop and no glide through: the
  engine's `tw` restarts from the current value on the smoothstep, whose speed at 0 is 0 (`bar-double.png`).
- The labels' colour switches at once at the release while the mark travels: the prototype's `sty('nav' + i)`.
- A consumer's `fillMaxSize()` on the rail stretches its plate to the slot, its items at the start and the line and
  mark at the far end (seen in the first lab run): the consumer's modifier comes first, as everywhere in the kit; the
  KDoc says 96 wide.
- In the desktop screen at 1280 × 300 the rail's last item lies past the window and cannot be reached: the sample's
  `DesktopRail` stands the rail 116 dp down (round 2's page) and nothing scrolls a rail, as in Material; at 800 every
  item is reached (`desktop-tall/click-last.png`).
- A finger's tap in one frame shows no fill (the press and release land in one frame): `bar-tap.png`.
- Already known and reported elsewhere: the light a frame behind the moving mark, hover as a one-frame cut, the page's
  scroll starting on an item pressing it for a few frames (`bar-cancel-touch` in the first run), waves under overlays.

## Fixed

Each in `FieldNavigation.kt`, with a kept test in `FieldNavigationBehaviourTest`, and a mutant killed after the
commit (the one line changed, the aimed test run, its `<failure>` read in the JUnit XML, the file checked out again):

| Finding | Commit | Kept test | Mutant | Killed by |
|---|---|---|---|---|
| F-nav-bar-rail-01 | `b1d08cd` | a press that ends without a click keeps the word the text colour while its fill shows | the word's colour from `selected \|\| pressedNow` again | «frame 1, the fill 0 from the accent fill (at rest 77): expected text but was muted» |
| F-nav-bar-rail-04 | `634781b` | a selection outside the items draws no mark, and the first one stands at once | `valid = true` | «-1, an empty bar and 7 of 3 draw no mark: expected [] but was [(-2.0, 0.0), (8.0, 64.0), (89.0, 672.0)]» |
| F-nav-bar-rail-04 | `634781b` | (same) | the snap never taken | «mid-way at 268.0» (the mark no longer travels at all) |
| F-nav-bar-rail-04 | `634781b` | (same) | the eased place read before the mark is placed | «the rail's mark, frame 1: expected [216.0] but was [672.0]» |
| F-nav-bar-rail-02 | `bc40354` | the rail's line runs its whole height in a scrolled column too | the line's box not matching the rail's size | «expected [(0.0, 232.0), (232.0, 400.0)] but was [(0.0, 0.0), …]» |
| F-nav-bar-rail-03 | `d3fbe09` | a rail in a slot shorter than its items keeps its plate and line under them | no minimum (`h = c.minHeight`) | «the plate: expected 384.0 but was 200.0» (and the line test above) |
| F-nav-bar-rail-03 | `d3fbe09` | (same) | the rail's full height reported to the slot | «expected 4 but was 0» (the slot coerces and re-centres the rail; the click lands elsewhere) |
| F-nav-bar-rail-05 | `873c421` | the arrows move the keyboard's focus along the bar and the rail, wrapping, and select nothing | the arrows ignored | «Failed to assert (Focused = 'true'), Node [Search]» |
| F-nav-bar-rail-05 | `873c421` | (same) | no wrap (`coerceIn`) | «Failed to assert (Focused = 'true'), Node [Home]» |
| F-nav-bar-rail-05 | `873c421` | (same) | key-up steps too | «Failed to assert (Focused = 'true'), Node [Search]» |

- F-01: the word is `color.text` while `held > 0`, i.e. while any of the fill is drawn; the word turns muted in the
  frame the fill is gone. Rejected: plakat-ui's «turns over when the ground is halfway back» — tokens.json's rule
  names every pressed fill, and the text colour on the ground for a frame or two breaks nothing.
- F-04: the mark is an `Animatable` driven from an effect: no mark while `selected !in items.indices`; the first
  valid selection snaps it into place; later ones travel as before (280 ms smoothstep, instant under reduced motion).
- F-02 and F-03: the rail measures itself at least `4 + 76 · n` tall under any bound and reports the bound's height
  to its parent, the rest of the rail standing past it, as B-35 decided; the line is laid in a box matching the
  rail's measured size. The rail's KDoc says so, and that nothing scrolls the items.
- F-05: Left/Right in the bar (mirrored right to left, as the items' `offset` is) and Up/Down in the rail move the
  focus through a `FocusRequester` per item, wrapping; the keys are consumed only when they move; the ring is drawn
  on the item moved to (the test compares the item focused and not, > 200 px); Enter and Space still select. Both
  KDocs say so. No public API changed, so no `updateKotlinAbi`.
- The goldens `FieldNavigationTest` (12 states, both themes) pass unchanged; `ComputedValuesTest` and the rest of
  the QA sweep pass.

### After

The same throwaway test, re-run on `873c421`, to `/private/tmp/b89-nav-bar-rail/after/`:

- F-01: `after/sample-dark-d1/bar-cancel-mouse.png` +160…+208 — `SETTINGS` stays the text colour over the fill
  (the cell's pixel `(25, 62, 76)` → `(26, 50, 60)` → `(30, 37, 42)`, the same fade as before) and turns muted once
  it is gone; `bar-cancel-touch.png`, `rail-cancel-mouse.png`, `sample-light-d1/bar-cancel-mouse.png` the same.
- F-02: `after/sample-*/rail-rest.png`, `rail-click.png` — the line runs the rail's right edge in the sample's
  «Rail and drawer», the mark standing against it as in the reference.
- F-03: `after/lab-*/rest.png`, `short-rail.png` — the rails of 5 in 200 dp slots keep their plate and line under
  «ACCOUNT SETT…» and «MORE»; a click on «MORE» selects it and the mark travels down the line.
- F-04: `after/lab-*/rest.png` — no mark on the `-1` bar, the empty bar or the `7` bar, nothing lit over the third
  rail; `none-then-first.png` — the mark stands on «HOME» from the frame of the click.
- F-05: `after/sample-*/log.txt` «bar-keys» — Tab to Home, Right to Search, Right to Settings, the ring on each
  (`bar-keys.png`); «rail-keys» — Down to Search, Down to Settings; `lab-*/log.txt` «five-keys» — Right and Left
  move along the 5-item bar. Density 2 the same (`after/sample-dark-d2/log.txt`).
- Everything else as before: the travel, the double selection, the press and release, the hover, both themes,
  density 2, reduced motion; the desktop screen at 800 tall (`after/desktop-tall/click-last.png`).

## Not verified

- Android, iOS and the browser: not run; `compileAndroidMain`, `compileKotlinWasmJs` and
  `compileKotlinIosSimulatorArm64` of `field-core` compile. The arrow keys on a hardware keyboard there: not tried.
- Right-to-left: the bar's mirrored keys are read from `LocalLayoutDirection`; no RTL frame was taken.
- A rail standing past a short slot draws over what lies below the slot (the consumer's next element); the lab's
  slots had nothing below them. Hit testing reaches the items past the slot (the kept test clicks the fifth).
- A real touchscreen and trackpad: only the test's touch and mouse injection.

## Gate

On `873c421` with the scratch test deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck --continue` (with `:field-core:compileKotlinWasmJs`,
`compileKotlinIosSimulatorArm64` and `compileAndroidMain`) — 343 tests (327 in `field-core`, 16 in `sample`), none
failed or errored (read from the JUnit XML); both ktlint checks clean; the three other targets compile.
