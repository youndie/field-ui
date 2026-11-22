# B-89 — navigation drawer: `navigation-drawer`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldNavigationDrawer` and
`FieldModalNavigationDrawer` (`FieldNavigationDrawer.kt`), components.json `navigation-drawer` («ширина 300, модальная
260–300», «пункт 48 с шагом 52, полоса 7 × 40, значок 24», «модальная затемняет фон и закрывается при выборе пункта;
постоянная остаётся открытой»), R4-Navigation «Выдвижная панель навигации» (rest, hover, press, focus, the last item
disabled, the modal over its dimmed screen), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held before `setContent`,
wrote contact sheets of 16 ms frames and a per-frame log (pixels changed by more than 6 in a channel from the frame
before, with the changed box; the drawer's block and the accent bar from the host's primitives; the focused node; the
picks and dismissals) to `/private/tmp/b89-nav-drawer/before/`:

- **the sample as it is** (`sample-<pass>/`): `FieldUiSample(SampleSection.Navigation)` in a window of 1280 × 900 dp,
  the modal drawer in the sample's overlay slot, the window's left 640 × 450 dp in the sheets. Steps: opened by the
  top bar's «Menu» (`open-menu`), five Tabs (`tabbed`), Escape (`escape`), opened by «Modal drawer» and «Settings»
  picked (`pick`), the scrim (`scrim`), the standing drawer's «Search» selected (`standing-select`, the whole window;
  `standing-2s.png` two seconds on), and with the header's «Reduced motion» on, open and Escape (`rm-open`,
  `rm-close`). Passes `dark-d1-mouse`, `light-d1-touch`, `dark-d2-mouse`.
- **a lab as an app composes it** (`lab/`): a `FieldHost` in a `FieldTheme` (breathing off), 390 × 600, an «Open»
  button and a «Behind» button under where the drawer stands, and `FieldModalNavigationDrawer` with the sample's three
  items. Steps: open by a tap (`open`), six Tabs and three Shift+Tabs, Escape (`escape`), open from the focused opener
  by Enter (`key-open`), the scrim (`scrim-close`), a pick by touch (`pick`) and by mouse after a hover (`hover`,
  `pick-mouse`), a press held and let go (`press`, `press-release`), an item tapped at +64 of the exit
  (`leaving-tap`), Enter on a focused item at +48 of the exit (`leaving-key`), reopened half way out (`reopen-mid`),
  a touch drag of 140 dp toward the drawer's edge (`drag`), reduced motion (`rm-open`, `rm-close`). Passes
  `modal-dark-d1`, `modal-light-d1`, `modal-dark-d2` (open and pick). Also: sixteen items in a screen 500 tall
  (`modal-many`: open, a finger's swipe, the wheel, twelve Tabs), a label too long for the drawer (`modal-long`,
  `standard-long`), a screen 240 wide (`modal-narrow`) and 1000 wide (`modal-wide`); the standing drawer at 16, 16
  (`standard-<mode>-d<n>`): hover, hover moving, hover out, a press held, a selection by touch (`select-2`, and
  `select-2-2s.png` two seconds on), by mouse, a second selection mid-travel (`select-mid`), Tab and Enter, reduced
  motion.

