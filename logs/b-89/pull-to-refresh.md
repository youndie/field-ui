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

Nothing reported to shared code: every cause above is in `FieldPullToRefresh.kt`.
