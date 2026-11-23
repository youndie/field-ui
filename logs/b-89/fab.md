# B-89 — fab: `fab`, `extended-fab`, `fab-menu`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldFab`,
`FieldFabSheet` (the FAB growing into a sheet), `FieldExtendedFab` and `FieldFabMenu`, 2026-11-22.

## How it was looked at

A throwaway test in `sample` (deleted before committing) composed `FieldUiSample(SampleSection.Actions)` in
`runSkikoComposeUiTest` with the clock held, scrolled the page to «Floating actions» by its semantics action
(`performScrollTo` waits for an idle the field never reaches), and wrote every frame 16 ms apart, a contact sheet
and a per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before) to
`/private/tmp/b89-fab/<pass>/`:

- **passes**: dark and light, motion and reduced motion, density 1 and 2 (`dark-mo-d1`, `light-mo-d1`,
  `dark-rm-d1`, `dark-mo-d2`, `light-rm-d2`; the window 1280 × 1000 dp at either density);
- **per pass**: the floating actions at rest for 1.2 s (`rest`); the FAB pressed 160 ms (`fab-press`) and hovered
  (`fab-hover`); the extended FAB tapped to collapse and to expand (`ext-collapse`, `ext-expand`, a 112 ms press
  each) and hovered (`ext-hover`); the menu opened and closed by its FAB (`menu-open`, `menu-close`,
  `menu-open2`, `menu-close-tap`), an action pressed 160 ms (`menu-item`), an action hovered (`menu-item-hover`),
  focused and tabbed (`menu-focus`), Escape from a focused action (`menu-escape`), the menu opened by Enter
  (`menu-open-keys`), keyboard focus on the FAB and Tab to the extended FAB (`fabs-focus`).

`FieldFabSheet` is not in the sample, so a second throwaway test in `field-core` composed it as its KDoc says, filling
a `FieldHost` of 390 × 700 in a `FieldTheme`, opened by a tap on the FAB and folded by a tap on the scrim, in four
passes (`/private/tmp/b89-fab/sheet/`: `dark-mo-d1`, `light-mo-d1`, `dark-rm-d1`, `dark-mo-d2`). A probe beside it
(`/private/tmp/b89-fab/probe-wide-sheet.png`) put the menu in a top-start box and the sheet in a box 600 wide, and
read where focus stands after Escape.

