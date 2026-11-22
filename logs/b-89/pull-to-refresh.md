# B-89 — pull-to-refresh: `pull-to-refresh`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldPullToRefresh`,
2026-11-22.

## How it was looked at

A throwaway test in `sample` (deleted before committing) composed `FieldUiSample(SampleSection.Communication)` in
`runSkikoComposeUiTest` with the clock held, scrolled the page by its semantics action until the «Pull to refresh»
group stood in the window, and wrote every frame 16 ms apart, cropped to the pull's box and 40 dp round it, a contact
sheet and a per-frame log to `/private/tmp/b89-pull-to-refresh/<pass>/`. Each log line carries the pixels changed
from the frame before (more than 6 in a channel), the pull read from the bounds (the caption's top less the box's
top, in dp), how far the page itself scrolled (`box=`), and the arc read from the pixels: the share of the ring at
radius 9 dp that is accent, and the angle of the gap's middle from the top (`arc=86%@gap322`; 0.8 of the turn with
its round caps reads 86 %, the whole ring 100 %).

- **passes**: `dark-mo-d1`, `light-mo-d1`, `dark-rm-d1` (reduced motion by the header's switch), `dark-mo-d2`,
  `light-rm-d2`; the window 1280 × 1000 dp at either density.
- **per pass**: at rest (`rest`); a pull of 80 px let go under the threshold, by finger and by mouse (`short-touch`,
  `short-mouse`); a pull of 160 px past it, held 400 ms, let go (`long-touch`, `long-mouse`); the refresh running
  and its end after the sample's 2 s (`refresh-run`); a second pull during the refresh, by finger and by mouse
  (`second-touch`, `second-mouse`); the list scrolled 36 dp down by a finger, then pulled by finger and by mouse
  (`scrolled-touch`, `scrolled-mouse`); a wheel scroll up at the list's top (`wheel`); a short pull let go and
  grabbed again while it goes back, by finger and by mouse (`regrab-short`, `regrab-mouse`, `dark-mo-d1` only).
  `regrab-touch` in each pass started from the state `second-touch` left (F-pull-to-refresh-01) and is not evidence.

What was right and stays: the content following at half the travel with the arc growing in the gap's middle, coming
in from the box's top edge, full at 56 dp; let go short of it, the content going back over `field.merge` and the arc
shrinking with it; let go past it, the content settling to 48 and the arc turning at 0.8 once a pulse period, both
themes; under reduced motion the content moving at once and the arc standing still at 0.8 from the top; by mouse the
same as by finger; at density 2 everything exactly twice (the arc 36 px, the hold 96 px, `dark-mo-d2/long-touch/t1680.png`),
no unit error. A pull during a refresh takes nothing, and the finger's travel scrolls the page instead
(`second-touch`, `box=142`), which is what the component says it does.

## Findings

### F-pull-to-refresh-01 — a finger's pull during a refresh leaves the content 48 dp down for good (local)

The refresh ends and the caption says «Pull down to refresh», but the content stays 48 dp down with the arc standing
at 0.86 of a turn, still, until the next pull (`dark-mo-d1/second-touch/t3360.png` … `t5648.png`, `pull=48.0` for
2.3 s after the end; the same in every pass, `light-rm-d2/second-touch.diff.txt` included). The nested-scroll path
sets `dragging` on every downward scroll the list leaves, refreshing or not, and only `release()` clears it, which
the fling skips while refreshing; with `dragging` stuck, the end of the refresh does not settle the content. The
same flag sticks when a finger pulls and pushes back to exactly 0 before letting go. B-24: «until refreshing is
false, when it goes back up over field.merge».

### F-pull-to-refresh-02 — a mouse drag pulls and refreshes a list that is not at its top (local)

With the list scrolled 36 dp down, a mouse drag of 120 px moves the whole list down 60 dp, the arc appears over its
middle row and the release refreshes (`dark-mo-d1/scrolled-mouse/t1392.png`; the log: the caption from −36 to +24,
then held at +12, i.e. 48 down, and back). A finger in the same place scrolls the list back to its top first and
pulls only what is left (`scrolled-touch`). The mouse path is a `draggable` on the box that pulls whatever the
content's scroll position; `cmp-ui-component` §4: whether the content is at its top is read from the scrolls passing
through the connection.

### F-pull-to-refresh-03 — grabbed while it goes back, the content slides away from under the finger (local)

A short pull let go and grabbed again 64 ms later at 35 dp: while the finger moves down, the content keeps going up,
35 → 31 → 22 → 12 → 4 → 0 over 128 ms, and the pull starts over from 0 (`dark-mo-d1/regrab-short.diff.txt` t+912 …
t+1056, `regrab-short.png`; by mouse the same from 43, `regrab-mouse`). `settle()` launches an animation that is
never cancelled, so it overwrites what the finger does until it ends. A pull takes what it grabs.

### F-pull-to-refresh-04 — at the refresh's end the arc turns back to the top in one frame (local)

When `refreshing` turns false the spin stops and its angle drops to 0: the gap jumps from wherever the spin stood to
the top in a frame (`dark-mo-d1/refresh-run/t1408.png` → `t1424.png`: 207° → 334°, i.e. 127°; any angle up to a turn
depending on when the refresh ends), and the sweep grows from 0.8 to 48 / 56 = 0.86 at the same time
(`arc=86%` → `92%`). Every motion pass; under reduced motion the angle is 0 throughout and only the sweep's frame shows
(`dark-rm-d1/refresh-run.diff.txt` t+1408). The design draws «Отпущено» with the arc at 0.8 and says nothing of the
way back (D14): the arc stops where it stands and shrinks with the content.

### F-pull-to-refresh-05 — let go past the threshold, the full ring loses a fifth in one frame (local)

Armed, the ring is whole (`arc=100%`); the frame after the release it is 0.8 of a turn (`86%@gap322`), while the
content takes `field.merge` to go from the pull to 48 (`dark-mo-d1/long-touch/t1696.png` → `t1712.png`, the same in
`light-mo-d1` and `dark-mo-d2`). The sweep can follow the content down to 48 instead (D14).

### F-pull-to-refresh-06 — the KDoc says a trackpad's scroll pulls; it does not (local, documentation)

A wheel scroll up at the list's top scrolls the page and pulls nothing (`dark-mo-d1/wheel/t0640.png`: `pull=0.0`,
`box=30`), as it must: a wheel or a trackpad's scroll has no letting go (`cmp-ui-component` §4). The KDoc promises «by
a finger, a mouse or a trackpad's scroll».

