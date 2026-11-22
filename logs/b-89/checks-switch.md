# B-89 — checks and switch: `checkbox-radio`, `switch`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldCheckbox`,
`FieldTriStateCheckbox`, `FieldRadio` and `FieldSwitch`, as the sample composes them (the Selection section, the
header's «Reduced motion» and «Breathing»), 2026-11-22.

## How it was looked at

A throwaway test in `:sample` (deleted before committing) composed `FieldUiSample(SampleSection.Selection, mode)` in
`runSkikoComposeUiTest` with the clock held, and wrote contact sheets of frames 16 ms apart, each with a per-frame
pixel diff (pixels changed by more than 6 in a channel from the frame before), to `/private/tmp/b89-checks-switch/before/`:

- **passes**: dark and light with motion at density 1 (`dark-mo-d1`, `light-mo-d1`), dark with motion at density 2
  (`dark-mo-d2`), reduced motion dark at 1 and light at 2 (`dark-rm-d1`, `light-rm-d2`), reduced motion switched on
  from the header's own switch;
- **per pass**: the row at rest for 1.2 s (`rest-checks-*`); a touch press held 96 ms and released, 288 ms after, twice
  each — the checkbox, the three-state box (indeterminate → on → off), each radio, the disabled box, each switch
  (`press-<name>-<k>-*`); a quick click on each (`quick-*`); Space or Enter on a focused box, radio and switch
  (`key-*`); two clicks on the switch 48 ms apart (`double-sw-*`); a mouse entering and leaving (`hover-*`); the
  header's «Breathing» and «Reduced motion» switches flipped and back, and a click on the «Breathing» label
  (`header-*`, motion passes only); the theme switched from the header (`theme-<mode>-d<n>`);
- **a toggle by the app** (`byapp-<mode>`): a `FieldHost` in a `FieldTheme` as the sample composes it, the values set
  from code — every control on, the three-state box indeterminate → on → off, the radio moved — and three rows a
  consumer writes: a long label before a switch with no weight, a long label with a weight before a checkbox, and a
  switch left 20 dp by its neighbour;
- a probe in `field-core` reading the switch's knob primitive per frame after a click, Space and Enter, with and
  without a vertical scroll round it: all three start the travel on the same frame.

What was right and stays: the switch's travel over 160 ms with its colour and light rising with it, its press squash,
the quick double toggle (the knob turns back from where it is), a value changing on release and not on press, Space
and Enter on every control, the keyboard ring and none after a click, the disabled controls (0 px changed by a press),
hover showing nothing but the hand (research D18), the header's switches, reduced motion (every change in one frame),
the theme switch, and every look at density 2, the same as at 1.

## Findings

### F-checks-switch-01 — a checkbox's and a radio's selection turns in one frame, its mark popping (local)

A click on the checkbox turned the form from the ground to the accent edge and fill and drew the check in the same
frame; unchecking, the check vanished at once while only the press's tint eased out
(`press-cb-1-light-mo-d1.png` up+16; `quick-cb-dark-mo-d1.png` clk+16: 3 147 px). The radio moved the same way: the
old circle emptied and the new one filled with its dot on one frame (`quick-r5-dark-mo-d1.png` clk+16: 3 945 px,
`press-r5-1-dark-mo-d2.png` up+16). The three-state box swapped its dash for the check in one frame
(`press-tri-1-dark-mo-d2.png` dn+96 → up+16; `byapp-dark.png` ind+16). By the app the same (`byapp-dark.png` on+16,
off+16).

The design: no prototype has a checkbox or a radio, so how a check arrives is the kit's (D14). The switch's block
travels 160 ms (`tw('sw' + i, …, 160)`), the chip turns over 160 ms (`tw('chip' + i, …, 160)`), and the kit's toggle
button, card and list row turn their selection over the same 160 ms, smoothstep (B-89 F-buttons-02, F-list-09).
**Decided**: the form's selection — edge, fill and light — turns over 160 ms, smoothstep, at once under reduced
motion; the check, the dash and the radio's dot fade with it, the dash and the check each with its own turn so one
gives way to the other; a dot that has turned out leaves the composition. No new number.

### F-checks-switch-02 — squeezed, the switch's track and the forms shrink (local)

The track, the box and the circle took `size`, which yields to the constraints. A switch after a label with no weight
got no width at all and vanished but for a 1 px line, though it still toggled; a switch left 20 dp by its neighbour
drew its knob alone, as a grey square with no track (`byapp-dark.png`, rows 2 and 4; crop
`/private/tmp/b89-checks-switch/crops/byapp-dark-f0.png`). A checkbox or a radio given less than 20 dp shrinks its form
the same way. components.json gives the sizes as the control's («дорожка 44 × 22, блок 22 × 22», «форма 20 × 20»).
**Decided**: the forms keep their size (`requiredSize`) and stand centred on whatever the touch target is given,
overflowing it as Material's switch does; the target itself still yields. The row's layout is the consumer's
(F-checks-switch-05).

### F-checks-switch-03 — the radio's dot follows the medium and shrinks to half as a wave passes (local)

The dot is a primitive of 9 dp and follows the medium like every shape: the wave after a press nearby pulls its
contour in by up to 2 dp, and for about 100 ms the dot stands at half its size inside a ring that barely changes
(`press-r5-1-dark-mo-d2.png` up+112 … up+192; crop `/private/tmp/b89-checks-switch/crops/r5d2.png`), then swells past
it (up+272). The check and the dash, the checkbox's marks, stand still — they are drawn, not shapes — and the kit's own
KDoc says a press squashes the circle, not the dot. The engine has no radio; **decided** (D14): the dot is the radio's
mark, as the check is the checkbox's, and does not follow the medium (`followsMedium = false`, the engine's `med: 0`).

### F-checks-switch-04 — a click on a label does nothing (reported: `sample/`)

Every label beside a check or a switch in the sample is a text of its own: a click on the header's «Breathing»
changes nothing (`header-label-click-dark-mo-d1.png`: 0 px in ten frames), nor on «Reduced motion», the Form
screen's «Auto-connect» and band labels, or a Settings row's label. The engine's settings panel toggles a switch from
anywhere in its row (`hit`: `'sw' + Math.floor((y - g.panelY) / g.rowH)` across the panel's width). The rows are the
sample's (`FieldUiSample.kt` `Toggle`, `screens/SettingsScreen.kt` `SwitchRow`, `screens/FormScreen.kt`,
`screens/DesktopFormScreen.kt`). A consumer can make a row toggleable and pass its `interactionSource` to the
control, which then shows the press; the wave would not start, as the press position is read from the control's own
clickable (`shape/FieldControl.kt` `fieldClickable` sets `coordinates`). The kit has no labelled control.

### F-checks-switch-05 — a long label pushes the switch out of its row (reported: `sample/`)

The sample's `SwitchRow` and the header's `Toggle` put the label before the switch with no weight; a label longer
than the row leaves the switch no width (`byapp-dark.png` row 2, composed the same way). The sample's own words are
short and fit. With F-checks-switch-02 the switch keeps its size and overlaps the label's end instead of vanishing;
the row should give the label `weight(1f)`, as row 3 of the same sheet does.

### Seen and already known

The light one frame behind a source that switches at once: every reduced-motion change (`quick-r24-light-rm-d2`:
17 042 then 19 309 px), the theme switch (`theme-dark-d1`: 84 457 then 7 675), the radio's light still on the old
circle at clk+16. Not re-reported.
