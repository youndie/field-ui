# B-89 — slider: `slider` (and the range slider)

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldSlider` and
`FieldRangeSlider`, as the sample composes them (the Selection section's «Sliders» group, the Settings screens' «Text
size»), 2026-11-22.

## How it was looked at

A throwaway test in `:sample` (deleted before committing) composed `FieldUiSample(SampleSection.Selection, mode)` in
`runSkikoComposeUiTest` with the clock held, and wrote contact sheets of frames 16 ms apart, each frame over its
per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before, drawn in orange below it), to
`/private/tmp/b89-slider/before/`:

- **passes**: dark and light with motion at density 1 (`dark-mo-d1`, `light-mo-d1`), dark with motion at density 2
  (`dark-mo-d2`), reduced motion dark at 1 and light at 2 (`dark-rm-d1`, `light-rm-d2`), reduced motion switched on
  from the header's own switch;
- **per pass**: the two sliders at rest for 1.2 s (`rest-*`); a touch press on the track held 96 ms and released
  (`tap-*`); a slow touch drag from the knob, 4 dp a frame right and 8 dp a frame back (`drag-slow-*`); a fast drag of
  40–80 dp a frame past both ends and back (`drag-fast-*`); the range's right knob dragged into the left one and on,
  then a press where the two met dragged right, then left (`range-*`); at density 1 the mouse — hover, a click on the
  track, a drag, leaving (`mouse-*`) — and the keyboard on the slider and on the range's right knob (arrows, Page Up
  and Down, Home, End; `keys-*`);
- **set by the app** (`byapp-<pass>`, single frames under `before/frames/byapp-*`): a `FieldHost` in a `FieldTheme` on the
  ground as the sample composes it, the values jumped from code, a stepped slider (`steps = 4`) set and then dragged,
  NaN, 2, −1 and +∞ on a 0..1 slider, an empty range `1f..1f`, a slider and a range disabled and enabled again, and
  sliders 40, 8 and 0 dp wide;
- **right to left** (`rtl-dark-mo-d1`, `rtl-light-mo-d2`): the same in a `LayoutDirection.Rtl`, a drag right and a tap
  at the left end;
- the Settings screen's slider in the Screens section, a drag (`screens-*`);
- a probe in `field-core` reading the knob's primitive per frame (its place and size, the grab, the catch-up at the
  slop), the range's values after a drag from knobs that met, and the right-to-left values.

What was right and stays: the value changing on release or past the slop and not on press (B-66), by touch and by
mouse; the line changing only at the knob's side, never its ends or the whole width (B-81; per-frame diffs of every
drag under reduced motion change only round the knob); the grab — knob 14 → 18, halo 30 → 40 over 120 ms, the light
reaching 50 % further — and its letting go; the wake every 14 dp along a drag and the release wave at the knob; a drag
past the ends holding the knob at the end; the keyboard's steps (1 %, 10 %, Home, End) and its ring only on keyboard
focus; the range's knobs not passing each other; the disabled slider (grey line and knob, no halo, no light); NaN, ±∞,
out-of-range values and an empty range at the start or the end (B-60); reduced motion (the grab in one frame, no
waves); the light theme; every look at density 2 the same as at 1; the Settings screen's slider.

## Findings

### F-slider-01 — knobs that meet cannot be parted toward the upper end (local)

A press grabs the nearer knob; where the two stand at one place, `minBy` takes the first, the lower one, which may not
pass the upper one. A press where the two met dragged right did nothing for its whole length
(`range-dark-mo-d1.png` M1 … M9: the knob grows and stays at 0.3, values after `0.3..0.3`; the same in every pass), a
tap to their right did nothing either, and only a drag left parted them (N1 … N9). At the ends it locks: a range set or
dragged to `0..0` can never be opened by the pointer again (probe: a drag right from `0.0..0.0` leaves `0.0..0.0`). The
design's range has two knobs and «Захват правой»; it never shows them meeting. **Decided** (D14): where the knobs stand
at one place, the press takes the knob on its side — the upper one to the right, the lower one to the left — and a
press exactly on them takes the side its drag goes to. No new number.

### F-slider-02 — right to left, the knob runs against the finger (local)

The slider is drawn mirrored under `LayoutDirection.Rtl` (its offsets follow the layout direction) but reads the
pointer from the left: a drag right from the knob at 0.5 sent it left, to 0.73 (`rtl-dark-mo-d1.png` right2 …
right14), a tap at the left end sent it to the right end (tapL+16, value 0.09), and the right arrow moved it left
(probe: 0.10 → 0.11, the knob from x 370 to 367). The release wave starts at the knob's mirror image (the wake follows the finger and was right). **Decided**: right to
left the start is at the right, as the drawing already has it; the pointer, the waves and the arrow keys follow it
(Left and Right swap, as Material's slider does; Up and Down, Home and End do not).

### F-slider-03 — narrower than its 48 dp target, the knob shrinks and leaves its place (local)

Each knob stands in a box of the 48 dp target that yields to the slider's width: at 40 dp the knob and its halo stand
4 dp left of the value (probe: the knob's centre at 116 for 120), at 8 dp they are squeezed into pills 8 dp wide and
20 dp off (`before/frames/byapp-dark-mo-d1/00-rest.png` last row; enlarged `/private/tmp/b89-slider/crops/narrow-d1-x4.png`),
at 0 dp there is no knob at all, only its light. components.json gives the knob and the halo as the slider's («ручка Ø
14, при захвате Ø 18», «ореол Ø 30»), not the consumer's. **Decided**: the knob's box keeps the target and overflows a
narrower slider, centred on the value, as the knob already overflows the line's ends by its halo.

### F-slider-06 — a tap's release wave starts where the knob was (local; found while fixing F-slider-02)

The release wave is sent from the grabbed knob's place in the values the slider was last composed with; a tap's value
reaches them only at the next composition, after the release. A tap from 0.6 to 0.2 sent the knob to 0.2 and the
release from 0.6 (test: the wave at x 220 for the knob at 100): in `tap-dark-mo-d1.png` up+48 … up+112 the release's
ripples run along the line from the old place and through the range's knob below it, while the new knob only shrinks.
The prototype's `onUp` waves at `g.X + s.val * g.PW`, the new value. A drag's last move has the same lag, by one move.
**Decided**: the release starts where the gesture sent the knob, stopped at a range's other knob.

### F-slider-04 — at the slop the knob jumps to the finger (reported: owner's call, B-66)

The value moves once the drag passes the horizontal slop (18 dp here) and then goes to the finger: the knob stands
still while the finger moves 16 dp away from it and then jumps 18 dp in one frame (probe, a drag of 2 dp a frame from
the knob's centre: x 190 for 8 frames, then 208; the same by the mouse; `drag-slow-dark-mo-d1.png` r1 … r5), on every
drag. The prototype moved the knob on the press and never jumped; the jump is the price of B-66's rule, and either way
of paying less changes what the owner set — the knob trailing the finger by the slop for the whole drag (Compose's
`draggable` counts from the slop's end), or a catch-up tween of the knob behind its value. Left as it is.

### F-slider-05 — a stepped slider marks no stops (reported: a look the design does not draw)

With `steps`, the knob snaps from stop to stop — 64 dp on a 320 dp slider with `steps = 4`
(`before/frames/byapp-dark-mo-d1/30-sd1.png` … `41-sd23.png`) — and nothing on the line shows where the stops are. The design
has no stepped slider; Material draws tick marks. Whether the kit draws them, and how they meet the medium, is the
owner's.

### Seen and already known

- The light one frame behind the knob: every frame of a drag draws the glow where the knob was a frame before
  (`drag-fast-dark-mo-d1.png` m1 … m8, the orange blob behind the knob), and a tap's jump leaves the light at the old
  place for a frame (`tap-dark-mo-d1.png` up+16). The same cause as the known lag behind a source that switches.
- A value set by the app is a one-frame cut (`byapp-*` v.9, r, st), and so is the keyboard's step, Home and End
  (`keys-dark-mo-d1.png`): the same owner's call; the keyboard sends no wave either, as the prototype has none.

## Fixes

Each fix is in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSlider.kt`, held by a test in
`FieldSliderBehaviourTest` (`field-core/src/desktopTest/.../components/`) that drives the real gesture
(`performTouchInput`, `performKeyInput`) and reads the values, the knob's and the halo's primitives and the medium's
waves. Each test was run red against the code before its fix (F-slider-01: the upper value 0.3 for 0.6; F-slider-03:
the knob's centre 106 for 110 at 40 dp; F-slider-02: 0.7 for 0.3 after a drag right; F-slider-06: the release at 220
for 100), and each mutant was run after its commit, read from the JUnit XML, and reverted.

