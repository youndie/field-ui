# B-89 — screens: the sample's six demo screens

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over the round-2 screens as the
sample composes them — `SettingsScreen`, `ListScreen`, `FormScreen` and their `Desktop*` versions in
`sample/src/commonMain/kotlin/io/github/youndie/field/sample/screens/`, reached through
`FieldUiSample(SampleSection.Screens)` — 2026-11-22.

## How it was looked at

A throwaway test in `:sample` (deleted before committing) wrote contact sheets — each frame over its per-frame pixel
diff from the frame before (pixels changed by more than 6 in a channel, in orange), 16 ms apart or every second or
fourth frame — with a log per pass (`log.txt`: every frame's changed pixels and their box), to
`/private/tmp/b89-screens/before/`:

- **the sample** (`overview/<width>-<theme>/whole.png`): `FieldUiSample(SampleSection.Screens)` with the clock held, in
  a window 1330 wide (dark and light) and 390 wide (a phone's: the screens scrolled sideways), 3700 tall so the whole
  section stands in one frame;
- **each screen** as the sample hosts it — a `FieldHost` on the ground in a `FieldTheme`, the screen at its own size
  (390 × 844, 1280 × 800) — in four passes: dark and light with motion at density 1 (`dark-mo-d1`, `light-mo-d1`),
  dark with motion at density 2 (`dark-mo-d2`), dark under reduced motion (`dark-rm-d1`);
- **per screen**, a second at rest (`rest`, `rest-after`) and every control used as a user would: on the phone by
  touch, on the desktop by the mouse —
  - settings (`settings/`, `dsettings/`): the theme tabs, each switch, a switch's label, the chips, a slider drag,
    the Data buttons held, the navigation bar or rail, hover on Reset (`hover-reset`);
  - list (`list/`, `dlist/`): opening another device (`open-headphones`, `open-tv`, `open-mouse`, `open-gamepad`), a row
    held (`hold-watch`), a row dragged sideways (`drag-speaker`), the filter tabs, the card's buttons, the bar or rail,
    the wheel over the detail panel, hover over a row; at full scale in `listdetail/` (`open-watch`, `hold-tv`,
    `drag-speaker-slow`);
  - form (`form/`, `dform/`): focusing, clearing and typing the name, typing the password past 8, the checkbox and
    its label, a radio and its label, the disabled port, Save, Tab through the whole form (`tab-keys`).

What was right and stays: every screen at both densities lays out as at 1 (`dark-mo-d2/*`: the same places at twice
the pixels); both themes; the light of the selected and switched-on controls reaching the ground across a whole screen
(B-83 holds); the waves of every press crossing the screen; every control the screens compose answering as its own
group's report describes; the open device's and the detail panel's words in the text colour on the selected card's
fill (B-64); the form's Tab order (name, password, proxy, the option, the two choices, Cancel, Save; the disabled port
skipped); Save enabled once the password reaches 8; reduced motion turning every transition the kit draws at once.

## Findings

### F-screens-01 — opening a device makes the last row vanish and grow back, as if added (local)

The list screens compose the devices before the open one and after it as two `FieldCardPanel`s by position, the panel
of rows after the open one at the same call whatever the open one is. When the open device moves up, the panel under
it gains a row: the kit sees a row arrive at its end and grows it in over `field.split` (the list's arrival,
F-list-03), so the last device — which arrived nowhere — vanishes for 140–180 ms and grows back with its line, while
every other row's words jump by a row in one frame. `list/dark-mo-d1/open-headphones.png`: TV gone at +128 … +256,
its line growing at +144 … +256, the row back by +320 (the same in `light-mo-d1`, `dark-mo-d2`); the desktop's Gamepad
the same in `dlist/dark-mo-d1/open-mouse.png` (+96 … +272). Opening a device further down shrinks that panel instead:
its last rows vanish in one frame (`listdetail/dark-mo-d1/open-watch.png`, +112). Under reduced motion the arrival is
at once and nothing vanishes (`dark-rm-d1`). Nothing was added or removed: the screen is telling the kit the wrong
thing. **Fix**: the two panels are keyed by the open device, so each opening composes new panels of the devices around
it — no row arrives, none leaves — and the change of the open device is drawn as the screen draws it at rest. How the
opening itself should move is F-screens-06.

### F-screens-02 — a closed device's status stays muted on the accent fill (local)

`DevicePanel` sets the status `muted` always. A row pressed or dragged, as the kit says (`FieldCardPanel`'s KDoc,
`FieldTheme.onAccentFill`), stands on the accent fill, where every word is the text colour (`color.rules.onAccentFill`,
B-64): the name turns, the status does not. `listdetail/dark-mo-d1/hold-tv.png` +64 … +192 (a touch held on TV: «TV»
light, «Not connected» grey on the fill), `drag-speaker-slow.png` +112 … +544 (a row torn sideways and lit),
`list/light-mo-d1/hold-watch.png`; on the desktop the same panel (`dlist/`). **Fix**: the status reads
`FieldTheme.onAccentFill`, as the kit's own card subtitle does.

### F-screens-03 — a tap on a label beside a switch, the checkbox or a radio does nothing (local)

Already reported for the sample's header and sections (F-checks-switch-04); the screens have the same. A tap on
«Bluetooth» in the phone's settings (`settings/dark-mo-d1/label-bluetooth.png`: only the last press's wave fading),
«Airplane mode» on the desktop's (`dsettings/dark-mo-d1/label-airplane.png`), «Connect automatically» and «2.4 GHz» in
the phone's form (`form/dark-mo-d1/checkbox-label.png`, `radio-label-24.png`) and the desktop's
(`dform/dark-mo-d1/checkbox-label.png`): nothing changes. The engine's settings panel toggles a switch from anywhere in
its row. **Decided** (D14): a tap on a switch row's label — the row's whole width up to the switch, its whole 56 —
toggles the switch; a tap on the option's or a choice's label toggles the checkbox or selects the radio; on release, as
a tap on the control does; the mouse shows the hand over it. The label adds no press look and sends no wave of its own
(the control's press position is read from the control's own clickable, `shape/FieldControl.kt`, so a shared
interaction source would send the wave from the wrong place): what moves is the control turning. No second Tab stop and no action of its own for a reader: the control is already named by its label.

