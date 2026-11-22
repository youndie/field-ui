# B-89 — snackbar: `snackbar`

The look-and-motion pass of [B-89](../../docs/backlog/B-89-look-and-motion-pass.md) over `FieldSnackbar` and
`FieldSnackbarHost` (`FieldSnackbar.kt`), 2026-11-22, desktop JVM on the Mac.

## How it was looked at

Two throwaway tests (deleted before committing), `runSkikoComposeUiTest` with the clock held, wrote contact sheets, a
per-frame pixel diff (pixels changed by more than 6 in a channel from the frame before, with the changed box) and,
in the lab, every frame's registered 48-tall prims (the block and the action's invisible control), the impulses alive
in the medium and the bounds of the message and the action's label, to `/private/tmp/b89-snackbar/before/` (logs
`lab-log.txt`, `sample-log.txt`):

- **the sample as it is**: `FieldUiSample(SampleSection.Communication)` in a 1280 × 900 dp window, scrolled to the
  «Snackbar» group and cropped from its header to the «Tooltips» header below it (the static «Network saved / Undo»,
  the «Show a snackbar» button and the 480 × 64 box holding `FieldSnackbarHost`), dark and light at density 1, dark at
  density 2: at rest, «Show a snackbar» pressed and 380 ms of frames (`sample-<pass>-show.png`), held up a second,
  «Close» pressed (`…-close.png`), shown and toggled off by the button (`…-toggle-off.png`), the header's «Reduced
  motion» switched on, the snackbar shown and hidden under it, and switched off (`…-rm-on.png`, `…-rm-off-msg.png`,
  `…-rm-on-msg.png`, `…-rm-off.png`);
