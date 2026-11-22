# B-89 — progress: `progress`, `loading-indicator`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldLinearProgress`,
`FieldCircularProgress` and `FieldLoadingIndicator` (`FieldProgress.kt`), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets, a
per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before, with the changed box) and, in
the lab, every frame's registered prims and every impulse sent into the medium, to `/private/tmp/b89-progress/before/`
(logs `lab-log.txt`, `sample-log-d1.txt`, `sample-log-d2.txt`; enlarged crops under `crops/`):

- **the sample as it is**: `FieldUiSample(SampleSection.Communication)` in a 1024 × 768 dp window, cropped round the
  «Progress and loading» group (the looping determinate bar, the indeterminate bar, both rings and the loading dot),
  dark and light at density 1, dark at density 2: 2.7 s at rest every 16 ms (`sample-<mode>-d<n>-rest.png`, every
  third frame), the header's «Reduced motion» switched on and off (`…-rm-on.png`, `…-rm-off.png`), the theme switched
  (`…-theme.png`);
- **a lab the sample does not have**: a `FieldHost` in a `FieldTheme` as the sample composes them, a 320 dp
  determinate bar and ring sharing one value, an indeterminate bar and ring that can be switched to a value, and a
  loading dot that can be removed. Every step captured at 16 ms: the indeterminate starting from 0.6 (`start`) and
  running 2.7 s, more than two periods (`rest-a`, `rest-wrap` round the wrap at 1.2 s), stopping into 0.3 (`stop`); the
  determinate fed 0 → 1 a frame at a time (`feed`) and jumped to 0.2, 0.8, back to 0.3, 1, 0, 0.003, 0.01, 0.02, NaN
  and 0.6 (`to-…`, `back-0.3`); the dot removed and brought back (`dot-off`, `dot-on`); the theme switched while
  running (`theme`); reduced motion on, held 1.3 s, and off (`rm-on`, `rm-still`, `rm-off`). Passes `dark-d1`,
  `light-d1`, `dark-d2` (`lab-<pass>-….png`, here `<pass>-….png`).

What holds, looked at in every sheet and read from the logs: the indeterminate segment runs 5.6 dp a frame over the
whole period and wraps with no seam — it leaves the track's end whole, is off the track one frame, and enters whole at
its start (`lab-log.txt`, `rest`: 338+6 → none → 24+6); the indeterminate ring's arc and the dot's breath (12 → 16,
halo 24 → 36) are continuous across the wrap; a `medium.pulse` (amplitude 0.45) leaves each indeterminate indicator's
centre once per 1.2 s period, and the dot's at its widest; the fed bar and ring follow their value frame by frame; NaN
draws nothing on either; under reduced motion everything stands at the page's places and sends nothing (40 frames of
zero diff, no impulse), and the sample's header switch reaches them; both themes draw the same geometry in their own
colours; at density 2 every size is doubled with the strokes at 2 and 4 dp, no unit error.

## Findings

### F-progress-01 — an indeterminate indicator starts with two frames of its still pose, then jumps (local)

Whenever the motion starts — a bar or ring given `null` after a value, a `FieldLoadingIndicator` coming on screen,
reduced motion switched off — `pulsePhase` returns `null` (no motion) until its effect has run two frames, and a `null`
phase is the reduced-motion pose. So the indeterminate bar stands two frames at 32–64 % of the track, then jumps 102 dp
back to enter from the track's start; the dot stands two frames at its smallest (12 in 24), then pops to its widest (16
in 36) with the pulse (`dark-d1-start.png` +16, +32 → +48; `lab-log.txt` `start`: `a(126,44,102)` twice, then
`a(24,44,6)`; `dot-on`: `h(126,70,24)` twice, then `h(120,64,36)`; `rm-off` the same; `light-d1-start.png`,
`dark-d2-start.png`).

- The design: the class the owner found in B-63/B-71 — a frame of the wrong state. `cmp-ui-component` §2: a play
  triggered by state starts in composition, not in a later effect.
- Local: `FieldProgress.kt` (`pulsePhase`).

### F-progress-02 — the ring lights from a moving 8 dp head; the design lights the ring (local)