What holds, looked at in every sheet: the modal slides in from the start edge over `field.morph`, smoothstep both ways,
its scrim's 50 % black fading with it (`lab/modal-dark-d1/open.png`: the block's left −297 → 0 over +48…+320;
`escape.png` back over +16…+288; `sample-dark-d1-mouse/open-menu.png`), the slide reversing smoothly when reopened
half way (`reopen-mid`: −106 → −33 with no jump); a pick selecting first and then sliding out with the bar travelling
to the picked item as it goes (`pick.png`, B-70 holds), the scrim and Escape (with the focus inside, see F-01)
closing it; the standing drawer's bar travelling over 280 ms of smoothstep (`standard-dark-d1/log.txt` `select-2`:
64 → 168 over +32…+304), a second selection mid-travel turning it without a jump (`select-mid`), and jumping under
reduced motion as the KDoc says (`rm-select`); the hover tint inside the drawer's edges (`hover-last.png`); the
keyboard's ring 6 dp in, travelling with the sliding drawer (`modal-light-d1/escape.png`); a disabled item answering
nothing; both themes; density 2 doubling every size (`modal-dark-d2/*.png`, `sample-dark-d2-mouse/`). The bar's light
reaches the ground beside the drawer and its own surface (`standard-dark-d1/rest.png`). The halo left where a finger
lifted (`select-2-last.png`, by «Settings») is the medium's tap and release decaying, gone two seconds on
(`select-2-2s.png`). The design draws no headers or dividers among the items and the API has none besides the title's
section header, which holds in every frame.

## Findings

### F-nav-drawer-01 — the modal drawer neither takes, keeps nor gives back the focus; Escape needs the focus inside (local)

Opening it leaves the focus where it was: on the opener in the lab (`lab/modal-dark-d1/log.txt`: «focus after open:
opener»), on the top bar's «Menu» in the sample. Tab then walks the page under the scrim before it reaches the drawer
and walks out again (`after Tab 1: behind` — the button under the scrim — `2…4` the drawer's items, `5: opener`,
`6: behind`); in the sample five Tabs go through the top bar's search and the navigation bar's three items, all under
the scrim, and never reach the drawer (`sample-dark-d1-mouse/log.txt`, `tabbed-last.png`: no ring in the drawer).
Escape is heard only by the drawer's own subtree, so with the focus outside it does nothing: in all three sample
passes «drawer still open after Escape: true» (`escape.png` shows the drawer standing). After a pick or Escape the
focus is left on the item that is going away and then nowhere (`focus after pick: -`); there is no way to hand it back
to the opener — the modal side sheet, bottom sheet and dialog take a `returnFocus`, the drawer has none.

- `cmp-ui-component` §4 Overlays: the focus moves in, stays in, and goes back to the opener; the side sheet's
  `ebdea77` and the dialog's for the same class.
- Local: `FieldNavigationDrawer.kt` (`FieldModalNavigationDrawer`); the fix adds an optional `returnFocus` to the
  public API, as the side sheet's.

### F-nav-drawer-02 — a leaving modal drawer's items still answer taps and keys (local)

While it slides out, an item tapped where it stands at +64 of the exit is picked: `onSelect` runs, the selection moves
and the bar travels to it as the drawer leaves (`lab/modal-dark-d1/log.txt` `leaving-tap`: `picked=1 sel=2` from +80;
`leaving-tap.png`); Enter on the focused item at +48 of the exit picks it too (`leaving-key`: `picked=1 sel=0` at
+114, the bar travelling back over the exit).

- `cmp-ui-component` §4 Overlays: «its actions stop answering as the exit starts»; the side sheet's `9bbe2a7`.
- Local: `FieldNavigationDrawer.kt`.

### F-nav-drawer-03 — under reduced motion the modal drawer and its scrim cut in one frame (local)

With reduced motion on, the drawer and the scrim appear and go in a single frame (`lab/modal-dark-d1/log.txt`
`rm-open`: 1 337 px at +32, then 0; `rm-close`: nothing after the first frame; `sample-dark-d1-mouse/rm-open.png`,
`rm-close.png`). The slide is a morph, and the design's reduced-motion rule for a morph is `reducedMotion.morph`:
«cross-fade, 150 ms» (tokens.json), which the side sheet, the bottom sheet and the FAB follow.

- Design: tokens.json `reducedMotion.morph`. The KDoc's «at once under reduced motion» was a D14 choice the design's
  own rule already answers.
- Local: `FieldNavigationDrawer.kt`.

### F-nav-drawer-04 — items taller than the drawer's room are cut at its bottom, out of reach (local)