| Finding | Commit | Kept test | Mutant (after the commit) | Killed |
|---|---|---|---|---|
| F-slider-01 | `2a04309` | `knobs that met are parted to either side, by a drag and by a tap (B-89)` | `val met = … <= 0f` → `val met = false` | yes: «Expected <0.6> … actual <0.3>» |
| | | | the drag's side `if (!sided && …)` → `if (false)` | yes: «Expected <0.6> … actual <0.3>» |
| F-slider-03 | `ae1b495` | `narrower than its target, the knob keeps its size and its place (B-89)` | `wrapContentWidth(…, unbounded = true)` → `unbounded = false` | yes: «width 40: the knob's centre. Expected <110.0> … actual <106.0>» |
| F-slider-02 | `9e0d237` | `right to left, the knob follows the finger and the arrows (B-89)` | `along(x) = if (rtl) w - x else x` → `= x` | yes: «a drag right moves toward the start. Expected <0.3> … actual <0.7>» |
| | | | `DirectionRight -> if (rtl) f - step else f + step` → `f + step` | yes: «the right arrow … Expected <0.89> … actual <0.90999997>» |
| F-slider-06 | `92db028`, `dde1bb0` | `a tap's release starts where the knob lands, not where it was (B-89)` | `knobAt` from `current[k]` instead of `landed` | yes: «range false: … Expected <100.0> … actual <220.0>» |
| | | | the range's stop `k == 0 -> f.coerceAtMost(current[1])` → `f` | yes: «the release at the other knob. Expected <220.0> … actual <340.0>» |

