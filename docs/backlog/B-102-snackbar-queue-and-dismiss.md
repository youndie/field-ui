---
id: B-102
title: "The snackbar: a new message displaces the old; swipe, Escape and a timer dismiss it"
status: done
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-98]
---

# B-102 — The snackbar: a new message displaces the old; swipe, Escape and a timer dismiss it

The designer's **22**: a new message displaces the current one — the old leaves its own way, then the new enters with its swell; a message arriving during an exit waits for its end. **43**: the snackbar is dismissed by a swipe, by Escape and by a timer. The designer left the timer's default to the kit: name it (D14, with its reason) and queue it for the owner.

- AC: the queue and each dismissal with kept tests and killed mutants; the timer's default and how an app changes it in the KDoc; the sample's demo uses it.

## Result

Both answers are built in `FieldSnackbarHost` (`FieldSnackbar.kt`), with an Escape hook in `FieldHost`. Looked at first
in frames (a throwaway test, deleted: a 390 × 600 `FieldHost` in a `FieldTheme` with a button on the page and the
host over it, as an app composes them; 16 ms frames, contact sheets of the host's last 130 dp and a log of the block's
prim, the swells, the texts and the focus; dark and light at density 1, dark at density 2), in
`/private/tmp/b89-snackbar2/before/` and `…/after/`.

**The queue (the designer's 22).** One message at a time: a new `message` sends the one shown down its own way (over
`field.merge`, to 8 dp under the edge), and only once it has gone does the new one come up, with its own swell; a
message given while one leaves waits for the exit's end, the same message given back included. Messages given faster
than that are not queued: the last one given is shown. A message taken away while it comes up turns back down at once
(an entrance is not waited for). A displaced message leaves with its own action label. Under reduced motion the
change is in one frame, with no swell, as before. Before: the text changed in place in one frame
(`before/dark-d1/second.png`), and a message given during an exit swapped the leaving text half-way down and turned it
back up (`before/dark-d1/during-exit.png`, +96); after: down to 608 by +240, two frames of nothing, the new one up from
607 at +288 to 536 by +464 with its swell (`after/*/second.png`, `during-exit.png`, `three.png`).

**The dismissals (the designer's 43), only with `onDismiss`:** each calls it, the app sets the message to `null`, and
a message the app keeps comes back (as the bottom sheet's). Without `onDismiss` nothing but the app takes it away.

- A swipe, by a finger or the mouse: the block follows the drag sideways; let go past **half its width**, or thrown
  faster than **500 dp/s** the way it was dragged (the bottom sheet's flick, B-89), it goes on by its width from the
  finger's speed within `field.split` (240 ms), fading, without overshoot (the bottom sheet's throw, the designer's 30,
  `flingExit`) — sideways, not down; let go short of that it goes back over `field.merge`. Under reduced motion it is
  gone at once. A mouse drag that starts on the action does not click it.
- Escape: an Escape no focused node took, anywhere in the `FieldHost` — on the snackbar's action or on the page —
  dismisses it (`FieldHostState.escapes`, the last dismissible snackbar first; a modal overlay or a menu takes its own
  Escape first). A snackbar without an action has no focus stop, so this is how a keyboard reaches it.
- A reader's «Dismiss» (B-99), unchanged.
- The timer, below.

**The timer's default (D14; queued for the owner as B-58's 55).** `FieldSnackbarDefaults.Message` = **4 s** for a
message alone, `FieldSnackbarDefaults.WithAction` = **10 s** for one with an action — Material's `SnackbarDuration`
`Short` and `Long`, the web's usual 4–10 s. The reason: a message alone only has to be read (one line, at most about 40
characters, 1–2 s of reading with time to notice it); one with an action also has to be reached by a hand or by Tabs,
and a missed undo is work lost. It runs from the moment the snackbar stands in its place, not while it comes up or
waits behind an exit, and the platform may lengthen it for a reader
(`AccessibilityManager.calculateRecommendedTimeoutMillis`; the original value on the desktop). An app passes
`duration =` another `Duration`, or `null` for none. **What holds it:** the mouse over the snackbar, a finger or a
button down on it (a swipe included), and the keyboard's focus on its action (a focus the mouse gave it does not);
then it runs on for what it had left, not from the start. Not held: the window losing focus (not read).

**API.** `FieldSnackbarHost` gains `duration: Duration?` and the new `FieldSnackbarDefaults`; `:field-core:updateKotlinAbi`
ran in the same commit (the JVM name of `FieldSnackbarHost` is mangled by the `Duration` parameter). With `onDismiss`
given, a message now times out by default (`BREAKING CHANGE` in the commit).