The drawer is its content's height, coerced to what it is given; the items stand at fixed offsets with nothing to
scroll them. Sixteen items in a screen 500 tall: the block ends at the screen's bottom, «Section 9» is cut by it and
«Section 10»…«16» lie below it (`lab/modal-many/open-last.png`, `tabbed-far-last.png`; `log.txt`: «Section 12 bounds:
616…664» in a screen of 500); a finger's swipe and the wheel move nothing (`swipe`, `wheel`: `diff=0` every frame).
The standing drawer in a slot shorter than its items is the same.

- `cmp-ui-component` §9 (long content); the side sheet's `2f40f8a` and the bottom sheet's `a71b217` for the class.
- Local: `FieldNavigationDrawer.kt`.

### F-nav-drawer-05 — a long label is cut at a word, with no ellipsis, 8 dp from the drawer's edge (local)

«Notifications from every device you have ever paired» shows as «Notifications from every device you», whole words
and no mark that anything is missing, its last letter 22 dp from the drawer's right edge in the modal and 8 dp inside
the standing one's edge (`lab/modal-long/select-long-last.png`, `lab/standard-long/rest.png`): `maxLines = 1` with the
default soft wrap drops the second line, and the label's box runs to the drawer's end.

- `cmp-ui-component` §9 (long text); the dialog's `279d903` (a long title ends in an ellipsis). The drawer's 16 dp
  inset at the start (the header's and the icon's) is taken at the end too (D14).
- Local: `FieldNavigationDrawer.kt` (`DrawerItem`).

### F-nav-drawer-06 — a pressed item's block pops in whole and is cut on release (local)

The press block exists only while `pressed`: it shows whole on the first frame of the press (its edge and fill at
once, then only the 70 ms `held` squash eases, `lab/standard-dark-d1/press.png` +16) and vanishes in the frame the
finger lifts, its light left one frame behind (`select-2.png` +16: no block, a glow where it stood; `+32` gone); the
label's colour cuts from the text colour to muted in the same frame. The same on the modal (`lab/modal-dark-d1/press-release.png`,
`drag.png` +336).

- F-buttons-01 (`085ffb0`): a block that exists only while pressed fades in and out with its press; the light's
  frame behind is the known `host/` one and is not raised again.
- Local: `FieldNavigationDrawer.kt` (`DrawerItem`).

### F-nav-drawer-07 — withdrawn: the modal drawer on a screen narrower than 260 (not a defect)

Raised as «the drawer is 260 on a screen of 240 and runs off it» from `lab/modal-narrow/open-last.png`, where its end
stands on the screen's edge. It was a misread frame: the drawer's `width` modifier already holds it to the screen, its
block is 240 wide there (`before/lab/modal-narrow/log.txt`: `240.0x212.0`), and the cap added for it (`1a226ee`)
changed nothing — the frames before and after are the same bytes, and its mutant survived. Reverted in `d2bf69b`.

### F-nav-drawer-08 (from F-nav-bar-rail-06) — Up and Down do not move the focus between the drawer's items (local)

The items are a `Role.Tab` group, but only Tab moves between them: Up and Down on a focused item do nothing (no key
handling in `DrawerItem`; the kept test failed on it before the fix: «Focused = 'false' … Text = '[Search]'»). The navigation bar and rail now move the
keyboard's focus by their arrows, wrapping, selecting nothing (`873c421`).

- D14, as the rail's: Up and Down move the focus to the neighbouring enabled item, wrapping; Enter and Space select.
- Local: `FieldNavigationDrawer.kt`.

### F-nav-drawer-09 — a drag across the modal drawer picks the item under the finger (reported: a kit-wide press rule, and a drag the design does not draw)