No golden moved: `FieldSliderTest` (every state against the Selection page's references, both themes) passes unchanged.
The public API is unchanged (no `updateKotlinAbi`).

**After-frames**, looked at, beside the before-frames, in `/private/tmp/b89-slider/after/`:

- F-slider-01: `after/range-dark-mo-d1.png` M1 … M9 — pressed where the knobs met, the drag right takes the upper knob
  out of the pair and on to 0.8; N1 … N9 then take the lower one left; values after `0.0..0.8` (before: `0.0..0.3`, M
  stuck). The same in every pass (`after/range-*`).
- F-slider-02: `after/rtl-dark-mo-d1.png` — the knob goes right with the finger (right2 … right14, 0.50 → 0.27), and a
  tap at the left end puts it there (tapL+16, 0.91), the release ring round it at tapL+48; `after/rtl-light-mo-d2.png`
  the same at density 2.
- F-slider-03: `crops/after-narrow-d1-x4.png` and `crops/after-narrow-d2.png` — at 40, 8 and 0 dp the knob is a
  round 14 in a halo of 30, centred on its value, at either density.
- F-slider-06: `after/tap-dark-mo-d1.png` up+48 … up+112 — the release's ring spreads from the new knob at 0.2; the
  line right of the old place and the range below stay quiet.
- Unchanged, per-frame diff counts identical before and after: every rest, slow and fast drag, keyboard and Settings
  screen sheet, and every tap and mouse sheet under reduced motion (no waves there). The tap and mouse sheets with
  motion changed only by the release wave's place.

## Not verified

- The browser, iOS and Android: not run; the changes are common code with no platform part.
- A real mouse, touchscreen or keyboard: only the test's injection. The mouse's slop came out the same 18 dp as the
  touch's in the test runtime; a real mouse's was not measured.
- A screen reader: the semantics (`progressBarRangeInfo`, `setProgress`) are unchanged and were not walked here.
- Right to left in the sample: the sample has no right-to-left mode; it was composed only in the scratch test.
- The light's lag and the jump at the slop were not changed (reported above).

## Gate

On `7c616ea` with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest
:field-core:ktlintCheck :sample:ktlintCheck --continue` exited 0 — 349 tests in `field-core`'s JUnit XML and 16 in the
sample's, none failed or errored; both ktlint checks clean. No public API changed; `updateKotlinAbi` was not run.