**The sample.** The Communication page's own 4 s `LaunchedEffect` is gone; its host passes `onDismiss` and the kit's
timer takes the snackbar (10 s, with its «Close»), as do a swipe and Escape. `SampleAppTest` «the snackbar rises at the
window's bottom edge and goes by the kit's timer» reads the clock's own time (its 100 ms steps are 112 ms of whole
frames): still there at 9.5 s, gone by 10.7 s.

| What | Commit | Kept test (`FieldSnackbarBehaviourTest`) | Mutant → killed by |
|---|---|---|---|
| displacement | `6178dad` | «a new message displaces the one shown - it goes down, then the new one comes up with its swell» (per frame: the old, then the new, never back; the old only down and past the edge; the new from the edge, only up, to its place; a second swell) | swap in place (`drawn != null && wanted == null`) → «the old goes past the edge before the new shows: [536.0]» |
| waits for an exit | `6178dad` | «a message given while one leaves waits for the end of its exit» | the exit cut by a new message → «… [553.0]» |
| swipe (finger) | `6178dad` | «a finger's swipe past half its width throws it away sideways and dismisses it, a short one goes back» (60 dp held and let go: back, monotone, to 16; 220 dp: follows 20 dp a step, held still so not a throw, then away, fading, at y 536, gone within 16 frames, one `onDismiss`) | the drag read after the offset → «it follows: [18.0, 38.0, 38.0, 58.0, 58.0, …]»; half → 1.5 widths → «expected: <1> but was: <0>»; the exit taken down instead of waited for → «sideways, not down: [536.0, 536.0, 537.0, 541.0, …]» |
| swipe (mouse), throw | `6178dad` | «the mouse drags it away too, and a quick throw dismisses it however short» (mouse from the action 220 dp left; a finger 48 dp in 32 ms) | no throw → «expected: <2> but was: <1>» |
| Escape | `6178dad` | «Escape dismisses it, from its action and from anywhere on the page» | not registered with the host → «expected: <1> but was: <0>» |
| timer | `6178dad` | «its timer dismisses it after 4 s, 10 s with an action, or the duration given, and never with none» | `Message` 10 s → «dismissed by 4400 ms (null, null) … but was: <0>»; `WithAction` 4 s → «still there at 10100 ms (Undo, null) … but was: <1>» |
| what holds it | `6178dad` | «its timer waits under the mouse and while the keyboard is on its action, then runs on» (6 s hovered, then 3.2 s left; 10 s on the action by Tab, then the rest) | hover not read → «under the mouse … but was: <1>»; focus not read → «while its action has the keyboard's focus … but was: <2>»; resumed from the start → «then it goes … but was: <0>» |
| without `onDismiss` | `6178dad` | «without onDismiss no swipe, no Escape and no timer take it away» | the drag enabled while acting → «it does not follow. Expected <16.0> … actual <218.0>» |

B-89's snackbar tests (F-snackbar-01…04) and `FieldSnackbarTest`'s parity pass unchanged: nothing at rest moved, and
no golden or reference was re-recorded.

Found on the way: read on the block it moves, the drag saw every other step of a finger (a finger 22 dp a step moved
the block 22 dp every second step — 20, 42, 42, 64… — in the first after-frames, since shot again): the drag is read
before the offset. And a coroutine timeout (`withTimeoutOrNull`) is not kept by the composition's clock in the desktop test
runtime, while `delay` is: the timer waits with `delay`.

After-frames looked at (`/private/tmp/b89-snackbar2/after/{dark-d1,light-d1,dark-d2}/`): `second`, `during-exit`,
`given-back`, `three` (down, gone, up with a swell); `swipe-touch` (16 → 218 with the finger, then on to 572 fading
over 240 ms at y 536), `swipe-short` (58 back to 16 over 200 ms), `flick` (−6 → −361 in 240 ms), `swipe-mouse` (from
«Undo», no click); `escape` (from the action), `escape-page` (from the page's button; both go down as any exit);
`timer-plain` (down at +4.35 s), `timer-action` (+10.5 s), `not-dismissible` and `-wait` (no drag, 12 s standing);
`rm-second` (in one frame), `rm-swipe` (gone at release); density 2 the same geometry doubled.

Gate on `e645d53`: `LOCAL=1 ./gradlew :field-core:desktopTest :sample:desktopTest :field-core:ktlintCheck
:sample:ktlintCheck :field-core:checkKotlinAbi --continue` — 448 tests in 113 classes in `field-core` and 32 in 7 in
`sample`, none failed (read from the JUnit XML); `:field-core:compileKotlinWasmJs :field-core:compileKotlinIosSimulatorArm64
:field-core:compileAndroidMain` compile.

Not verified: the browser, iOS and Android (common code; compiled for wasm, the iOS simulator and Android only); a
screen reader; a real trackpad's or touchscreen's velocity; Android's recommended timeout with its accessibility
setting on.
