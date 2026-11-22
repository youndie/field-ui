---
id: B-93
title: "A scroll that starts on a control does not press it"
status: done
priority: P2
size: S
stage: stage-5-owner
---

# B-93 — A scroll that starts on a control does not press it

Found in [B-89](B-89-look-and-motion-pass.md), F-card-07, F-list-05, F-nav-drawer-09: a finger starting a scroll on a card, a list row or a drawer item presses it for about 100 ms (squash, accent fill, the words' colour) before the scroll takes over; across a modal drawer the item under the finger stays pressed through the drag and is picked on lift.

- **The decision and its reason.** `fieldClickable` shows a press inside a scrollable container only after the platform's tap timeout, as Compose's own `clickable` does for touch, and a press that turns into a drag past the slop is cancelled, not clicked. A mouse press shows at once.
- Rejected: per-component delays — every clickable shares `fieldClickable`.

- AC: a touch drag starting on a card in a scroll shows no press frame and clicks nothing; a still tap presses and clicks; a mouse press shows at once (kept tests, killed mutants).

## Result

- **Cause.** `fieldClickable` was Compose's `clickable` on the control's own interaction source. Compose holds a
  press while an ancestor gesture waits for its slop (`hasWaitingParent`), but for `TapIndicationDelay`, which is
  Android's tap timeout on Android and 0 on the desktop, the browser and iOS: there the press showed on the first
  frame. And a move inside the bounds does not cancel `clickable`, so where nothing above takes the pointer (the
  modal drawer, which takes no drag) the press stayed through the drag and clicked on lift.
- **Fix** (`shape/FieldControl.kt`). `clickable` now writes to a `FieldPressGate` that passes everything on to the
  control's source except a finger's press inside a scrolling container, which it holds for `TAP_TIMEOUT_MS`
  (100 ms, Android's `ViewConfiguration.getTapTimeout()`; D14) or until its release, which shows it and lets it go
  together, as Compose does. A pointer handler before `clickable` (Initial and Final passes) shows the held press at
  the timeout, drops it when the finger goes past `viewConfiguration.touchSlop` or something above consumes it (a
  shown press is cancelled; `clickable`'s own release or cancel of it is not passed on), and consumes a lift after
  the slop before `clickable` sees it, so nothing is clicked. Nothing is consumed on a move: a scroll, a row's swipe
  and the drag detectors below keep the pointer as before. A mouse passes through untouched: it presses at once and
  clicks where it is released.
- **«Inside a scrolling container»** is decided from public layout coordinates: an ancestor showing less than its
  content along an axis (`insideScroll()`), as `verticalScroll`/`horizontalScroll` do once their content overflows.
  Compose's own check (`traverseAncestorGestures`, `GestureState`) and the semantics walk (`requireSemanticsInfo`)
  are `internal` in CMP 1.12.1, and the module compiles with warnings as errors, so suppressing visibility is not an
  option. Two consequences: a scroll whose content fits is not a scroll (it cannot move, and the slop rule still
  keeps a drag from clicking); and a lazy list's item is not seen as inside a scroll, since a lazy layout's items
  never overflow it one by one — on Android Compose's own delay still covers it, elsewhere a lazy list's item presses
  at once and only the slop rule applies. The kit itself uses no lazy layout.
- **Numbers** (desktop JVM, a column of six cards in a `verticalScroll` 300 dp tall, a finger put on «Card 2» and
  drawn up 6 dp a frame; frames `/private/tmp/b89-shape/b93-before/`, `/private/tmp/b89-shape/b93-after/`): before,
  the card's `p` 0.44, 0.98, 1.00, 0.56, 0.02 at +32…+96 ms (0.44, 0.66, 0.18 at density 2); after, 0 on every frame
  at both densities, nothing sent to the medium, no click. A still finger: the press starts 96 ms later than before
  (`p` 0.13 at +144 ms instead of +48) and clicks. A mouse press: `p` 0.13 at +48 ms, as before. The modal drawer
  (three items, no scroll), a finger on «Settings» drawn 14 px a frame: before, pressed through the drag and picked on
  lift (`picked=[2]`); after, pressed for three frames until the slop and eased out, nothing picked.
- **Kept test**: `FieldPressInScrollTest` (five cases through `performTouchInput`/`performMouseInput`, reading the
  host's prims): a drag from a card in a scroll shows no press, sends nothing to the medium, clicks nothing; a resting
  finger waits out the timeout, then presses and clicks; a quick tap still clicks and sends its tap and release; a
  mouse presses within 48 ms; a drag across the modal drawer picks nothing and lets the press go. Goldens and
  references unchanged; the whole `:field-core:desktopTest` and `:sample:desktopTest` green.
- **Mutants** (after the commit `267715f`, `FieldPressInScrollTest` run, the `<failure>` read in the JUnit XML,
  `FieldControl.kt` checked out again):

  | Mutant | Killed by |
  |---|---|
  | never hold (`gate.holding = false`) | «no press frame: [0.0, 0.0, 0.436, 0.979, 1.0, 0.564, 0.021, …]»; «within the tap timeout the press waits: expected 0.0 but was 0.766» |
  | the lift after the slop not consumed | «the drag picks nothing: expected [] but was [2]» |
  | no slop rule | «the drag picks nothing: expected [] but was [2]» |
  | a held press dropped at its release | «the tap and its release reach the medium: expected [1.0, -1.0] but was []» |
  | a mouse held like a finger | «pressed within 48 ms: 0.0» |

  The fourth survived the first version of the quick-tap test, whose down and up came in one injection, so the
  press reached the gate after the gesture had ended and was never held; the test now lifts 32 ms after the down.
- **Not verified**: a real touchscreen, a phone (B-57), the browser and iOS; only the desktop JVM's injected touch.
  The list row's own swipe gesture (`FieldPanel`) still sends the medium a tap where the finger goes down — the swipe
  prototype's `onDown` — so a scroll started on a row shows its wave, though no longer its press.
