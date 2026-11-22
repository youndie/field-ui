# B-89 — menus: the menu, the combo field and the split button, frame by frame

Group `menus` (components.json `menu`, `split-button`): `FieldMenu`, `FieldMenuItem`, `FieldComboField`,
`FieldSplitButton` and their growth (`FieldMenuGrowth.kt`). Branch `fix/b-89-menus`, 2026-11-22, desktop JVM on the Mac.

## How it was looked at

A throwaway test (deleted before committing) composed `FieldUiSample` — the Selection section for the menu and the
combo field, Actions for the split button — in a 1024 × 768 dp test window with the clock held, scrolled the page so
the control stood in the middle, at the window's bottom (the menu flips above) or just under the tabs (the top), and
opened and closed each by its real path: a click on the anchor, then a pick, Escape or a press outside. Each frame was
the window's root and the popup's root (a second root) drawn together, cropped round the control; every 16 ms for a
second, a contact sheet of the first 30 frames and a per-frame pixel diff with the changed box and the growing block's
bounds (its test tag). The light's breathing was switched off in the header so the diff shows the menus, not the
breath. Runs: dark and light, reduced motion on, density 2 (2048 × 1536 px), middle / bottom / top; the arrow keys
through each list; a mouse hovering and pressing an item. A second throwaway test drove the public components directly
to count clicks.

Everything is under `/private/tmp/b89-menus/` (not kept): sheets `<scenario>-<phase>-<n>.png`, single frames
`f/<scenario>-<phase>-<ms>.png`, enlarged crops `z/`, the diff log `log.txt`, the click counts `probe.txt`.

What holds, looked at in every sheet: each menu grows out of its source's facing edge (the anchor's bottom, the
field's line, the arrow's bottom) and closes back into it (B-71, B-77, B-82); at the window's bottom all three open
above and grow up from the source's top (B-75); at the top they open below; under reduced motion nothing grows and the
whole menu fades over about 130 ms both ways; density 2 frames are the density 1 frames at twice the pixels; the
light theme matches the dark one; hover tints the item at once, a press draws the pressed block with its lit edge, and
the press's wave runs through the menu's surface as it does through every block (the engine's medium, D4). A press on
the anchor or the field while open closes the menu and does not reopen it.

## Findings

### F-menus-01 — the menu's content spills past the growing block for the last frames of the growth (local)

`GrowFromSource` lays the menu's content out at its full size from the first frame and fades it in over the last 15 %
of the growth, while the growing block is still smaller. For three to four frames (about 50 ms at the end of the
opening, the same at the start of the closing) two rectangles stand on screen: the block at about 90 %, and the
content's own panel edge, rows and words at 100 % past it — over the neighbouring date picker, "Forget" written over
"Tue, Nov 24". Every menu, both themes, both directions, every place.

- Frames: `menu-dark-open-1.png` (316, 332 ms), enlarged `z/menu-light-open-316-c.png`; `combo-dark-open-1.png`
  (316); `split-dark-open-1.png` (316); `menu-bottom-open-1.png` (316, above); closing `menu-top-close-escape-0.png`
  (82–114 ms), `combo-dark-close-pick-0.png` (140–156).
- The design: «раскрывается из источника за field.morph» — the menu comes out of the source; nothing draws a second,
  larger menu beside the growing one. B-71 decided the content fades over the last 15 % (D14), not that it stands
  outside the block.
- Local: `FieldMenuGrowth.kt`. The fix keeps B-71's timing and clips the content to the growing block while it grows;
  at rest nothing is clipped, so no golden moves.

### F-menus-02 — a menu that is not shown still takes clicks (local)

The popup keeps its content at full size while it grows and while it closes (B-82 keeps it composed for 280 ms), so
its items answer the pointer while they are invisible:

- a double click on the split button's option fires `onOptionClick` twice (the second click lands on the closing
  menu's same row 64 ms later: `probe.txt`, «clicks=2»);
- 150 ms after picking "Work" in the combo field, a click where "Guest" had stood — now the date picker, as far as
  the eye can tell — picks "Guest" (`probe.txt`, «choice=2»);
- 80 ms into a menu's opening, before any row shows, a click where "Rename" will be runs Rename (`probe.txt`,
  «renamed=1»).
- Frames: the rows are gone from 172 ms of `combo-dark-close-pick-0.png` while their bounds stay; the opening
  `menu-dark-open-0.png` shows no row before 316 ms.
- The kit's rule (cmp-ui-component §4, «Overlays»): closed, an overlay answers no click, and its actions stop
  answering as the exit starts.
- Local: `FieldMenuGrowth.kt`. The fix: the content takes the pointer only while the menu is open and grown; a press
  on it at any other time is consumed before the items see it.