A finger put down on «Settings» and drawn 140 dp toward the drawer's edge keeps the item pressed all the way and,
lifted, picks it and closes the drawer (`lab/modal-dark-d1/drag.png`, `log.txt` `drag`: `picked=1 sel=2` at +336);
the drawer does not follow the finger. A user swiping a drawer shut, as on every phone, selects whatever row the
gesture started on. The press is `fieldClickable`'s (Compose's `clickable`: a move inside the bounds does not cancel
it), the same on every control of the kit; the drawer takes no drag, and the design draws none. Whether the modal
drawer follows a drag toward its edge and closes past a threshold — which would also take the drag from the item — is
the owner's; and whether a press moved past the touch slop is cancelled is a `shape/` decision kin to the known «a
scroll starting on a clickable presses it».

- Reported: the owner (a drag-to-close the design does not draw) and `shape/` (`fieldClickable`).

## Seen, already known, not raised again

- The waves of a press under the scrim crossing the drawer's block as it slides in (`lab/modal-dark-d1/open.png`
  +96…+208: the «Open» button's rings on the block): the waves under a modal's scrim (`host/`).
- The press's light one frame behind its block on release (F-nav-drawer-06's `+16`): `host/`.
- The hover tint is a one-frame cut (`standard-dark-d1/log.txt` `hover`): kit-wide.
- A selection's label weight and colour cut in one frame while the bar travels: the owner's call on value changes.
- Tab not wrapping in the modal and Shift+Tab landing on its focus holder, once the focus moves in (F-nav-drawer-01):
  the kit-wide decision.
- The sample passes no `returnFocus` to its overlays (the drawer will take one after F-nav-drawer-01).

## Fixed

Each in `FieldNavigationDrawer.kt`, with a kept test in `FieldNavigationDrawerBehaviourTest` and a mutant killed after
the commit (the one line changed, the aimed test run, its `<failure>` read in the JUnit XML, the file checked out
again; `/private/tmp/b89-nav-drawer/mutants/batch{1,2,3}.txt`):

| Finding | Commit | Kept test | Mutant | Killed by |
|---|---|---|---|---|
| F-nav-drawer-08 | `1e45551` | Up and Down move the focus between enabled items, wrapping, and select nothing | the step does not skip a disabled item | «Focused = 'false' … '[Help]'» |
| F-nav-drawer-05 | `5e9c703` | a label too long for the drawer ends in an ellipsis 16 dp before its end | no `TextOverflow.Ellipsis` | «expected: <Ellipsis> but was: <Clip>» |
| F-nav-drawer-06 | `73f744c` | a pressed item's block fades in and out with its press | the block's alpha the press's target, not its ease | «coming in: [0.0, 0.0, 1.0, 1.0, …]» |
| F-nav-drawer-04 | `30a34c3` | items taller than the drawer's room scroll inside it, by a finger and by the focus | the scroll never enabled | «'Section 16' is not displayed» |
| F-nav-drawer-01 | `dbebf80` | the modal takes the focus, keeps it, lets Escape close it, and gives it back to the opener as it goes | no `requestFocus` of the holder on opening | «Focused = 'false'» expected of the opener, and «a leaving modal's items…» (the item never focused) |
| F-nav-drawer-01 | `dbebf80` | (same) | no `returnFocus` as `open` turns false | «Focused = 'true'» expected of the opener at +64 |
| F-nav-drawer-02 | `03592d8` | a leaving modal's items answer no tap and no key | the leaving pointer filter consumes nothing | «a tap on a leaving item: expected 0 but was 1» |
| F-nav-drawer-02 | `03592d8` | (same) | the leaving key filter returns `false` | «Enter on a leaving item: expected 0 but was 1» |
| F-nav-drawer-03 | `bafc48e` | under reduced motion the modal fades in and out where it stands over 150 ms | a tween of 0 ms under reduced motion | «coming in: [null, (0.0, 1.0), (0.0, 1.0), …]» |
| F-nav-drawer-03 | `bafc48e` | (same) | the slide kept under reduced motion | «where it stands: [null, null, (-290.0, 0.03), …]» |
| F-nav-drawer-07 | `1a226ee`, reverted `d2bf69b` | — | the cap removed | **survived**: the finding was withdrawn |

