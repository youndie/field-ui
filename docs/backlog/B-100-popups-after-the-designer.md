---
id: B-100
title: "Popups: the tooltip fades, menus stand 8 dp from the window's edge, the opener stays open while its list shows"
status: done
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-100 — Popups: the tooltip fades, menus stand 8 dp from the window's edge, the opener stays open while its list shows

The designer's **19** the tooltip fades over `overlay.fade` both ways; **38** a menu (and the combo field's and split button's lists) stands at least `overlay.inset` (8 dp) from the window's edge; **28** the combo field's accent line and the split button's arrow block stay open while the list shows and fade with it.

- AC: each with a kept test and a killed mutant; no golden moves at rest.

## Result

All three answers are fixed, each with a kept test and mutants killed after its commit. Looked at first in frames (a
throwaway test, deleted: the window's root and the popups' roots composited, 16 ms frames, contact sheets and logs in
`/private/tmp/b89-popups/before/`), then after (`…/after/`). No golden, reference or parity cell moved: every change is
in motion or in where a popup stands next to the window's edge, and no golden draws either.

| Answer | What changed | Commit | Kept test | Mutant → killed by |
|---|---|---|---|---|
| 19 | `FieldTooltipBox` keeps its popup composed while it goes and fades the plate in and out over `overlay.fade` (150 ms, smoothstep), under reduced motion too (the design's reduced-motion rule for overlays is that fade). The mouse's 150 ms hide delay stays before the fade-out. Leaving, the plate takes no press or hover (laid out at no size where the popup draws past its bounds, F-tooltip-01; its presses consumed where it keeps its size) and is gone for a reader (`clearAndSetSemantics`). A carrier scrolled out of view still takes its tooltip at once (F-tooltip-05) | `26678d5` | `FieldTooltipBehaviourTest` «it fades in and out over overlay fade, under reduced motion too, and leaving it is gone for a reader» (the plate's ink per frame: ≥ 5 partial frames each way, never back, whole/gone within 208 ms; both motion settings) | layer alpha held at 1 → «fading in over several frames: … in=[0.0, 0.12, 0.12, …]»; leaving semantics kept → «a leaving tooltip is gone for a reader from its first frame» and the B-31 test's `assertDoesNotExist` |
| 38 | `FieldMenu`'s `AnchorEnd`, the combo field's `BelowStart` and the split button's `BelowStartOf` keep the popup at least `overlay.inset` (8 dp) from each window edge: pushed in from the start and the end (the start wins in a window too narrow), flipped above (B-75) where below it would end nearer the bottom than 8, never nearer the top than 8 above. The growth's source is recorded against the placed popup as before, so the menu still grows from its source's edge (B-71/B-77) | `a72bc88` | `MenuInsetTest` (each of the three at the start, the end, the top and swept a dp at a time over the bottom: the menu's content node 8 dp or more from every edge; the helpers' edge cases) | inset 0 → «places where it stood nearer the window's edge than 8 dp … at (0.0, 300.0) … gaps [0.0, …]» in all three; the flip ignoring the inset → «… gaps [… 6.0]» in all three and «would end 7 over the bottom: flips above» |
| 28 | The combo field's line and arrow and the split button's arrow read the list's own growth (`GrowFromSource`'s animatable, hoisted): wholly open while open, then as far open as the list still is from its source until it is gone (`openerOpenness`). Opening stays at once, on the press (B-89 F-menus-05: it reads well). Under reduced motion the list fades over 150 ms and the opener with it | `eda2c90` | `OpenerFollowsListTest` (closed by a reader's «Dismiss», no wave; the opener's region per frame against rest and open: ≥ 0.85 for the first two frames, going back with the list, partial for ≥ 2 frames, at rest once the list is gone; both motion settings) | closing opener at rest at once → «the opener stays open as the list starts to close: … 0.00, 0.00 …» (both); held open until gone → «it fades with the list, not in a cut: … 1.00, 1.00, … 0.00·» (both) |

Decided here (D14):

- The tooltip's fade-in starts from the frame it is shown: a mouse's 500 ms and the focus's next frame as before; the
  first visible frame is about 32 ms later, the smoothstep's start. Tab from one carrier to the next is now a 150 ms
  cross-fade: the new tooltip's popup stands over the leaving one, which takes no press (F-tooltip-03's concern was an
  opaque old plate over the new one's action; `after/tooltip-*-keys.png`, `tab+16…+112`).
- B-89's tooltip tests (F-tooltip-01/03/04/05) read the merged semantics tree: a tooltip found there is one being shown;
  the unmerged tree still lists a leaving plate's cleared children.
- The menus under reduced motion are as they were: no growth, the content fading over `overlay.fade` both ways.
- A menu's content node carries `MENU_CONTENT_TAG` (internal, like `MENU_GROWTH_TAG`) so a test can read where its popup
  stands; its semantics union is 2 dp taller than the block (an item's pressed shape stands 2 dp down).
- `OpenerFollowsListTest` lets the split arrow's region brighten by up to 0.1 for a frame: the menu's block shrinks back
  into the arrow and its halo on the ground (the designer's 17) lights the arrow's upper half by about 0.07 at +176 ms
  (`split reduced=false: … 0.54, 0.61, 0.50 …`); under reduced motion, with no block, there is no such step.
- The tooltip itself is not inset from the window's edge: the answer names the menus, and B-89 left the tooltip's flush
  placement as not raised.

`PopupInHostTest` «a menu under a host draws…» now expects the menu at x 8 (the clamp moved from 0), the one test that
held the flush placement.

Frames (`/private/tmp/b89-popups/{before,after}/`): `tooltip-{full,rm}-{dark,light}-{hover,keys}.png` and
`tooltip.txt` (before: the plate whole in one frame, gone in one; after: ink 0.69 → 28.5 over +80…+224, and back over
+208…+336 after the mouse's 150 ms); `edge-*.png` and `edges.txt` (before: the menu, the combo list and the split menu at
x 0, the combo list flush on the right; after: 8 from each); `{combo,split}-{full,rm}.png` (before: the line, the arrow
and the arrow block at rest from `pick+16` under a full list; after: open until about +128 and back to rest as the list
shrinks into its source by about +208, or with the 150 ms fade under reduced motion).

Gate on the branch's head: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck
:sample:ktlintCheck --continue` — exit 0, JUnit XML: field-core 440 tests, sample 32, no failure or error; ktlint clean.
`:field-core:compileKotlinWasmJs :field-core:compileKotlinIosSimulatorArm64 :field-core:compileAndroidMain` — exit 0.

Not verified: Android, iOS and the browser were not run (the four targets compile). On Android the tooltip's popup is a
window of its own: there a leaving rich plate keeps its bounds and swallows a press on it for 150 ms instead of passing
it through. A real window: only the test window.
