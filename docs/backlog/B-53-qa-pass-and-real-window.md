---
id: B-53
title: "A QA pass over the finished kit, then a real window and every gesture by mouse"
status: done
priority: P1
size: M
stage: stage-4-hardening
blocked_by: [B-47]
---

# B-53 — A QA pass over the finished kit, then a real window and every gesture by mouse

Per-component proof holds what the design draws, not what a consumer does to it (`cmp-ui-library` §13).

- **The decision and its reason.** An adversarial pass on the desktop test runtime over constraints, long content, computed values, font scale 2, keyboard focus, hidden input, overlays and focus return, the mouse; findings numbered and triaged into items by band; the sweeps kept as tests. Then a throwaway driver posting AWT events into the real window over the sample.
- Rejected: going to the owner with only per-component proof.

- AC: a report with numbered findings, items per band, the sweep tests in `check`.
- Anchors: `docs/research/research-architecture.md`

## Report (2026-11-20)

The pass ran on the desktop JVM test runtime over the finished kit, told to break it; then a real window.

| № | Band | Finding | Where it stands |
|---|---|---|---|
| F01 | P0 | `FieldChip` (a centred label) throws in a horizontal scroll: it subtracts its padding from an unbounded width | [B-59](B-59-unbounded-width.md) |
| F02 | P0 | `FieldSuggestionChip`, the same | [B-59](B-59-unbounded-width.md) |
| F03 | P0 | `FieldSplitButton` throws in a horizontal scroll, `SplitLayout` subtracting the gap and the arrow | [B-59](B-59-unbounded-width.md) |
| F04 | P2 | `FieldLinearProgress(NaN)` throws: `current must not be NaN` | [B-60](B-60-nan-values.md) |
| F05 | P2 | `FieldCircularProgress(NaN)`, the same | [B-60](B-60-nan-values.md) |
| F06 | P2 | `FieldSlider(NaN)`, the same | [B-60](B-60-nan-values.md) |
| F07 | P2 | `FieldRangeSlider(NaN..x)`, the same | [B-60](B-60-nan-values.md) |
| F08 | P0 | every popup of the kit — a menu, the combo field's list, the split button's menu, a tooltip — threw under a `FieldHost`, the sample's root: a popup is a layout hierarchy of its own and `localPositionOf` refuses it | fixed here: `FieldHostState.positionOf` maps a popup's shapes through the screen, its block placed where the popup stands (`PopupInHostTest`) — without it neither the focus sweep nor the window could run |
| F09 | P2 | the carousel does not move under a mouse drag | [B-61](B-61-carousel-by-mouse.md) |

Nothing else was found in what was swept:
- **Constraints, long and empty words, font scale 2** (`KitSweepTest`, field-core): 48 subjects — every public component with no overlay of its own — in seven cells (none, a zero box, 40 × 40, 320 × 600, a horizontal scroll, a vertical one, both), with short, long and empty words, at font scale 1 and 2: no other throw, and no subject grew past a bounded width.
- **Computed values** (`ComputedValuesTest`): out-of-range progress, a slider out of its range, an empty range, steps of −1 and 1000, an inverted range, empty and out-of-range selections of the segmented control, the tabs, the bars, the rail, the drawer, the combo field; no carousel items, −1; an empty panel and list, duplicate keys; a split button with no options; an empty suggestion; the calendar's year 1, 9999 and a leap day; a range ending before it starts; a time of 31:−5 and of `Int.MAX_VALUE`: only the NaN cases throw.
- **Keyboard focus** (`FocusSweepTest`, sample): Tab through every section of the kit; every stop changes its box, 8 dp round, and none stands at nothing — no invisible focus and no hidden control the keyboard reaches. A mutant hiding the button's ring fails it.
- **Every gesture by mouse** (`MouseGestureTest`): the slider, the range slider, a list row swiped to delete, pull to refresh, the bottom sheet dragged down, the time picker's drum, the scrollbar's thumb — each follows a mouse drag; only the carousel does not (F09).
- **Overlays and focus return**: held by the components' own tests (the dialog, the modal drawer, the modal side sheet, the menu) and by the popup tests above.

**A real window.** A throwaway driver, not kept, opened the sample in a real `ComposeWindow` and posted 6 482 AWT events to the deepest component through the event queue — every section twice, a hover grid and a press grid over each (opening its menus, dialogs, sheets and pickers), Escape, the wheel, 30 Tabs, the window resized to 420 × 760 and back — with every uncaught throwable collected: none. It took no photographs, so it holds no look; it does not cover the OS's own delivery (a trackpad's phases and inertia, the pointer's shape, dragging the window's edge).

The sweeps run in `check`, each finding still open pinned to its item, so a fix fails the sweep until its line goes too.

`./gradlew check` and `make check` green on the Mac.
