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