### F-screens-04 — a long label pushes the switch out of its row (local)

`SwitchRow` puts the label before the switch with no weight (already reported for the sample's `Toggle`,
F-checks-switch-05): a label wider than the row leaves the switch's box of 52 no width at all, and the switch is not
drawn. Composed with a label of 52 characters (the sample's own words fit): the switch's node 0 wide. **Fix**: the label
takes the row's remaining width and ends in an ellipsis on one line (`cmp-ui-component` §9: a word ends in an ellipsis);
the switch keeps its box.

### F-screens-05 — the desktop's rail runs 116 dp past its screen, into the next one (local)

`DesktopRail` stands the rail `offset(y = 116.dp).fillMaxHeight()`: an offset does not shorten what fills the height,
so the rail is the screen's 800 tall from 116 down and ends 116 dp under the screen. In the sample the three desktop
screens stand 32 dp apart: each rail runs across the gap and under the next screen's plate, so the three rails read as
one line from the first screen's top to the caption under the last (`overview/1330-Dark/whole.png`,
`overview/390-Dark/whole.png`; the seam is the next screen's 120 dp plate starting over it). The screens' references
are cut at 800 and could not see it. **Fix**: the rail stands under a padding of 116, so it fills what is left of the
screen and ends at its bottom.

### F-screens-06 — opening a device is a cut (reported: a look the design does not draw)

With F-screens-01 fixed the open device changes in one frame: the old card becomes a row, the tapped row a card. The
round-2 screens draw the list at rest only; the kit has `field.split` for a row set apart and `field.merge` for one
growing back (`FieldCardPanel`'s `separated`), but a panel's rows are all one height and the open device is a card of
its own, taller. Whether the tapped row should part from its panel and grow into the card, and the card shrink back into
a row, is a motion the design does not draw and that would change the kit (a panel row that grows into a card). Left
to triage.

### F-screens-07 — for one frame after a device opens, the old card's light falls on the new panel (reported: known)

On the frame the open device changes the panel now standing where the selected card stood is drawn lit, and the new
card unlit (`listdetail/dark-mo-d1/open-watch.png` +112, `list/light-mo-d1/hold-watch.png` +336); the next frame is
right. This is the known light one frame behind a source that switches at once (`host/`); not re-reported, recorded
here because it is the most visible place in the sample to see it.

### Seen and not raised

- The Settings screens' theme tabs do not change the theme, nor the navigation bar or rail the screen: the screens are
  demos holding their own state, and the sample's header switches the theme.
- The tooltip on Reset did not open within the 450 ms the hover lasted: the kit's delay is 500 ms (`FieldTooltip.kt`
  `SHOW_MS`); the tooltip group's.
- The password turning valid turns its line, its icon and its helper, and enables Save, in one frame
  (`form/dark-mo-d1/type-password.png` +16): a value set by the app (known), the text field's group and the button's.
- A row dragged sideways and let go stays torn for about 250 ms before growing back (`drag-speaker-slow.png`): the
  panel's (`FieldPanel.kt`, the list and card groups).
- Already known and reported elsewhere: waves and light one frame behind; hover as a one-frame cut; a scroll or drag
  starting on a clickable pressing it.

## Fixes

All in the six screen files; the kept test is `sample/src/desktopTest/.../ScreensLookTest.kt`, which composes each
screen as the sample hosts it (a `FieldHost` on the ground, the clock held) and acts through the real path
(`performTouchInput` / `performMouseInput`, semantics, pixels).

| Finding | Commit | The cause and the fix | Test | Mutant | Killed |
|---|---|---|---|---|---|
| F-screens-01 | `d6ffe74` | `ListScreen.kt`, `DesktopListScreen.kt`: the panels around the open device wrapped in `key(open)` | `opening a device leaves the last row drawn in every frame` — the last row's ink, every frame for 400 ms after a tap (phone) or a click (desktop), against its ink at rest | M1: the phone's after-panel unkeyed; M7: the desktop's | both: «TV's word fell to 0 px of its 73», «Gamepad's word fell to 0 px of its 300» |
| F-screens-02 | `dd68a3d` | `ListScreen.kt` `DevicePanel`: the status `text` when `FieldTheme.onAccentFill`, else `muted` | `a held device's status is the text colour on the accent fill` — no text-coloured ink in the status at rest, more than 60 px of it after 200 ms held | M2: the status `muted` always | yes: «the status on the fill has 0 px» |
| F-screens-04 | `b9b8f6c` | `SettingsScreen.kt` `SwitchRow`: the label in a `Box(weight(1f))`, one line, an ellipsis | `a long label leaves the switch in its row` — a label of 52 characters: the switch at least 40 wide, inside the row, still on | M4: the weight removed | yes: «the switch is 0.0 wide» |
| F-screens-03 | `4988d08` | `SettingsScreen.kt` `usesControl` (a tap on release, the hand, no focus, no action) on the switch row's label, the form's option label and `Choice`'s label; the desktop form takes the phone's `Choice` | `a tap on a control's label uses the control` — on both settings screens a tap on «Bluetooth» and between «Airplane mode» and its switch toggle them; on both forms a tap on «Connect automatically» and «5 GHz» | M3: the switch row's label without it; M6: the desktop form's option without it | both: «desktop false: Bluetooth's label», «desktop true: the option» |
| F-screens-05 | `65f8f36` | `DesktopSettingsScreen.kt` `DesktopRail`: `padding(top = 116.dp)` for `offset(y = 116.dp)` | `the desktop's rail ends at its screen's bottom` — each desktop screen at 1280 × 800 in a window 1000 tall: no accent pixel and no plate under 806 beside the rail | M5: the offset back | yes: «accent pixels under the screen … but was: <220>» |

Each mutant was run after its commit, the aimed test named in the JUnit XML's `<failure>`, the file restored with
`git checkout`. The five tests failed on the code before the fixes for the reasons the mutants show.

**After-frames** (`/private/tmp/b89-screens/after/`, the same passes): `list/dark-mo-d1/open-headphones.png` — TV
stays in every frame, no line grows; `dlist/dark-mo-d1/open-mouse.png` — Gamepad the same; the only frame of change
left is the opening's own (F-screens-06), with the known light lag on it (F-screens-07);
`listdetail/dark-mo-d1/hold-tv.png` — «Not connected» turns light with the name once the fill is half drawn (+80),
as the kit's card subtitle does; `settings/dark-mo-d1/label-bluetooth.png` — the switch's thumb travels off from the
release (+112 … +256); `form/dark-mo-d1/checkbox-label.png`, `radio-label-24.png`, `dsettings/dark-mo-d1/label-airplane.png`,
`dform/dark-mo-d1/checkbox-label.png` — the control turns; `overview/1330-Dark/whole.png` — each desktop rail ends with
its screen, the gaps between the screens are ground again.

The screens' parity is unchanged: all twelve counts of `ScreensTest` equal their pinned `KNOWN` numbers
(S1 1672 / 1820, S2 2198 / 2091, S3 3295 / 3040, D1 2768 / 2880, D2 6953 / 6826, D3 5792 / 5571). No public API
changed (the sample has none); `:field-core` was not touched.

## Not verified

- A real touchscreen, trackpad or mouse: only the test's injection. A screen reader: only the semantics tree (the
  labels keep their text nodes; the controls keep their names).
- wasm and Android: the sample's screens are common code and the fixes use only foundation and ui APIs
  (`key`, `pointerInput`, `detectTapGestures`, `pointerHoverIcon`, `padding`), but the browser and the phone were not
  run.
- The tooltip on Reset with a hover past its 500 ms delay was not looked at in the screen (the tooltip group's).