### Found while fixing

The three below were found after the report above was committed, from the same frames read again and from the kept
tests written for the fixes.

### F-pull-to-refresh-07 — reduced motion switched on later still eases a finger's release (local)

With reduced motion turned on by the sample's header after the page appeared, a mouse's release puts the content back
at once (`dark-rm-d1/short-mouse.diff.txt` t+848: `pull=0.0`) but a finger's still eases it back over `field.merge`
(`dark-rm-d1/short-touch.diff.txt` t+832 … t+1024: 31 → 30 → 29 → 27 … dp; the same in `light-rm-d2`; the refresh's
end eases by finger too, `dark-rm-d1/long-touch`). The nested-scroll connection is remembered once and keeps the
closures of the first composition, with its `reduced` (and its density). D6: reduced motion is a property of the
theme, and it changes while the component lives.

### F-pull-to-refresh-08 — an `onRefresh` that never reports the refresh holds the content down for good (local)

Let go past the threshold, the content comes down to 48 and waits for `refreshing` to go from true to false. An
`onRefresh` that refreshes at once, or declines, never turns it true, and the content stays 48 dp down with the arc
until the next pull. Found by the regrab test (a mouse's second pull past 56 with `refreshing` held false) and held by
its own test; the sample's demo reports its refresh and never shows it. `cmp-ui-component` §9: what a consumer does.

### F-pull-to-refresh-09 — a list wheeled back to its top keeps what the last notch left as a pull (local)

A `LazyColumn` in the pull, scrolled down by a finger and back up by the wheel: the last notch's remainder past the top
reaches the connection as a user's scroll, becomes a 10 dp pull, and nothing ever lets it go (no fling, no release):
the content stays 10 dp down with the arc showing. Seen in the kept test of F-02 (`the wheel does not pull`, 10.0
against 0); the sample's own list is too short to show it, and a wheel at a list's top already reaches only the page
(`wheel`), so only the overshoot pulls. Same rule as F-06: a wheel has no letting go.

Nothing reported to shared code: every cause above is in `FieldPullToRefresh.kt`.

## Fixes

All in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldPullToRefresh.kt`, held in
`FieldPullToRefreshBehaviourTest`. After-frames from the same throwaway test, on the fixed component, in
`/private/tmp/b89-pull-to-refresh/after/<pass>/`; the before-frames in `/private/tmp/b89-pull-to-refresh/<pass>/`
(recorded again from the component as it stood at `dbd96e5`, after a first after-run had written over them). No golden
or reference moved: `FieldPullToRefreshTest` draws `PullLayout` with the page's numbers, which this does not change,
and the public API is the same.

### F-pull-to-refresh-01 — the fling lets a drag go whatever began it (`70bfbbf`)

`onPreFling` releases whenever the gesture was a drag, not only when it pulled something outside a refresh, so the
mark is cleared and the end of the refresh brings the content back.

- Test `a finger's pull during a refresh lets the content back when the refresh ends`: a list pulled past the
  threshold, pulled again by a finger while it refreshes, the refresh ended: the content at 0.
- Mutant: the `dragging ||` dropped — killed (`the refresh is over: … actual <48.0>`).
- After: `after/<pass>/second-touch.diff.txt` ends `pull=0.0` in all five passes (before: `pull=48.0` to the end).

### F-pull-to-refresh-07 — reduced motion and the density read through state (`827eb0b`)

`reduced` and `density` are `rememberUpdatedState`, so the connection's closures see the theme as it is now.

- Test `reduced motion switched on after it appeared lets a finger's pull go back at once`.
- Mutant: `reduced` read directly again — killed (`no easing … actual <30.0>`).
- After: `after/dark-rm-d1/short-touch.diff.txt` t+832 `pull=0.0` the frame after the release (before 31 → 30 → 29 …);
  the same in `light-rm-d2`.

### F-pull-to-refresh-03 — a press holds the content where it stands (`6bf9dad`, `cce6b42`)

One animation at a time (`going`), cancelled by a pointer put down on the box (at the `Initial` pass, so before the
slop) and by any pull; lifted without a pull, the content goes on where it was going.

- Test `put down on the content going back holds it, and the pull takes it from there` (finger, finger on a list,
  mouse), and `a refresh that starts or ends on the way takes the content from where it stands` (a refresh started by
  the app on the way back turns the content down to 48 without going up first; a finger held through the refresh's
  end and pulling takes the content where it is).
- Mutants: no cancel on the press — killed (`27.0 to 24.0 in [24.0, 16.0, 9.0, 3.0, 0.0, …]`); no going on after a
  lifted press — killed (`a tap while it goes back lets it go on … actual <29.0>`); no cancel in a pull — killed after
  `cce6b42` (`[45.0, 36.0, 25.0, 14.0, 5.0, 0.0, 3.0, …]`); no cancel of the previous animation in `settle` —
  **survived**, and is equivalent on this clock: the newer animation is launched later, so it writes last in every
  frame and ends last.
- After: `after/dark-mo-d1/regrab-short.diff.txt` t+912 … t+1056 holds at 35 dp under the finger, then follows it
  (before: 35 → 0 under it), `regrab-short.png`; `regrab-mouse` the same.

### F-pull-to-refresh-02, -06 — a mouse pulls only a content at its top; the KDoc (`6301c13`, `e74283b`)

`atTop` is read from the scrolls passing through the connection (`consumed.y < 0` leaves the top, `available.y > 0`
is at it); the mouse's drag pulls only there or once already pulled. The KDoc no longer promises a trackpad's pull and
says what it cannot see (keys and code).

- Test `a mouse's drag pulls a list at its top, not a list scrolled down`: at the top a mouse's drag refreshes (the
  control); scrolled down by a finger, a drag moves neither the content nor the list and refreshes nothing; wheeled back
  to the top, a drag refreshes again.