`FieldCircularProgress` registers its light as an 8 dp source at the arc's end at emission 1, so the lit ground sits
at one point of the ring (bottom-left at 60 %, `crops/dotzone3.png`), and on the indeterminate ring it orbits. The
engine's ring (`R5-Medium` `scene`: `add('s', R - 20, g.progY - 7, 18, 18, 9, { e: 0.6 })` beside its `arc` of
radius 9) is a source the ring's own size, centred on it, at 0.6, once progress passes 0.004; the page's light mask
lights the whole ring (`rect x=912 y=296 64 × 64` round the ring at 928…960, the 16 dp margin every source gets).

- The design: the engine and the page agree; the engine wins anyway (D4). B-22 cited the engine's `s` but placed it at
  the head.
- Local: `FieldProgress.kt`.

### F-progress-03 — the indeterminate segment lights only its last 8 dp; the page lights all of it (local)

The running segment carries the determinate fill's 8 dp glowing head, so its light is a spot at its leading end
(`crops/wrap-row3.png`). The page's «Неопределённый: medium.pulse» bar has its light mask round the whole segment
(`rect x=656 128 × 36` round the segment at 672…768), where the 60 % bar's mask is round its head alone (`x=388 40 × 36`
round 404…412). The engine has no indeterminate bar, so the page is the oracle.

- Local: `FieldProgress.kt`.

### F-progress-04 — a progress of 0.003 draws a 1 dp blip with a full glow; the ring draws nothing (local)

The bar draws a fill whenever it is wider than 0.004 **dp**, so 0 < progress ≤ 0.004 (on 320 dp, everything from
0.0000125) draws a sliver at the track's start whose glowing head lights a whole cloud there — a light with almost no
source (`crops/t003bz.png`, `dark-d1-to-0.003.png` from +16) — while the ring, which tests its share, draws neither.
The engine draws neither fill nor ring nor source at `s.prog ≤ 0.004`.

- Local: `FieldProgress.kt`.

### F-progress-05 — the indeterminate indicators and the loading indicator say nothing to a reader (local)

A determinate bar and ring carry `progressBarRangeInfo`; with `null`, and the loading indicator always, they carry no
semantics at all, so a screen reader is not told that anything is in progress (the sample's indeterminate bar, ring and
dot have no semantics node: only two `ProgressBarRangeInfo` nodes in `sample-log-d1.txt`).

- `cmp-ui-component` §6: progress is `progressBarRangeInfo`, indeterminate while unknown
  (`ProgressBarRangeInfo.Indeterminate`).
- Local: `FieldProgress.kt`.

### F-progress-06 — a new value, and a switch between a value and indeterminate, is a cut (reported: a look the design does not draw)

The determinate fill and arc land on a new value in one frame, forwards or back (`dark-d1-to-0.8.png`,
`dark-d1-back-0.3.png`, `dark-d1-to-0.png`), with their light; a bar switched from a value to `null` and back cuts
between the fill and the running segment (`dark-d1-stop.png`). The page draws no transition, and the engine's own bar
moves only because its loader feeds it every frame and drops from 1 to 0 in one frame when done. Whether a fill should
tween to a jumped value (and how a value hands over to the segment) is a look the design does not draw: for the owner.

### Seen, already known, not re-reported

- After the segment leaves the track, its light stands one frame where it was (`sample-dark-d1-rest.png` +1152), and
  after a theme switch the light takes its new colours a frame late (`lab-log.txt` `theme`: 67 990 px, then 7 733): the
  light one frame behind a source that switches instantly (host/).