**The public API changed** in `dbebf80`: `FieldModalNavigationDrawer` takes an optional trailing
`returnFocus: FocusRequester? = null`, as `FieldModalSideSheet` does; `:field-core:updateKotlinAbi` updated the three
dumps in the same commit (source-compatible, the JVM and klib signatures change, marked `!` with a
`BREAKING CHANGE` footer). The sample does not pass one yet (the known «the sample passes no returnFocus»). The
drawer's twelve goldens (`FieldNavigationDrawerTest`) pass unchanged after every commit.

### After

The same two scratch tests, re-run on `bafc48e`, to `/private/tmp/b89-nav-drawer/after/`:

- F-nav-drawer-01: `after/sample-*/log.txt` — opened by «Menu», the focus is in the drawer (the holder), five Tabs
  walk its three items and stay on the last (`tabbed-last.png`: the ring on «Settings», nothing under the scrim
  focused), and Escape closes it in all three passes («drawer still open after Escape: false»; before `true`).
  `after/lab/modal-dark-d1/log.txt`: Tab and Shift+Tab stay inside (before they reached «Behind» and the opener).
- F-nav-drawer-02: `after/lab/modal-dark-d1/log.txt` `leaving-tap`, `leaving-key`: `picked=0` and the bar standing
  through the exit (before `picked=1` and the bar travelling).
- F-nav-drawer-03: `after/lab/modal-dark-d1/rm-open.png`, `rm-close.png` — the drawer and its scrim fade over
  +48…+176 where the drawer stands, its block's alpha 0 → 1 and back (`log.txt`), before one frame;
  `after/sample-*/rm-open.png`, `rm-close.png` the same in the sample.
- F-nav-drawer-04: `after/lab/modal-many/swipe-last.png` — a finger's swipe scrolls to «Section 16», and twelve Tabs
  bring «Section 12» into view at 228…276 (before 616…664, past the screen).
- F-nav-drawer-05: `after/lab/standard-long/select-long-last.png`, `after/lab/modal-long/select-long-last.png` —
  «Notifications from every device yo…», the ellipsis 16 dp before the drawer's end.
- F-nav-drawer-06: `after/lab/standard-dark-d1/press.png`, `select-2.png` — the block comes in over the press and,
  lifted, eases out over +16…+96 with the label's colour, where before it was gone at +16.
- F-nav-drawer-08: no frame shows a key; the kept test is the proof.
- Everything else as before: the slide, the scrim, a pick sliding out with the bar travelling, the reopen mid-exit,
  the standing drawer's bar, the hover tint, both themes, density 2 (`after/lab/modal-dark-d2/`,
  `after/sample-dark-d2-mouse/`). F-nav-drawer-09 unchanged (`after/lab/modal-dark-d1/drag.png`).
- Scrolled, the accent bar's primitive moves with its item outside the drawer's block (`after/lab/modal-many/log.txt`
  `swipe`: the bar at y −340): the host draws it unclipped, the known «FieldHost not clipping a component's block to
  its bounds»; in the modal it is off the screen's top.

## Not verified

- The browser, iOS and Android: not run; the changes are common code with no platform part.
- A real touchscreen, trackpad or mouse wheel: only the test's injection (the wheel moved nothing in the scratch
  lab's «wheel» step before or after, as the side sheet's lab found, since it sent the wheel without moving onto the
  drawer first; the kept test scrolls by a finger).
- A screen reader: only the semantics tree (focus, `Role.Tab`, `selected`). The modal drawer has no pane title or
  Dismiss action, as no overlay of the kit has.
- Right to left: the drawer's Up and Down are not mirrored, and the drawer was not composed under RTL in this pass.

## Gate

On `d2bf69b` with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck --continue` exited 0 — 347 tests in the JUnit XML, none failed or errored;
both ktlint checks clean. `:field-core:updateKotlinAbi` was run for `dbebf80` (the new `returnFocus`) and again after
`bafc48e` (no change).