- Mutants: the drag ignoring `atTop` — killed (`no pull … actual <80.0>`); `consumed.y < 0` not leaving the top —
  killed (the same); `available.y > 0` not returning to it — killed after `e74283b` (`at its top again, the drag
  pulls`).
- After: `after/<pass>/scrolled-mouse.diff.txt` stays `pull=-36.0` throughout, all five passes (before: −36 → +24,
  refreshed); `scrolled-touch` unchanged.

### F-pull-to-refresh-09 — a nested scroll pulls only while a pointer is down (`30b2e5a`)

`pressed` is set by the same `Initial`-pass gesture; a wheel's scroll, with no pointer down, never becomes a pull.

- Test: the F-02 test's `the wheel does not pull`.
- Mutant: `|| !pressed` dropped — killed (`the wheel does not pull … actual <10.0>`).
- After: `after/<pass>/wheel.diff.txt` `pull=0.0` throughout (the page scrolls, as before).

### F-pull-to-refresh-04, -05 — the arc keeps on across the refresh's edges (`3be15fa`, `6b262f0`)

Decided here (D14): refreshing, the sweep is `0.8 + 0.2 × (pull − 48) / (56 − 48)` clamped, so the whole ring closes to
0.8 as the content comes down to 48; when the refresh ends, the arc stops at the angle the spin left it and its sweep is
`min(0.8, pull / 56)` until the content is back at its top (or a new pull takes it), so it shrinks from 0.8 with the
content. Under reduced motion the spin never turns, so the angle stays at the top as before.