- The sample's determinate demo (`looping()`) runs for ever and keeps moving under reduced motion
  (`sample-log-d1.txt` `rm-on`: 100–300 px a frame, the fill's end): the sample's endless demos.

## Fixes

| Finding | Commit | Kept test (`FieldProgressBehaviourTest`) | Mutant | Killed |
|---|---|---|---|---|
| F-progress-01 | `e4d570d` | `an indeterminate bar enters from the track's start from its first frame, never from its still place`; `a loading indicator breathes from its first frame, with no jump from its still size` — the host's prims frame by frame after `null` is given, after the dot is composed | the phase's first value `mutableStateOf<Float?>(0f)` → `(null)` (as before) | yes, both: «frame 1: [(112.0, 96.0), (200.0, 8.0)], the segment entering at 16»; «no jump: [24.0, 36.0, …]» |
| F-progress-02 | `293d830` | `a ring lights as a whole, at 0_6, and its light stands while the indeterminate arc turns` — one `s` source per ring, its own 32 × 32 box, r 16, e 0.6, unmoved 400 ms later | `RING_LIGHT = 0.6f` → `1f` | yes: «each ring one source, its own box: [[16.0, 40.0, 32.0, 32.0, 16.0, 1.0], …]» |
| F-progress-03 | `d6d22e0` | `a running segment is a light source along its whole length` — mid-period, the emitting prims cover the drawn 96 dp | the segment's `emission = 1f` dropped | yes: «the light covers the segment: lit [], drawn [(126.0, 96.0)]» |
| F-progress-04 | `5f3e000` | `a progress at or below 0_004 draws and lights nothing, on the bar as on the ring` — 0.003, 0.0001, 0.004: no accent or source prim, the light not lit; 0.005: the fill and its light | the bar's `progress.fraction() > SHOWN` dropped (back to its width in dp) | yes: «at 0.003 nothing drawn or lit: [(a, 1.0), (a, 1.0)]» |
| F-progress-05 | `e4fcea1` | `an indeterminate bar, an indeterminate ring and the loading indicator read as indeterminate progress` — `ProgressBarRangeInfo.Indeterminate` on each by semantics | the bar's `ProgressBarRangeInfo.Indeterminate` → `ProgressBarRangeInfo(0f, 0f..1f)` | yes: «Failed to assert … Tag: 'linear'» |

Numbers decided here (D14), each from the design: the ring's source is its own box at 0.6 (the engine's 18 × 18 at
0.6 round its radius-9 ring, scaled to the page's 32); the running segment is a source along its whole length (the
page's mask); nothing is drawn or lit at a share of 0.004 or less (the engine's `s.prog > 0.004`).

Goldens: none re-recorded. `FieldProgressTest`'s parity of the indeterminate bar against the page went from 2 px to
0 (the segment is one box now, no head drawn over its end), and its known number is tightened from 2 to 0 in
`d6d22e0`; every other cell reads the same pixels. The light is not in those cells (they render without a host). No
public signature changed (the ABI dump was not updated). `pulsePhase` is shared with `FieldPullToRefresh`, which
reads `phase ?: 0f`: its arc is unchanged, its first pulse leaves one frame sooner; its tests pass.

After-frames, looked at (the same lab and sample passes, `/private/tmp/b89-progress/after/`; the frames above are under
`before/`):

- F-progress-01: `after/dark-d1-start.png`, `after/lab-log.txt` `start`, `dot-on`, `rm-off` — the bar's track is
  empty for the switching frame and the next (the segment off the track, phase 0), then the segment enters at the
  start, 5–6 dp a frame; the dot comes at its widest (36) and breathes down a dp at a time; no frame of the still pose.
- F-progress-02: `after/crops/dotzone3.png` against `before/crops/dotzone3.png` — an even, fainter glow round each
  ring instead of a spot at the arc's end; on the indeterminate ring it stands while the arc turns.
- F-progress-03: `after/crops/seg-mid.png` against `before/crops/seg-mid.png` — the running segment glows and lights
  the track along all of it, not at its head alone.
- F-progress-04: `after/crops/t003bz.png` against `before/crops/t003bz.png` — at 0.003 the bar's track is bare, as the
  ring is.
- The wrap is still seamless and the period, pulses and reduced motion unchanged (`after/lab-log.txt`, `rest`,
  `rm-still`: zeros); the sample's group composes as before (`after/sample-dark-d1-rest.png`).

Gate, on the branch's head with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest
:sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue` — 281 tests in 101 classes (265 in
`field-core`, 16 in `sample`), none failed (read from the JUnit XML), both ktlint checks clean.

## Not verified

- The look of the new ring light in the browser and on iOS and Android: not run; the change is common code with no
  platform part.
- A screen reader reading `ProgressBarRangeInfo.Indeterminate` on desktop, wasm, iOS and Android: only the semantics
  tree was read.
- The owner's view of F-progress-02's fainter, standing ring light: it is the engine's number, but it changes the look
  of every ring.