What was right and stays: the FAB at rest, pressed (the squash, the wave, the release) and hovered (nothing but the
pointer, D18) in both themes; the extended FAB's press and its collapse and expansion over `field.morph`, left edge
fixed, the icon staying 16 dp in, and at once under reduced motion; the menu's actions fading in and out over
`field.morph`, right-aligned, 56 apart, an action's press drawing the page's pressed capsule (accent edge and light)
and easing out as the menu closes; the keyboard ring on the FAB, the extended FAB, the menu's FAB and each action;
Enter opening the menu; the sheet's morph, scrim, plus and content as B-19 built them, and its 150 ms cross-fade
under reduced motion. Density 2 draws every one of them exactly twice the size of density 1 (the extended FAB
211 px against 106 dp, the menu's FAB 112 px), no unit error found.

## Findings

### F-fab-01 — the menu's FAB turns over in one frame while its actions fade (local)

Opening, the FAB goes from the accent circle with the plus to the selected block with the close icon in a single
frame, and back on closing, while the actions take 280 ms to fade in or out. The fill pixel left of the icon
(`menu-open/t0096.png` → `t0112.png` at (296, 264), `dark-mo-d1`): `#4CCCF1` → `#255262` in one frame; closing,
`menu-close/t0096.png` → `t0112.png`: `#1F4F5F` → `#4CCCF1`. The same in every motion pass (`light-mo-d1`,
`dark-mo-d2` `menu-open.png`, `menu-close.png`, `menu-escape.png`, `menu-close-tap.png`).

The design draws the menu closed and open (`R4-Actions`, «Меню FAB»; `components.json` `fab-menu`: «открытая
кнопка: accent.fill и значок закрытия») and animates neither; the motion is the kit's (D14), and B-20 chose
`field.morph` for the actions. The FAB is the same menu's state, so it turns with them.

### F-fab-02 — the extended FAB's label is sliced by its own edge (local)

`clipToBounds` cuts the label at the capsule's right edge while the label is still visible: collapsing, the label
fades out over the first half of the morph, but the capsule's edge reaches the label's end at about a third, so for
the frames between, a letter is cut through by a hard vertical line («Creat», «Crea»: `ext-collapse/t0256.png`,
`t0272.png` in `dark-mo-d1` and `dark-mo-d2`, the latter's `t0272.png` at full size); expanding, the same frames
backwards (`ext-expand/t0288.png` … `t0320.png`). With the label «Create» it is about 35 ms (two frames) of each morph, at
alpha up to 0.36; a longer label is sliced for longer.

The design draws the capsule full and at 50 % with no label (`R4-Actions`, «Сворачивается: 50%»); how the label
leaves is B-20's choice (D14), which this keeps and bounds: the label is gone before the edge reaches it.

### F-fab-03 — Escape or a key on an action leaves keyboard focus nowhere (local)

The actions stop answering as the exit starts (`enabled = expanded`), which drops the focus they held: Escape from a
focused action (`menu-escape.png`, the ring gone at once, nothing focused afterwards) or Enter on one leaves no
focused node in the window (probe: 0 focused nodes after Escape). The next Tab starts from the window's top.
`cmp-ui-component` §9: focus returns to the opener on close. The opener is the menu's own FAB, which the component
holds, so it is local; only a key moves it there, as a pointer's close leaves the FAB focused already and a ring
after a click would be wrong (D18).

### F-fab-04 — the menu moves its FAB when it opens unless it is aligned to the bottom end (reported: the kit's layout)

`FieldFabMenu` is one `Column`: open, the actions are laid above the FAB and widen the column to theirs, so a
consumer who places the menu by its top or start sees the FAB jump. Probe: in a top-start box, the FAB at (0, 0)
closed and at (112, 112) open (two actions, 168 wide). The sample aligns it to `BottomEnd`, where nothing moves, and
the Actions page draws it in a screen's corner. Holding the FAB still for any placement means either reserving the
actions' room while closed (the closed menu becomes 168 × 168 instead of 56 × 56) or drawing the actions outside
the menu's bounds (where Compose gives them no pointer input); both change what a consumer lays out, so it is put to
the owner rather than decided here. Until then, the KDoc could say to place it by its bottom end.

**Fixed by [B-107](../../docs/backlog/B-107-hover-fab-and-bar-overflow.md)** (the designer's 39): the menu is the FAB's 56 dp and its actions open past it towards the free space.

### F-fab-05 — the sheet's handle stands at x 179 whatever the sheet's width (reported: `engine/`)

`fabMorph` (`engine/FieldContainers.kt`) places the handle at `179` — the centre of the prototype's 390-wide screen
less 16 — in both its branches, while `FieldFabSheet` passes the box's width for everything else. Probe in a box 600
wide (`/private/tmp/b89-fab/probe-wide-sheet.png`): the sheet spans 0–600 and its handle stands at 179–211, not at
the centre (284–316). The engine is ported 1:1 (D3); taking the width there (`width / 2 − 16`) is an engine change
held by its golden JSON.

Seen again here and already reported by the buttons' pass (F-buttons-05, `shape/`): folding, the handle is an `l`
primitive at `al = 0` until 60 % of the morph, and still draws its light, a short accent dash outside the shrinking
sheet (`sheet/dark-mo-d1/close/t0256.png` … `t0288.png`). The light one frame behind a source switched at once
(F-buttons-06, `host/`) shows under reduced motion too (`dark-rm-d1/ext-collapse.diff.txt`: 4 927 then 7 821 px).

## Fixes

All in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldFabMenu.kt`, held in
`FieldFabMenuBehaviourTest`; after-frames from the same throwaway test in `/private/tmp/b89-fab/after/<pass>/`.
No golden or reference moved: the parity counts of every extended FAB and menu state are the same before and after
(the menu closed 103 / 108 px, open 189 / 326, pressed 278 / 380; the extended FAB 200–605).

### F-fab-01 — the menu's FAB turns with its actions (`c6477ee`, `ef93495`, `fe941bd`; `e5d2179` the ktlint wrap)

The FAB turns over the actions' own eased value (`field.morph`, smoothstep, at once under reduced motion): a block
whose fill goes from the accent to `accent.fill` (the engine's `mix`, so both ends are exactly the accent shape's
and the selected block's colours) with the accent edge throughout and `selected` the same value; closed and still it
is the accent shape as before. The icons cross-fade, each turning by an eighth (`ICON_TURN`, 45°, decided here,
D14): the plus turned by 45° is the close icon, so half-way they lie on one another instead of drawing an
eight-armed star, as the first version did (`after/dark-mo-d1/menu-open.png`, recorded before `ef93495`, t+240). The
accessible name stays the state's: «Create» closed, «Close» open.

- Test `the menu's FAB turns with its actions, not in one frame`: the fill left of the icon read every frame while
  the menu opens and closes moves by under a quarter of the way per frame, with at least six frames on the way, and
  half-way the icons' ink is under 1.4 × the plus's.
- Mutants: the fill mixed by `expanded` instead of the eased value — killed (`open = true, the largest step in one
  frame is 1.0`); `ICON_TURN = 0f` — killed (`half-way the icons draw 99 px against the plus's 60`).
- After: the fill `#4CCCF1` at t+112, `#4CC4E6` t+176, `#45A6C3` t+240, `#327C93` t+304, `#265563` t+400
  (`after/dark-mo-d1/menu-open/`); `after/dark-mo-d2/menu-open.png` and `after/turn2.png` (the icon turning, density
  2), `after/light-mo-d1/menu-close.png`.

### F-fab-02 — the extended FAB's label fades before its edge cuts it (`5cec30f`)

The label's alpha is the smaller of B-20's (`2e − 1`, gone at half) and the room left past its end over the 16 dp of
padding it has when whole (`room / 16 dp`), placed with a layer at layout where the label's width is known. Whole the
label is drawn as before; with «Create» it is gone a frame earlier on a collapse, with a longer label (the test's
«Create a note») from a third of the way.

- Test `the extended FAB's label is gone before its edge cuts it`: at density 1 and 2, every expansion from 1 to 0.3
  whose edge stands inside the label's end leaves no pixel of the label off the accent inside the capsule; whole,
  the label is drawn.
- Mutant: the room term dropped — killed (`density 1.0, expansion 0.83: the edge at 132 px cuts the label ending
  at 132 ==> expected: <0> but was: <415>`).
- After: `after/ext-collapse-d2.png` (t+224 … t+288 at density 2: «Create» faint and whole at t+240, gone at t+256),
  `after/dark-mo-d1/ext-expand.png`.

### F-fab-03 — a key that closes the menu hands focus back to its FAB (`42ed388`)

Escape from the menu, or an action activated by a key (or by an accessibility click, which is not a pointer), moves
focus to the menu's FAB through a `FocusRequester` before closing; a pointer's click on an action leaves focus where
it was, so no ring follows a click (D18).

- Test `a key that closes the menu from an action hands focus back to its FAB`: Escape and Enter on a focused action
  close the menu with its FAB focused; a mouse click on an action closes it with the FAB not focused.
- Mutants: no `requestFocus` on Escape — killed; none on an action's key (`if (false)`) — killed (both `Failed to
  assert the following: (Focused = 'true')`); a pointer's click moving focus too (`if (true)`) — killed
  (`(Focused = 'false')`).
- After: `after/dark-mo-d1/menu-escape.png` — the ring leaves «Note» for the FAB at t+66 and stays on it as the menu
  closes.

## Not verified

- wasm and iOS were not run; the changes are common code with no platform branch.
- The icons' contrast half-way: the plus in the ground's colour on the accent and the close icon in the text's colour
  on `accent.fill` both stand at half alpha for two or three frames, low against a fill half-way between (looked at,
  `after/turn2.png` t+240 … t+256; not measured, and inherent to crossing a dark-on-light icon into a light-on-dark
  one, B-68's case).
- F-fab-04 and F-fab-05 are reported, not fixed.
