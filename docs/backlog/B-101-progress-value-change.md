---
id: B-101
title: "A progress runs to its new value over `value.change`; value and indeterminate cross-fade"
status: done
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-101 — A progress runs to its new value over `value.change`; value and indeterminate cross-fade

The designer's **21**: the fill reaches a new value over `motion.value.change` (200 ms, smoothstep); a switch between a value and indeterminate cross-fades over `overlay.fade`. Under reduced motion at once.

- AC: linear and circular, both directions and the cross-fade, frame by frame (kept tests, killed mutants); goldens unchanged at rest.

## Result (2026-11-22)

Seen first, in frames: a throwaway lab (deleted before committing) composed a 320 dp bar and a ring sharing one value
in a `FieldHost` and stepped it every 16 ms through 0.2 → 0.8, → 0.3, a jump to 1 and to 0, a value fed 0.015 a frame,
→ `null`, → 0.4, and `null` interrupted after 64 ms by 0.7; passes dark and light at density 1, dark at density 2,
and dark under reduced motion. Contact sheets, a per-frame pixel diff and every frame's registered prims are under
`/private/tmp/b89-progress2/before/` and `after/` (`lab-log.txt`). Before: every value lands in one frame, fill, arc
and head with it (`before/dark-d1-up-0.8.png`: 1 100 px, then the light's 5 812, then 0); a switch to `null` drops the
fill in one frame while the segment enters whole (`before/dark-d1-to-null.png`).

- **A new value** runs over `motion.value.change` (200 ms, smoothstep) on the bar's fill and head and on the ring's
  arc (`ValueRun` in `FieldProgress.kt`). Each change runs on its own smoothstep from the frame after it is composed,
  and the runs add up: a single jump is the token's tween; a value fed every frame is followed about 120 ms behind
  (`after/lab-log.txt` `feed`: 155 dp drawn for 192 given at +640) instead of being restarted from rest each frame;
  the drawn share is a weighted mean of the values given, so it never passes the newest nor leaves 0..1 — no
  overshoot anywhere, interrupted or not. Rejected (D14): `animateFloatAsState`, whose tween restarts from rest on each
  new target, so a fed bar would crawl up to a second behind; a spring, which the tokens rule out.
- **Value ↔ indeterminate** cross-fades over `motion.overlay.fade` (150 ms, smoothstep): the fill fades out where it
  stands (finishing its run) while the segment fades in from the track's start; back, the fill fades in at its new
  value itself (a value given while the fill is gone does not run from the one it left at) while the segment fades out
  still running — it keeps its phase while it is seen instead of standing at its still place, and pulses only while
  the progress is `null`. A reversal mid-fade turns from where it stands (`after/dark-d1-flip.png`). On the ring the
  value's arc and the turning third cross-fade the same way.
- **The light** fades with its shape (the head's and the segment's emission is their opacity: the light does not read
  `al`); the ring's one source is `0.6 × (value shown + indeterminate)`, so it stands at 0.6 through a cross-fade.
- **Reduced motion**: the value, the fill and the segment are there in the change's frame
  (`after/dark-d1-rm-*.png`: one frame of change, then zeros).
- Both tweens start on the second frame after the change is composed, as the kit's `animate*AsState` tweens do; the
  change's own frame draws the old value, so nothing jumps. The light still follows its source a frame late (host/,
  known).
- **Goldens at rest unchanged**: `FieldProgressTest`'s parity cells read the same pixels (rest composes at the target,
  alpha 1, emission as before); no golden or reference re-recorded. No public signature changed. `pulsePhase` is
  untouched; `FieldPullToRefresh` calls it as before.
- After-frames looked at in every pass (`after/*-up-0.8.png`, `*-down-0.3.png`, `*-jump-*.png`, `*-to-null.png`,
  `*-back-0.4.png`, `*-flip.png`, dark and light, density 1 and 2): the fill and arc glide both ways, the jump to 0
  empties the bar and ring over 200 ms with the arc and fill vanishing at 0.004, the cross-fades show no frame of
  both whole or of neither, and density 2 is the same geometry doubled.

Kept tests (`FieldProgressBehaviourTest`): «a new value is reached over value_change, smoothstep, up and down, on the
bar and the ring» (density 2: the fill from the host's prims, the ring's arc from its accent pixels, frame by frame:
the change's frame still old, no step over 14 % of the way, ten frames between, landing); «a value and indeterminate
cross-fade over overlay_fade, the segment running and the ring's light standing» (opacities shared, each light equal
to its opacity, the fill standing at its value going out and coming at its value coming in, the fading segment's x
never back, the ring's source at 0.6 every frame); «the ring's value arc fades out as indeterminate fades in, never in
one frame» (a pixel of the 60 % arc at 110°, no step over 30 % of its fade); «under reduced motion a new value and a
switch to and from indeterminate are there at once». Two B-89 tests changed with the behaviour: the segment's entry
starts from 0 (so the fading fill is not in its frames), and the 0.005 fill is read after its 200 ms run.

Mutants, each run after committing against its aimed test, the failure read from the JUnit XML, reverted with
`git checkout`, all killed:

| Mutant | Aimed test | Failure |
|---|---|---|
| every change at once (`if (reduced \|\| hidden)` → `if (true)`) | a new value … | «0.2 → 0.8: no jump on the change's frame: [240.0, …]» |
| the fill's fade cut (`valueAlpha = valueOn`) | cross-fade | «frame 1: the ring's light stands … actual 0.0» |
| the segment's fade cut | cross-fade | «frame 3: one opacity shared, 0.968 + 1.0» |
| the segment stops as the value comes (`pulsePhase(progress == null)`) | cross-fade | «frame 1: the segment runs on, 126.0 → 112.0» |
| the ring's light the brighter of the two (`max`) | cross-fade | «frame 3: the ring's light stands … actual 0.581» |
| a value back from indeterminate runs from the old one (`hidden = false`) | cross-fade | «frame 3: the fill comes at its value … actual 179.0» |
| reduced motion ignored by the run (`follow(…, false, …)`) | reduced motion | «the new value on the first frame … actual 60.0» |
| the segment's light at full while it fades (`emission = 1f`) | cross-fade | «frame 3: the segment's light fades … actual 1.0» |
| the ring's value arc cut (`alpha` 1 or 0) | the ring's arc | «frame by frame: 165.0, [165.0 × 11, 35.7]» |
| the ring's arc from the value given, not the run | a new value … | «the ring's arc frame by frame: 242, [904, 904, …]» |

Gate, on the branch's head: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck
:sample:ktlintCheck --continue` — 441 tests in 114 classes (409 in `field-core`, 32 in `sample`), none failed (read
from the JUnit XML), both ktlint checks clean; `FieldProgressTest`'s cells at their known 2, 2, 0, 0, 23, 25, 8, 9, 8,
9 px. `:field-core:compileKotlinWasmJs :field-core:compileKotlinIosSimulatorArm64 :field-core:compileAndroidMain`
compile.

Not verified: the look in the browser, on iOS and on Android (common code, no platform part; compiled for wasm, iOS
simulator and Android); the sample's «Progress and loading» group in a real window (its demo now glides about 120 ms
behind its 3 s run, and «Replay» runs the fill back to 0 over 200 ms instead of cutting to it — read from the lab, not
looked at in the sample); a pulse sent by a fading-out segment is suppressed by its `at` returning nothing, held by no
test.

