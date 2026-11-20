---
id: B-24
title: "Pull to refresh, by touch and by mouse"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-22, B-52]
---

# B-24 — Pull to refresh, by touch and by mouse

The design draws it on `R4-Communication` in the section «Обновление потягиванием», with the states: pulling, armed, refreshing. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"pull-to-refresh"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the arc of `R5-Medium` (`arc`); the threshold is chosen here on a phone and recorded in this item (research D14) and the gesture works with a mouse drag (plakat-ui B-73).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Communication.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldPullToRefresh(refreshing, onRefresh, modifier, content)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldPullToRefresh.kt`; `FieldStrings.refresh` ("Refresh").
- Read from the page, the row and the engine: the arc of 18 drawn as the engine's `arc` — a track of 2 in the line, the accent in 3.5 with round caps from the top — in the middle of the gap between the content and what stands above it; pulled, the content down and the arc growing with it; refreshing, the content 48 dp down and the arc at 0.8 (R4-Communication, «Отпущено»), with `medium.pulse` («обновление, medium.pulse»); pulling, a `medium.wake` trail.
- Chosen here (research D14 and B-52), queued for the owner in [B-58](B-58-owner-review-round.md) and for the phone in [B-57](B-57-device-pass.md): the threshold is 56 dp of pull and the pull half the finger's travel, at most 96; a wake every 14 dp of pull; refreshing, the arc turns once a pulse period with a pulse each turn, still under reduced motion; let go short of the threshold or done refreshing, the content goes back over `field.merge`. It takes a finger through the content's nested scroll (what a list leaves at its top), and a mouse or a finger on content that does not scroll through a drag (plakat-ui B-73); F5 inside it and the screen reader's custom action refresh.
- References: pulled 32 dp and refreshing, both themes (4). `FieldPullToRefreshTest`: 8–18 px — the arc at 32 / 56 against the page's 31.1 of 56.5, its anti-aliasing, and the panel's joined corners (B-26). `FieldPullToRefreshBehaviourTest`: a finger's pull of 80 dp refreshes, holds the content at 48, lets it back when done, with a wake every 14 dp and a pulse while refreshing; a short pull does not refresh; a mouse drag and a list scrolled at its top pull too; F5 and the custom action, named by `FieldStrings`, refresh.
- Mutants: an arc of 20 or a stroke of 2.5, a threshold of 90, no resistance, a hold of 40, a wake every 30 dp, a list's scroll ignored, F6 for F5, no spin, the content not moved — each fails.
- `./gradlew check` and `make check` green on the Mac.

