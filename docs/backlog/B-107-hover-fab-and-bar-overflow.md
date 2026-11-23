---
id: B-107
title: "Hover eases over `press.fade`; the FAB menu's button stands still; app bars put what does not fit in an overflow menu"
status: done
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-97]
---

# B-107 — Hover eases over `press.fade`; the FAB menu's button stands still; app bars put what does not fit in an overflow menu

The designer's **27**: hover on a shapeless control comes and goes over `press.fade`, as its press block. **39**: the FAB menu's button does not move when it opens; the actions open towards the free space. **40** (a): the top app bar, the bottom app bar and the toolbar put the actions that do not fit into an overflow menu («ещё», the kit's `FieldMenu`).

- AC: each with kept tests and killed mutants; at 260 dp no title or action shrinks to nothing.

## Result

Looked at first in frames (a throwaway test, deleted: a `FieldHost` in a `FieldTheme` with breathing off; 16 ms
frames on contact sheets with a per-frame pixel diff — pixels changed by more than 6 in a channel — in
`/private/tmp/b89-bars/before/` and `after/`). Hover, at density 2, dark and light: a real mouse entering and leaving
the text button, the icon button, the icon toggle, a sheet row, a dialog button, a top bar's icon button, a menu item,
a list row, a navigation bar item, a drawer item and a date picker's day (`hover-*`). The FAB menu with two actions,
closed and opening, in each corner of a 420 × 360 box (`fab-*`). At 260 and 390 dp, light, density 2: a top bar with
a back button, a long title and five actions, a short-titled one with three, a bottom bar with six and its FAB, a
toolbar with seven (`bars-*`), and in `after/` each bar's overflow menu opened (`bars-260-root1.png`).

**27 — hover eases.** Before, every hover stood whole on the frame after the mouse came and left on the frame after it
went: 15 139 px at in+16 and again at out+16 on the text button, 7 547 the icon button, 7 517 the icon toggle, 35 993
the sheet row, 15 418 the dialog button, 7 506 the bar's icon button, 36 739 the menu item, 5 512 the list row,
36 575 the navigation item, 5 811 the drawer item, nothing between (`before/hover-log.txt`). The day stood outside
the throwaway's window there and was not seen before; its code drew the same cut (`hovered && !pressed`). Now how
much of each hover is drawn follows one value, `rememberHoverShown` (`shape/FieldControl.kt`): `press.fade`, 70 ms of
smoothstep, the target itself under reduced motion. What a hover shows stays each control's own — the surface under
a text, icon or icon-toggle button, a sheet row and a dialog button; the pages' tint over a bar's icon button, a menu
item, a list or options row, a navigation or drawer item and a day. After: the text button's surface comes in over
in+48 … in+96 and leaves over out+48 … out+96 (`after/hover-text-dark.png`); the tints change by less than 6 levels a
frame, so no frame of the bar's icon, list row, navigation item or drawer item passes the diff
(`after/hover-baricon-dark.png`: the tint in over in+64 … in+96, out over out+16 … out+80), and the menu item's 9 %
moves in two frames of a third each (`after/hover-menuitem-dark.png`); the day's 8 % over its dark cell is too faint
to read on the sheet and is read by the kept test's pixel. **Decided (D14):**

- where the press block eases too (the bar's icon button, a day, a navigation or drawer item, a list row), the tint
  gives way to it: drawn at `hover × (1 − press)`, a cross-fade, where it used to vanish on the press's first frame;
  where the press is still a cut (a menu item, a sheet row, a dialog button) the tint still hides under it at once;
- an options list's highlighted row — the keyboard's place in a combo field's list — is drawn as a hover is, so it
  eases too as it moves;
- a hover on a disabled control shows nothing, as before.

**39 — the FAB stands still.** Before, `FieldFabMenu` was one `Column`: opening it put the actions above the FAB and
widened the column to theirs, so the FAB jumped wherever the menu was not placed by its bottom end — at a top-start
box's (16, 16) closed, at (128, 128) open, the actions growing down from the box's top (`before/fab-*`,
`before/fab-log.txt`). Now the menu is the FAB's 56 dp whether open or closed, the FAB at its bottom end, and the
actions stand past its bounds; in every corner the FAB stays at its place (`after/fab-log.txt`), the actions opening
below and from the start at the top start (`after/fab-horizontalBias-1.0_verticalBias-1.0.png`). **Decided (D14):**

- which way: on each axis, the side with the more room in the first layout up the tree that places the menu off its
  centre (a pixel's difference): above or below the FAB, 8 dp from it (the old gap); from the FAB's end towards its
  start, or from its start. Centred all the way up — or before the first placement — above, from the end: the Actions
  page's drawing, so `FieldFabMenuTest`'s goldens (the menu at a box's bottom end) are unchanged;
- the actions keep their order down the page either way, the first at the top;
- whatever holds the menu must not clip that room (said in the KDoc); a layout that wrapped the open menu no longer
  grows with it;
- Compose does hit-test a child placed past its parent's bounds while nothing on the way clips it (F-fab-04 feared
  it would not): the kept test's finger and the existing tests' clicks reach the actions;
- the press gate of B-93 took a capsule standing past its menu for content inside a scroll and held a finger's press
  for the tap timeout; `insideScroll` now passes over a node that stands its content past itself on purpose
  (`FieldControlState.overhangHost`).

**40 — the bars' overflow.** Before, at 260 dp the top bar's title had no width at all and its last action was 16
wide, the bottom bar's FAB covered its fifth action, and the toolbar's actions past its edge were 0 wide
(`before/bars-260.png`; B-89 F-app-bars-03). Now each bar has an overload taking a list of `FieldBarAction`s and puts
what does not fit into a `FieldMenu` behind an overflow button (`FieldBarActions.kt`): at 260 the top bar keeps «A
long titl…», one action and the button; the bottom bar two actions and the button, clear of the FAB; the toolbar three
and the button (`after/bars-260.png`); at 390 the long-titled bar keeps three of five and the others all theirs
(`after/bars-390.png`). **Decided (D14):**

- the API: `FieldBarAction(icon, label, onClick, enabled = true, alwaysShown = false)` in a list, in new overloads
  of `FieldTopAppBar`, `FieldBottomAppBar` and `FieldToolbar`; a bar needs its actions as data to put them into a
  menu, and the label is both the button's accessible name and the item's text. The slot overloads stay as they were,
  their actions standing however little room there is (their KDoc points to the list);
- the button: `FieldIcons.MoreVert` on all three bars, the toolbar's column too, named by the new
  `FieldStrings.moreOptions`, «More options» — Android's name for the overflow — not the split button's
  `moreActions`, so an app can name the two apart; it stands last, at the bar's end;
- which go: none while all fit; otherwise one 48 dp slot is the button's, an action marked `alwaysShown` keeps its
  slot (even where that leaves the title less), and the others keep the slots left from the start, so the last go
  first; the menu lists them in their order, a disabled one disabled; choosing one closes the menu, then acts, and the
  focus goes back to the button;
- the room: a small top bar's title keeps 96 dp of its text — two of the bar's buttons — or all of it when shorter,
  past its 16 (56 after a navigation button) and before its 8; a large bar's actions have the row beside the
  navigation button; the bottom bar's end 8 dp before the FAB's 16 + 48, or 8 dp before its end; the toolbar has what
  its parent gives it less its 12 dp ends (its height when vertical), and every action with no bound;
- the menu is `FieldMenu` as it is: its end at the button's end, 4 dp over its bottom, flipped above it where there is
  no room (the bottom bar's), at least 200 wide and 8 dp from the window's edge.

| Answer | Commit | Kept test | Mutant (after the commit) | Killed by |
|---|---|---|---|---|
| 27 | `b12b66d` | `FieldHoverMotionTest` «a shapeless button's hover surface comes and goes over press fade, not in one frame» (the host's primitive, a real mouse) | `rememberHoverShown`'s `tween(PRESS_MS, …)` → `tween(0, …)` | «t: the surface's alpha steps by 1.0 in a frame: [0.0, 1.0, 1.0, …]» |
| 27 | `b12b66d` | `FieldHoverMotionTest` «a tinted hover comes and goes over press fade on every shapeless control» (a pixel in each control, dark and light) | (same) | «the bar's icon button (Dark): the hover steps by 18 of its 18 levels in a frame» |
| 27 | `b12b66d` | (same) | the navigation item's tint drawn whole while hovered | «a navigation item (Dark): the hover steps by 13 of its 13 levels in a frame» |
| 27 | `b12b66d` | (same) | the day's tint drawn whole while hovered | «a day (Dark): the hover steps by 18 of its 18 levels in a frame» |
| 39 | `63dd230` | `FieldFabMenuBehaviourTest` «the FAB stands still when the menu opens, and its actions open towards the free space» (four corners) | the actions always above (`if (false)`) | «TopStart: the actions stand 8 dp below the FAB ==> expected: <80.0> but was: <-96.0>» |
| 39 | `63dd230` | `FieldFabMenuBehaviourTest` «an action past the menu's bounds takes a finger, its press shown at once» | `state.overhangHost = host()` removed | «48 ms after the finger, the press shows: p = 0.0» |
| 40 | `b6551a3` | `FieldBarOverflowTest` «the actions that do not fit go into the menu from the end, the always shown kept» | no slot for the button (`slots - 1` → `slots`) | «one slot is the menu's ==> expected: <[false, true, true, true]> but was: <[false, false, true, true]>» |
| 40 | `b6551a3` | `FieldBarOverflowTest` «at 260 dp the bars keep their title and every action they show whole, the rest in the menu» (bounds; the menu opened and an item clicked) | the top bar reserves nothing for its title | «the title keeps its room: 4.0» |
| 40 | `b6551a3` | (same) | the bottom bar reserves nothing for its FAB | «B3 stands clear of the FAB: Rect.fromLTRB(152.0, 68.0, 200.0, 116.0) against Rect.fromLTRB(196.0, 68.0, 244.0, 116.0)» |
| 40 | `b6551a3` | `FieldBarOverflowTest` «at the design's 390 dp the sample's three actions stand without a menu» | a slot counted 96 dp | «Did not expect any node but found '2' nodes that satisfy: (ContentDescription = 'More options' …)» |

The gate at `b6551a3` (`:field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck
:field-core:checkKotlinAbi`), read from the JUnit XML: `field-core` 474 cases in 117 classes, `sample` 32, none failed
or skipped; ktlint clean; the ABI dump matches. Each mutant was run after its commit, read from the JUnit XML, and reverted with `git checkout -- <file>`. No golden
moved: `FieldButtonTest`, `FieldToggleButtonTest`, `FieldFabMenuTest`, `FieldTopAppBarTest`, `FieldBottomAppBarTest`,
`FieldMenuTest`, `FieldListTest`, `FieldNavigationTest`, `FieldNavigationDrawerTest`, `FieldDatePickerTest` and the
screens' parity are green at rest (a hover state is a hover held past its 70 ms). `FieldListTest` hands `PanelLayout`
the hover as 0 or 1 where it handed a boolean. The public API grew — `FieldBarAction`, three overloads,
`FieldStrings.moreOptions` (the full constructor gains a parameter) — and `:field-core:updateKotlinAbi` is in
`b6551a3`. The sample is unchanged: its bars have three actions at 390 dp and nothing overflows.

Not verified: wasm, iOS and Android only compiled, never run; nothing in a window (B-89's rule); the overflow menu's
position at a window's edge beyond what `FieldMenu`'s own tests hold; a FAB menu inside a parent that clips.