- Test `the arc keeps on across the refresh's start and end`, read from the pixels: the accent's share of the ring at
  radius 9 and where the arc starts, every frame from the armed ring through the release and from half a turn into the
  spin through the end: in a frame where the content moves under 1 dp the share moves at most 0.04, and the arc's start
  turns at most 20°.
- Mutants: the sweep at 0.8 at once on refreshing — killed (`from 1.0 to 0.8666667 in a frame at 71.0 to 71.0 dp`); the
  angle back to the top when the spin stops — killed (`the arc's start turned 174° in a frame`); the sweep not capped
  after the refresh — killed (`from 0.8666667 to 0.925 in a frame at 48.0 to 48.0 dp`).
- After: release, `after/dark-mo-d1/long-touch.diff.txt` t+1696 … the ring stays whole while the content comes down
  71 → 60 … and closes to 0.86 at 48 (before: 100 % → 86 % in one frame); the end, `after/dark-mo-d1/refresh-run`
  t+1392 … t+1520: the gap at 192°, 196°, 196°, then the arc shrinking 86 → 81 → 71 → 64 → 53 % in place
  (`t1488.png`; before: 207° → 334° in one frame); the same in `light-mo-d1` and `dark-mo-d2`.

### F-pull-to-refresh-08 — a refresh never reported lets the content back (`e6b62be`)

Let go past the threshold, the content comes down to 48; two frames after it gets there, unless `refreshing` has
turned true (or a finger has it), it goes back. An app that turns `refreshing` true later than that sees the content
come down again from wherever it stands (the effect on `refreshing` already did that).

- Test `an app that never reports the refresh gets its content back`, by finger and by mouse.
- Mutant: the way back dropped — killed (`mouse false: back … actual <48.0>`).

`da04a1b` wraps the new tests for ktlint.

## Gate

`LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue`
on the Mac, read from the JUnit XML: `field-core` 269 tests, 0 failures, 0 errors (94 classes); `sample` 16 tests, 0
failures. ktlint failed on the new tests' wrapping only; after `ktlintFormat` (`da04a1b`) both ktlint checks and the
pull's tests are green. The public API did not change, so `updateKotlinAbi` was not run.

## Not verified

- wasm and iOS were not run. The fixes are common code; the `Initial`-pass press and the nested-scroll sources are
  what the desktop JVM dispatches, and a browser's or a phone's trackpad and wheel were not tried (B-57).
- A trackpad was not driven: on desktop it arrives as wheel events, which the tests drive.
- The kit decides (D14) three things here that a phone may change (B-57): the ring closing over the content's way
  down to 48, the arc stopping where the spin left it, and an unreported refresh letting go two frames after the
  content arrives at 48.
- The medium's wake and pulse were not read from the frames; the existing test counts them and still passes.
