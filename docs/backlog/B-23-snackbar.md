---
id: B-23
title: "Snackbar"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-12, B-15]
---

# B-23 — Snackbar

The design draws it on `R4-Communication` in the section «Снекбар», with the states: with and without an action. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"snackbar"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: slides in from the edge over `field.merge` with one `medium.swell`.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Communication.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldSnackbar(message, modifier, actionLabel, onAction)` and `FieldSnackbarHost(message, modifier, actionLabel, onAction)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSnackbar.kt`.
- Read from the page, the row and the swipe prototype: a block of 48, radius 2, the message in `type.label` at weight 400 16 dp in, the action in the accent at 500 16 dp from the end; the host lays it 16 dp from the bottom, the width less 32 and at most 480, centred; it comes from 8 dp under the edge (`c.H + 8`) over `field.merge` with the smoothstep and one `medium.swell` from the edge's middle, and a press on the action presses the block by half (`p: held('restore') · 0.5`).
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): it goes the way it came; under reduced motion it is there at once and sends no swell; how long it stays is the app's (it shows while `message` is not `null`); the message is a polite live region; the action's keyboard ring stands round the action.
- References: the message and the message with an action in both themes (4). `FieldSnackbarTest`: the message 0 px; with the action 176–224 px, «Вернуть» right-aligned at the fractional x Chrome keeps and Compose rounds. `FieldSnackbarBehaviourTest`: on a phone it stands 16 from the bottom and the sides, mid-way at 100 ms, with one swell, and goes; on a wider screen it is 480 and centred; under reduced motion it is there at once with no swell; the action acts and its press presses the block by half; the message is a polite live region.
- Mutants: margins of 12, a width of 560, a padding of 12, a full press, the message at 500, a travel of 1 ms, a pulse for the swell, no live region, the tween kept under reduced motion — each fails.
- `./gradlew check` and `make check` green on the Mac.

