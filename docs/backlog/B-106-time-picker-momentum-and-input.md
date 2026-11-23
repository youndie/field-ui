---
id: B-106
title: "The time picker: momentum, a tap on a neighbour value, typed digits"
status: done
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-97]
---

# B-106 — The time picker: momentum, a tap on a neighbour value, typed digits

The designer's **31**: a flung drum rolls with decay and settles on a value without overshoot. **43**: a tap on a neighbour value turns the drum to it; digits typed on the focused drum set its value. The 12-hour format waits for [B-109](B-109-after-mvp.md).

- AC: each with kept tests and killed mutants; the wake waves along the roll as along a drag.

## Result

Looked at first in frames (a throwaway test, deleted: a `FieldHost` in a `FieldTheme` holding the picker at 10:30, as
the sample composes it; 16 ms frames on contact sheets with a per-frame pixel diff and a log of both values, the hours
label's place and the live wakes; dark and light at density 1, dark at density 2, dark under reduced motion), in
`/private/tmp/b89-drum/before/` and `after-1/` (momentum), `after-2/` (tap), `after-3/` (digits). Before: a let-go at
1250 dp/s stood still for a frame and then eased into the nearest value from rest
(`before/fling-up-dark-mo-d1/sheet-0.png` +208 … +416, 18 dp in 200 ms after 20 dp a frame); a tap on «11» and on
«09», a click on «31» and typed digits changed nothing (`before/tap-*`, `before/digits-*`: every diff empty).

**31 — momentum.** A let-go drum rolls on to the value nearest where the decay carries the finger's speed, and comes
to rest on it along the carousel's glide (`carouselGlide`, B-89 F-carousel-02, B-104): a cubic that leaves at the
let-go's speed and slows to a stop on the value, the start's slope held to three times the distance, so it never
passes it. The roll is the drag carried on: it turns the values as it passes them (the app is handed each, as under a
drag) and leaves the medium's wake every 14 dp, at most one a frame, counted on from the drag. **Decided (D14):**

- the reach is Compose's `exponentialDecay()` at its default friction: speed / 4.2 s⁻¹ — 238 dp, four values, for
  1000 dp/s; 1250 dp/s rolls five values on (`after-1/fling-up-dark-mo-d1/sheet-0.png` +128 … +512, 12 → 17);
- the cap is half the drum round — 12 values on the hours, 30 on the minutes — counted from where it was let go:
  further would come nearer the other way;
- the roll takes 1.5 times its distance at the let-go speed, within one to three `field.merge` (200 … 600 ms), the
  carousel's numbers; with no speed it is the old settle on the nearest value (smoothstep, `field.merge`);
- a mouse's let-go settles on the nearest value, as the carousel's (B-61): a fling is a finger's;
- under reduced motion the drum is on the flung-to value in the frame it is let go.

The kept drag tests (B-43, B-89 F-01) now hold still before letting go: they test a drag's turns, and a let-go at
speed now rolls on.

**43 — a tap on a neighbour.** A tap (a press and release within the touch slop, or a mouse's primary click) on the
value above the upper line or below the lower one turns the drum to it as a wheel's notch does: it rolls the step over
`field.merge` and leaves one wake (`after-2/tap-dark-mo-d1/sheet-0.png` +64 … +240). Between the lines nothing turns.
**Decided (D14):** the value tapped is the one whose place is nearest the tap. A drum at rest never shows a value two
places away (its labels stand at 20, 80 and 140 of 160; the next would be at −40 and 200). One caught mid-roll does —
right after a tap on «11» the «09» shows at the drum's top — but a press on a moving drum catches it (B-89 F-01), and,
let go, the drum settles on the value nearest where it stood; it does not turn to the tapped one. The tap does not
take the focus (D18: the ring is the keyboard's).

**43 — typed digits.** **Decided (D14):** on the focused drum a digit sets the value at once; a second within
**1000 ms** makes a two-digit value with it if the drum has one (1, 4 → 14; 2, 3 → 23), else stands alone (2, 4 on the
hours → 4; 9, 1 on the minutes → 1); after a two-digit value the next digit starts over. An arrow, the wheel, a tap or a
drag closes the digits; the keypad's digits count; a digit with Ctrl, Meta or Alt is left to shortcuts. A typed value
stands in one frame, as a value the app sets, with no wake (`after-3/digits-dark-mo-d1/sheet-0.png` +98, +308): typing
is not a scroll, and a roll over as many as 30 values in one settle (1800 dp in 200 ms) is a blur of digits. The drum
draws around the typed value until the app takes it, as around a turn (B-89 F-06). Not done: moving the focus to the
minutes once the hours are typed.

| Answer | Commit | Kept test (`FieldTimePickerBehaviourTest`) | Mutant | Killed by |
|---|---|---|---|---|
| 31 | `019c063` | «a fling reaches as far as the decay carries its speed, at most half the drum round» | the cap `coerceIn(-count / 2, count / 2)` removed | «the hours: at most 12 ==> expected: <-12> but was: <-397>» |
| 31 | `019c063` | «a flung drum rolls on, slowing, waking the medium, and rests on a value without passing it» (a touch, a mouse and reduced motion; 20 dp a frame up the hours) | `release(0f)` for every let-go | «flung, it rolls on two values and more: [702.0, 702.0, 702.0, 703.0, …, 720.0]» |
| 31 | `019c063` | (same) | the glide leaves from rest (`carouselGlide(…, 0f, …)`) | «it leaves at the finger's 20.5 dp a frame: [0.0, 2.0, 4.0, 8.0, …]» |
| 31 | `019c063` | (same) | a wake only under the finger (`&& settling == null`) | «the roll wakes the medium as a drag does: 0 for 17» |
| 31 | `019c063` | (same) | `byMouse = false` | «a mouse's let-go settles on the nearest value: [720.0, 720.0, 739.5, …, 1020.0]» |
| 31 | `019c063` | (same) | the reduced-motion branch of `release` removed | «and is there in the first frame: [702.0, 702.0, 722.0, …]» |
| 43 tap | `c3d81a1`, `3221e70` | «a tap on a neighbour value turns the drum to it, a press on a moving drum only catches it» | `tap` returns at once | «a tap below the lower line turns to the value below ==> expected: <11> but was: <10>» |
| 43 tap | `3221e70` | (same) | a press on a moving drum may tap (`settling == null` dropped) | «the press hands the app only the value it settles on ==> expected: <[10]> but was: <[10, 9, 10]>» |
| 43 tap | `3221e70` | (same) | no touch slop (a drag ending where it began is a tap) | «and hands the app no turn on the way ==> expected: <[]> but was: <[11, 10]>» |
| 43 tap | `c3d81a1` | (same) | the tap's `wake()` removed | «one wake, as a notch ==> expected: <1> but was: <0>» |
| 43 tap | `c3d81a1` | (same) | `step(-by)` | «… expected: <11> but was: <9>» |
| 43 digits | `7b75dfb` | «digits typed on a focused drum set its value, two within a second making one» | no two-digit values | «… makes a two-digit value with it ==> expected: <45> but was: <5>» |
| 43 digits | `7b75dfb` | (same) | the window never closes | «a second after, a digit stands alone ==> expected: <2> but was: <12>» |
| 43 digits | `7b75dfb` | (same) | the digits stay open after a two-digit value | «a third starts over ==> expected: <9> but was: <59>» |
| 43 digits | `7b75dfb` | (same) | Ctrl/Meta/Alt not checked | «a digit with Ctrl is a shortcut, not a value ==> expected: <12> but was: <3>» |
| 43 digits | `7b75dfb` | (same) | the keypad not read | «the keypad's digits as the row's ==> expected: <27> but was: <2>» |
| 43 digits | `7b75dfb` | (same) | a step leaves the digits open | «and closes the digits: 3, not 23 ==> expected: <3> but was: <23>» |
| 43 digits | `ee63dfc` | (same, with 2, 3 and 2, 4 on the hours) | `< count` → `<= count` | «and no 24: the 4 stands alone ==> expected: <4> but was: <24>» (it survived `7b75dfb`'s test) |

Two mutants of the tap survived the first test (`c3d81a1`): a wrong tap made by a drag or by a press on a moving drum
is undone by that drag's own let-go, which settles on the nearest value, so the resting value hid it; the app had been
handed the wrong value meanwhile. The test now reads every value the app is handed (`3221e70`).

**Goldens.** None moved: `FieldTimePickerTest` (rest, mid-scroll and focus against the Selection page, both themes)
passes unchanged. The public API is unchanged (every addition is internal or private); no `updateKotlinAbi`.

After (`after-1/`…`after-3/`): `fling-up-*` — the hours roll on five values from 12 to 17 at density 1 (two at
density 2, where the same pixels are half the dp), slowing to a stop on 17 with the sizes blending and the wakes
going on; `fling-hard-down-*` — the minutes at 3750 dp/s roll fifteen on, to 11; `mouse-fling-*` — the mouse's let-go
rests at once on its value; `slow-release-*` — a slow let-go settles on the nearest; `*-rm-d1` — the flung, tapped and
typed values in one frame. Seen, not changed:

- The roll's first frame holds: the glide's first frame is the animation's time 0, so the drum stands one frame
  (`after-1/fling-up-dark-mo-d1/sheet-0.png` +128, 8 px changed) before leaving at the finger's speed — as the
  carousel's glide does (its kept test allows it).
- A typed value against an app that refuses it rolls back to the app's value over one settle, however many values
  apart (B-89 F-06's roll); a refusing app is not a case the design draws.

Not verified: a real touchscreen's, trackpad's or mouse's velocity (only the test's injection: the test runtime
reports a drag's velocity from its events' times, which run ahead of the clock when moves are injected with the
default 16 ms delay, so the frames' and the tracker's speeds agree only with moves timed to the clock); the browser,
iOS and Android (common code, compiled only); non-Latin keyboard layouts' digit keys (only `Key.Zero`…`Key.Nine` and
the keypad's); a screen reader (the semantics are unchanged).

Gate on `ee63dfc` (this result the only change after it): `LOCAL=1 ./gradlew :field-core:desktopTest
:sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck :field-core:checkKotlinAbi --continue` — 467 tests in
115 classes in `field-core` and 32 in 7 in `sample`, none failed or errored (read from the JUnit XML), the ABI
unchanged; the run's `ktlintDesktopTestSourceSetCheck` reported the deleted look test from a stale state, and a rerun
of both ktlint checks (`--rerun-tasks`) is clean. `:field-core:compileKotlinWasmJs
:field-core:compileKotlinIosSimulatorArm64 :field-core:compileAndroidMain` compile. `make check`'s own checks pass
(`docs_check`, the coverage map, engine goldens, tokens, icons, the references' manifest) but for the backlog index,
stale by this item's status until `backlog.md` is regenerated.

