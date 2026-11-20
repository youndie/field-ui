---
id: B-61
title: "The carousel does not move under a mouse drag"
status: done
priority: P2
size: S
stage: stage-4-hardening
blocked_by: [B-53]
---

# B-61 — The carousel does not move under a mouse drag

The QA pass ([B-53](B-53-qa-pass-and-real-window.md), F09) dragged every gesture of the kit with a mouse: the
carousel alone did not move, a drag of 300 dp leaving its first item where it was. On a desktop and in the browser a
mouse is how it is used (`cmp-ui-library` §13: a gesture held only by touch can be unusable there).

- **The decision and its reason.** The carousel follows a mouse drag as it follows a finger, settling on the nearest
  item as it does; the wheel keeps scrolling it.
- Rejected: the wheel alone — a mouse without a horizontal wheel could not reach the items past the window.

- AC: `MouseGestureTest` loses its pinned line and stays green; the carousel's behaviour test drags it by mouse; a
  killed mutant.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldCarousel.kt`, `field-core/src/desktopTest/kotlin/io/github/youndie/field/qa/MouseGestureTest.kt`

## Result

- `FieldCarousel` reads a mouse drag in `PointerEventPass.Initial`, before its items and the `scrollable`, which
  otherwise took the moves: a first attempt in the main pass after `.scrollable` moved the row 4 px for a 300 px drag
  and settled it back. Past `viewConfiguration.touchSlop` it consumes the moves, feeds them to the same scrollable
  state a finger drives and, on release, settles on the nearest item with the finger's settle. A press without a drag
  consumes nothing, so a click still acts; a touch pointer is left to the `scrollable` as before.
- `MouseGestureTest` holds an empty list, with no pinned line. `FieldCarouselBehaviourTest` drags by mouse: 60 of
  208 settles back, with no click; 150 brings item 1 to the start.
- Mutant: the mouse delta multiplied by 0. Killed by `a mouse drag moves it as a finger does…` and by
  `every gesture works by mouse`.
- Queued in [B-58](B-58-owner-review-round.md): mouse-drag behaviour designed here (D14).
