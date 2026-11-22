---
id: B-104
title: "One Tab stop for the date grid and the carousel; the day grid cross-fades on a month change; the carousel's glide without overshoot"
status: done
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-104 — One Tab stop for the date grid and the carousel; the day grid cross-fades on a month change; the carousel's glide without overshoot

The designer's **33**: one Tab stop for the date picker's grid and for the carousel, the arrows inside (roving focus). **24**: on a month change the day grid cross-fades over `overlay.fade`; the header and the weekdays stand. **7**: the carousel's glide lands without overshoot (check it, fix if not).

- AC: each with kept tests and killed mutants; Tab reaches OK in the date picker in a fixed number of presses whatever the month.

## Result

Looked at first in frames (a throwaway test, deleted: a `FieldHost` in a `FieldTheme`, breathing off, a focusable
place before a `FieldDatePicker` — the 24th selected in November, December with nothing selected in it, February 2027
with its first three days unavailable — and before and after a `FieldCarousel` of six clickable items 720 wide; 16 ms
frames, contact sheets, a per-frame pixel diff, the focused node per key; dark and light), in
`/private/tmp/b89-grid/before/` and `…/after/`. Before: Tab took 34, 35 and 29 presses from before the picker to OK
(every day a stop, `before/dp-Dark-*.txt`); the month turned in one frame (`before/dp-Dark-month-next.png` +16,
9 280 px, then 0); the carousel took a Tab per item, Tab past its end wrapped onto an item past its edge, and Right and
Left did nothing (`before/ca-keys.png`, `ca-keys.txt`); 45 let-gos by a real touch (2 to 60 dp a frame, 4 to 14
frames, both ways) all came to rest on their item from one side (`before/ca-glide.txt`).

**33 — one Tab stop, the arrows inside.** The date picker's grid (`FieldDatePicker.kt`) lets only its stop and the
day that holds the focus take the focus: the stop is the day last focused or picked in the month shown, else the
selected day, else today, else the first available day. Tab from before the picker reaches OK in five presses
(previous month, next month, the stop, Cancel, OK) whatever the month; Shift+Tab comes back to the day the arrows left.
The carousel (`FieldCarousel.kt`) lets only the item holding the focus, else the one an arrow sends it to, else the
item at the start take it; Right and Left move the focus an item at a time and bring it to the start (at either end
the key is the page's). The Tab stop and the focused item stay composed wherever they stand; the one item past each
edge stays for the reader. Every day and every composed item is still a button with its label for a reader.
**Decided (D14):** a month with no available day has no stop, so Tab passes it in four; Home, End, Page Up and Page
Down are not bound; Right is the next item in a right-to-left layout too.

**24 — the month's grid cross-fades.** Each month shown keeps its own grid while it fades over `overlay.fade` (150 ms,
smoothstep) as one layer; the leaving one takes no pointer and is out of the semantics; a month come back before its
grid has gone fades in again from where it is; at once under reduced motion. The header (title, headline, accent line)
and the weekdays stand, pixel for pixel. **Decided (D14):** the month's title switches at once (the answer names the
grid only); the fading days' light is scaled with the grid, since it falls on the picker's block outside the layer.

**7 — the glide.** Checked, not changed: the glide's cubic holds its start's slope to three times the distance, so it
never passes its item; the frames bear it out (above).

| Answer | Commit | Kept test | Mutant | Killed by |
|---|---|---|---|---|
| 33 carousel | `1ec5119` | `FieldCarouselMotionTest` «the row is one Tab stop and the arrows move the focus inside it» | `canFocus = tabStop` → `true` | «and the next Tab leaves it ==> expected: <after> but was: <Item 1>» |
| 33 carousel | `1ec5119` | «the arrows reach the items past either edge of the row» | `Key.DirectionRight -> onArrow(1)` → `false` | «expected: <Item 2> but was: <Item 0>» |
| 33 date grid | `64fbc4e` | `FieldDatePickerBehaviourTest` «the grid is one Tab stop, so Tab reaches OK in five presses whatever the month» (six months, Tab and Shift+Tab, every day a button) | `canFocus = (current && date == stop) \|\| date == focusedDay` → `true` | «expected: <[Previous month, Next month, 24, Cancel, OK]> but was: <[Previous month, Next month, 1, 2, 3]>» |
| 33 date grid | `64fbc4e` | «the grid's Tab stop is the day the keys left it on» | the `roving` line of the stop dropped | «Shift+Tab comes back to the day the keys left ==> expected: <26> but was: <24>» |
| 24 | `64fbc4e` | `FieldDatePickerMotionTest` «on a month change the day grid cross-fades, the header and the weekdays stand» (and reduced motion at once) | `if (!reduced && from != target)` → `if (false && …)` | «the grid steps by 42 of 42 in a frame: [42, 0, 0, …]» |
| 7 | `4a6e6ee` | `FieldCarouselMotionTest` «a let-go row lands on its item without passing it» (33 let-gos), and two fast, near cases in «a glide leaves at the let-go's speed …» | the slope's hold `coerceIn(-3 * abs(d), 3 * abs(d))` dropped | both: «drag -16.0 × 14: Item 1 passes the start and comes back: [2.0, -1.0, -3.0, -4.0 …]»; «0.9 → 1.0 at 6.0: no overshoot» |

Older tests that reached a day or an item by Tab or by asking a day for the focus now reach it as a keyboard user
does: the arrow tests of B-89 select the day they start from, the carousel's Tab tests are the arrows'. The
`FieldDatePicker_Single_*` parity state asked the 11th for the focus, which is no longer a stop; it now takes the ring
from the selected 24th by Up, Up, Right — the same state, its pixels unchanged (97, 95, 6, 6); no golden or tolerance
changed.

After (`after/`): `dp-*-month-next.png` — November fades out and December in over +48…+176 in both themes, the 24th's
block and light with it, the header and the weekdays still; `dp-*.txt` — Tab to OK in 5 in all three months;
`ca-keys.png` — Tab enters on the item at the start and leaves on the next press, Right, Right, Left bring items 1, 2,
1 to the start with the ring; `ca-glide.txt` — no let-go passes its item.

Seen, not changed:

- The month's title switches in the frame after the click and the grid starts to fade two frames later (the
  composition, then the tween's first frame), as every fade of the kit.
- A day focused when the month is turned by the header's arrow with the mouse (no keyboard on the arrow) leaves with
  its grid, and the focus with it; by the keys the focus is on the arrow, and nothing is lost.

Gate on `4a6e6ee`: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck
:sample:ktlintCheck :field-core:checkKotlinAbi --continue` — 459 tests in 114 classes in `field-core` and 32 in 7 in
`sample`, none failed (read from the JUnit XML), both ktlint checks clean, the ABI unchanged (no public signature
changed); `:field-core:compileKotlinWasmJs :field-core:compileKotlinIosSimulatorArm64 :field-core:compileAndroidMain`
compile.

Not verified: the browser, iOS and Android (common code; compiled only); a screen reader walking the grid and the
row (the semantics tree only); a real keyboard in a window; right to left.