- Not fixed here: a screen reader still finds the rows for the 280 ms of the close (their semantics stay; the existing
  `MenuGrowthTest` reads them to prove the menu is still closing). Recorded for the item.

### F-menus-03 — the arrow keys stop on an invisible holder past the last item (local)

`PopupKeys` gives the popup's focus to a holder that draws nothing, so that no ring shows before a key is pressed. The
holder stays focusable, and the arrows wrap through it: Down from the last enabled item, and Up from the first, put the
focus on nothing — no ring anywhere, Enter does nothing — and the next press goes on. The menu, the combo field's list
and the split button's menu alike.

- Frames: `menu-keys-keys.png` (key 3: Down from "Rename", the last enabled item — no ring; key 5: Up from
  "Connect" — no ring; key 8 again), `combo-keys-keys.png` (key 4), `split-keys-keys.png` (key 3).
- The kit's rule (cmp-ui-component §4, «Keyboard»): a focusable container is stepped over when the arrows wrap, or it
  is a dead stop where Enter does nothing.
- Local: `FieldMenu.kt` (`PopupKeys`). The fix: the holder lets go of being focusable once the focus has left it, so
  the arrows wrap from the last item to the first.

### F-menus-04 — a menu opened near the window's start stands flush against the window's edge (reported)

`FieldMenu` puts its end at the anchor's end; where that would put it past the window's start, `AnchorEnd` clamps it
to 0, so the sample's menu (anchor at 24 dp, menu 200 wide) stands at x = 0 with its left edge on the window's edge.
Every menu sheet shows it (`menu-dark-open-1.png`, 332 ms on; `z/d2-menu-rest.png`).

- The design draws the menu only in the middle of its artboard: silent on the window's edge (D14). A margin from the
  window's edge (and which one) changes where every clamped menu stands, a look the design does not draw: reported
  for the owner, not fixed.

### F-menus-05 — the opener looks closed while its menu is still closing (reported)

The combo field's line and arrow leave the accent, and the split button's arrow leaves the selected block, on the
frame of the pick, while the list takes 280 ms more to close (B-82): for about 100 ms the full list stands under a
field that already looks closed (`combo-dark-close-pick-0.png`, 76–124 ms; `split-dark-close-pick-0.png`, 92–124 ms).
On opening the line turns accent about 60 ms before the growth starts, which reads well.

- The design draws the open and the closed field, not the close between them (D14). Holding the open look until the
  menu is gone, or easing it with the close, changes the kit's look: reported, not fixed.

## Fixes

| Finding | Commit | Kept test | Mutant | Result |
|---|---|---|---|---|
| F-menus-01 | `fix(field-core): draw a growing menu's content inside its block` | `MenuGrowthTest` «the menu's content is drawn only inside its growing block, opening and closing»: every frame of an opening and a closing, no pixel of the popup inside the menu's rectangle more than 3 dp outside the growing block | the clip skipped (`… \|\| p >= 0f` draws the content whole) | killed: «frames with the content past the block … [288, 304, 576, 592, 608]» |
| F-menus-02 | `fix(field-core): let a menu take the pointer only while it is shown` | `MenuHiddenInputTest`: a double click on the split button's option runs it once; a click where a closing combo row had stood picks nothing; a click 80 ms into a menu's growth runs nothing — each with the click on the shown menu counted first, so the harness can see a click | the press never consumed (`!shown && false`) | killed: all three, by name |
| F-menus-03 | `fix(field-core): wrap a menu's arrow keys past its focus holder` | `FieldMenuBehaviourTest` «the arrows wrap from the last item to the first and back, never onto nothing» | the holder kept focusable (`canFocus = holding \|\| true`) | killed: «Failed to assert … Focused = 'true'» on the first item |

After-frames, looked at (same scenarios, same paths, captured again after each fix; the before-frames are kept under
`before/`):

- F-menus-01: `menu-light-open-1.png` 316 ms and enlarged `z/after-menu-light-open-316.png` — one outline, the rows
  fading in inside the block, "Forget" cut at the block's edge instead of written over the date picker;
  `menu-top-close-escape-0.png` 82–98 ms — the same closing. At rest nothing is clipped: the grown frames from 364 ms
  are the frames before the fix.
- F-menus-02: a change in input only, nothing drawn moves; `probe.txt` again: «renamed=0», «choice=1», «clicks=1».
- F-menus-03: `menu-keys-keys.png` — every one of eight presses shows the ring, Down from "Rename" back on
  "Connect"; `combo-keys-keys.png` — Down from "Guest" back on "Home"; `split-keys-keys.png` likewise.

No public API changed; no golden or reference moved. Not verified: wasm and iOS (the code is common; the desktop
popup was the only one run), and a real window.

Gate on the branch's head: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck
:sample:ktlintCheck --continue` — exit 0; JUnit XML: field-core 253 tests, sample 16, no failure.