- **a lab as an app composes it**: a `FieldHost` of 390 × 480 (the swipe prototype's screen) in a `FieldTheme`, a line
  of text and a button at its top, `FieldSnackbarHost` filling it, and an 80 dp red strip under the host to show
  anything drawn past its edge; cropped to the host's last 100 dp and the strip. Every step at 16 ms: shown
  (`appear`, 450 ms), at rest (`rest`, 1.1 s), «Undo» held and released (`press`, `release`), three Tabs and an Escape
  (`tab1`…`escape`), a second message while one shows (`second`), hidden (`exit`), hidden with «Undo» clicked 32 ms
  into the exit (`exit-click`), a message given back 96 ms into an exit (`exit-back`), a message too long for its line
  (`long`), a long action with it and with a short message (`long-action`, `short-long-action`), the theme switched
  while shown (`theme`), reduced motion on, hidden and shown under it, and off (`rm-on`, `rm-exit`, `rm-appear`,
  `rm-off`). Then the host as the whole window (`window-appear`, the window's own bottom edge), a desktop-wide host of
  1000 (`wide-appear`) and a host composed with its message already given (`from-start`). Passes `dark-d1`,
  `light-d1`, `dark-d2` (`<pass>-<step>.png`).

What holds, looked at in every sheet and read from the logs: shown, the block comes up from 8 dp under the host's edge
to 16 dp above it over 200 ms (`field.merge`), smoothstepped, 487 → 416 in the lab, and goes back down the same way and
leaves the composition once under the edge; one `medium.swell` (amplitude 0.9, wavelength 80) leaves the middle of
the host's bottom edge on every show, as the prototype's `wave(195, c.H, …)`; the message and the label move with the
block in every frame (the text node 14 dp under the prim's top in each); in the lab, nothing is drawn past the host's
edge (the red strip never changes); on a 1000 wide host it is 480, centred; «Undo» pressed presses the block by half
over 70 ms and lights it, and acts on release; Tab rings the action; both themes draw the same geometry in their
colours; at density 2 every size is doubled with no unit error; under reduced motion it is there and gone in one frame
with no swell.

## Findings

### F-snackbar-01 — a long message runs under the action (local)

The message is laid over the whole block with 16 dp each side and the action over its end, so a message wider than
the block less 32 runs to 16 dp from the end, under the action: «…one line of the Undo» drawn over each other
(`dark-d1-long.png`; `lab-log.txt` `long`: the message's text node 32…358, «Undo» 325…358), «…does not fiRestore every
device» with a long action (`dark-d1-long-action.png`). A long action is not limited either.

- The design's prototype gives the message 220 of 358 and the action the 84 after it (`R5-Swipe` `r_snack`);
  `cmp-ui-component` §9: a word ends in an ellipsis; a long action takes at most half a row, so the message keeps
  the other half.
- Local: `FieldSnackbar.kt`.

### F-snackbar-02 — leaving, the action still acts, presses the block and takes focus (local)

While it goes down after its message was taken away, the snackbar keeps its action live: «Undo» clicked 32 ms into the
exit, half-way down, called `onAction` again and pressed the block (`dark-d1-exit-click.png`; `lab-log.txt`
`exit-click`: `acted` 1 → 2, `p` 0.38 at y 441). An «Undo» answering after its snackbar was dismissed (by a timeout,
say) undoes what the app has already let go.

- `cmp-ui-component` §4, Overlays: closed, an overlay answers no click, no Tab and no reader, and its actions stop
  answering as the exit starts (plakat-ui's hidden snackbar fired UNDO from the keyboard).
- Local: `FieldSnackbar.kt`.

### F-snackbar-03 — switching reduced motion off drops the snackbar 13 dp and brings it back (local)

Under reduced motion the host shows the target position, but the 200 ms tween keeps running behind it; when the
message changes under reduced motion and the switch is turned off within 200 ms, the snackbar is drawn at the tween's
value: it drops 13 dp in one frame and slides back up over 80 ms (`dark-d1-rm-off.png`; `lab-log.txt` `rm-off`: 416
→ 429 → 424 → 420 → 418 → 416). The sample's header switch does the same (`sample-dark-d1-rm-off.png`, +16…+96).

- The class of B-63/B-71: a frame of the wrong state. Reduced motion is the theme's (D6); turning it off should move
  nothing standing still.
- Local: `FieldSnackbarHost`.

### F-snackbar-04 — composed with a message already given, it stands there from the first frame, with no swell (local)

A `FieldSnackbarHost` whose first composition already has a message (a screen opened with «Saved» waiting, a
navigation back) starts at its place: no rise from the edge, and no swell, as its effect runs before the host is
placed and finds no coordinates (`dark-d1-from-start.png`; `lab-log.txt` `from-start`: y 416 from the first frame,
`waves=[]` throughout).

- components.json `snackbar`: «выезжает от края за field.merge, одна волна medium.swell» — every time it shows.
- Local: `FieldSnackbarHost`.

### F-snackbar-05 — in the sample it comes up over the next group's header and vanishes over it (reported: the sample; shape/)

The sample holds `FieldSnackbarHost` in a 480 × 64 box in the middle of the page, so its «edge» is the box's bottom:
the snackbar rises from 8 dp under it over the «Tooltips» header (`sample-dark-d1-show.png` +48, +80), its swell
leaves the middle of the page, and leaving, it goes down whole over that header and is cut in one frame
(`sample-dark-d1-close.png` +176…+240; `sample-log.txt` `close` +240: 20 444 px). In an app that gives it the screen,
the window's edge hides it (`dark-d1-window-appear.png`), and in the lab the host's edge does.

- Cause: the block is a prim drawn by `FieldHost`, which clips to the host only, not to the composable that holds
  `FieldSnackbarHost`; a `clipToBounds` in the component would clip its text but not its block (shape/, host/). The
  sample could give it the window through its `OverlaySlot`, or the kit could clip prims to an ancestor.
- Reported: the sample, and shape/ (no clip for a prim).

### F-snackbar-06 — a second message replaces the first in place, in one frame (reported: a look the design does not draw)

A new message while one shows changes the text in one frame, with no exit, no entrance and no swell
(`dark-d1-second.png` +16; `lab-log.txt` `second`: one frame of 1 435 px, then the press ring's tail); a message given
while one leaves swaps the leaving text and turns it back up (`dark-d1-exit-back.png` +112, the second swell at +128).
The design draws one snackbar only (the prototype shows it once: `if (!s.snack)`); whether the kit queues messages, or
lets one go down before the next comes up, is the owner's.

### F-snackbar-07 — nothing dismisses it but the app: no swipe, no Escape, no semantics Dismiss (reported: a look the design does not draw)

Escape with the action focused does nothing (`dark-d1-escape.png`, `lab-log.txt` `escape`: the ring's last frames,
then 0), there is no swipe on the block, and a reader is offered no Dismiss. A snackbar without an action can only be
taken away by the app. The prototype draws no dismissal; adding one is a parameter (`onDismiss`) and a gesture, and
changes the API: for the owner.

### F-snackbar-08 — no timeout in the kit, and the sample's demo stays until closed (reported: the owner; the sample)

B-23 left the duration to the app («How long it stays is the app's»), and the sample's demo stays until «Close» or the
button (`sample-dark-d1-shown.png`, 1 s steady). So no screen of the sample shows a snackbar timing out, and the kit
gives the app no help with it. Listed because the pass asks; nothing in the component is wrong.

### Seen, already known or not a defect, not reported

- The motion starts two frames after the message changes (the tween's first frame records its start), the block
  standing still meanwhile: latency, not a frame of the wrong state (`lab-log.txt` `appear`, `exit`).
- After a theme switch the light takes its new colours a frame late (`dark-d1-theme.png`): the light one frame behind
  a source that switches instantly (host/).
- The progress group above it loops for ever in the sample: the sample's endless demos.
- The focus ring round the action stands 4–6 dp outside the block's edge at its right end (`dark-d1-tab2.png`): the
  kit's ring, drawn as on every control.

## Fixes

| Finding | Commit | Kept test (`FieldSnackbarBehaviourTest`) | Mutant | Killed |
|---|---|---|---|---|
| F-snackbar-01 | `5dd827d` | `a long message ends before the action, and a long action takes at most half the snackbar` — the message's and the label's text nodes by bounds (unmerged), a 358 wide snackbar | the action's limit `constraints.maxWidth / 2` → `constraints.maxWidth`; the message's room `constraints.maxWidth - actWidth` → `constraints.maxWidth` | yes, both: «the action at most half of 358: DpRect(left=35.0.dp, …, right=358.0.dp …)»; «the message DpRect(left=16.0.dp, …, right=358.0.dp …) ends 16 dp before the action DpRect(left=309.0.dp …)» |
| F-snackbar-02 | `efc9cfe` | `leaving, the action takes no press, no click and no focus` — enabled while shown, half-way down disabled, a real touch press leaves the block unpressed and `onAction` uncalled | the host's `acting = message != null` → `acting = true` | yes: «Failed to assert the following: (is not enabled) … Role = 'Button' Text = '[Undo]' Actions = […, OnClick, RequestFocus, …]» |
| F-snackbar-03 | `b9f7681` | `switching reduced motion off moves nothing` — a show, a hide and a show under reduced motion, then twelve frames after it is switched off, the block at its place in each | the tween's `if (reduced) 0 else MERGE_MS` → `MERGE_MS`; on the final code (after `a2e5e3e`), `eased.snapTo(target)` → `eased.animateTo(target, tween(MERGE_MS))` | yes, both: «frame 1. Expected <536.0> … actual <544.0>»; «… actual <548.0>» |
| F-snackbar-04 | `a2e5e3e` | `composed with a message, it comes up from the edge with its swell` — the block's y frame by frame from the first composition: from under the edge, only up, to its place; one swell | `Animatable(0f)` → `Animatable(target)`; the swell's wait `snapshotFlow { coordinates }.filterNotNull().first()` → `coordinates ?: return@LaunchedEffect` | yes, both: «it comes from the edge: [536.0, 536.0, …]»; «expected: <1> but was: <0>» |

How each is fixed:

- F-snackbar-01: `FieldSnackbar` lays its message and action itself: the action measured first with at most half the
  width and the block's full height, the message with the rest (its end padding 0 beside an action, whose own 16 dp
  is the gap); both end in an ellipsis. Under an unbounded width both take their natural widths
  (`UnboundedWidthTest`, `KitSweepTest` pass). A number decided here (D14, `cmp-ui-component` §9): the action's half.
- F-snackbar-02: a private `SnackbarBlock(…, acting)` behind the public `FieldSnackbar`; `FieldSnackbarHost` passes
  `acting = message != null`, which disables the action's `fieldClickable` and `fieldControlShape` (no press, no tap,
  no focus, the semantics `Disabled`). The label stays drawn in the accent as it goes.
- F-snackbar-03 and F-snackbar-04: `FieldSnackbarHost` drives an `Animatable` from 0, snapped under reduced motion
  and tweened over `field.merge` otherwise, so it always rises from the edge and never lags the switch; the swell's
  effect waits for the host's coordinates instead of giving up.

Goldens: none re-recorded. `FieldSnackbarTest`'s parity against the Communication page reads the same pixels (the
message and the action stand where they stood). No public signature changed (`SnackbarBlock` is private; the ABI dump
was not updated).

After-frames, looked at (the same lab and sample passes, `/private/tmp/b89-snackbar/after/`; the frames above are
under `before/`):

- F-snackbar-01: `after/dark-d1-long.png` — «A long message that does not fit on one lin…  Undo»;
  `after/dark-d1-long-action.png` — «A long message that does …  Restore every device»;
  `after/dark-d1-short-long-action.png` unchanged.
- F-snackbar-02: `after/dark-d1-exit-click.png` against `before/dark-d1-exit-click.png` — the click 32 ms into the exit
  no longer lights and presses the block, and `after/lab-log.txt` `exit-click` keeps `acted=1`, no tap impulse.
- F-snackbar-03: `after/lab-log.txt` `rm-off` — 416 in every frame, zero diff; `after/sample-dark-d1-rm-off.png` and
  `sample-log.txt` `rm-off` — no change in the snackbar's box (14 px at +48 is the header's switch).
- F-snackbar-04: `after/dark-d1-from-start.png` — it rises from the edge over 200 ms with its swell (`after/lab-log.txt`
  `from-start`: 471 → 416, `w(195,480 a0.9 l80.0)`).
- Everything else as before: the appear and exit trajectories frame for frame (`after/lab-log.txt` `appear`, `exit`),
  the press, the ring, both themes, density 2, reduced motion, the wide host. A message given back during an exit now
  stands one frame more (three instead of two at 441) before it turns up: the effect's relaunch.

Gate, on the branch's head with the scratch tests deleted: `LOCAL=1 ./gradlew :field-core:desktopTest
:sample:desktopTest :field-core:ktlintCheck :sample:ktlintCheck --continue` — 288 tests in 101 classes (272 in
`field-core`, 16 in `sample`), none failed (read from the JUnit XML). ktlint reported the deleted scratch test from
its build cache; rerun with `--rerun-tasks`, both checks are clean.

## Not verified

- The browser, iOS and Android: not run; the change is common code with no platform part.
- A screen reader reading the disabled action of a leaving snackbar: only the semantics tree was read.
- F-snackbar-05…08 are for the owner and the sample; nothing was changed for them.
