---
id: B-27
title: "Carousel"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-25]
---

# B-27 — Carousel

The design draws it on `R4-Containment` in the section «Карусель», with the states: rest, pressed, focus, hover. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"carousel"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the designer's widths are unverified; the final widths are chosen here on a phone and recorded in this item (research D14).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldCarousel(count, modifier, label, onClick, content)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldCarousel.kt`.
- Read from the page and the row: blocks 120 tall, radius 2, at the keylines 200, 120, 80 and 56 wide, 8 apart (B-52: the designer's widths kept, to be tried on a phone in [B-57](B-57-device-pass.md)); the label in `type.label` 12 dp from the bottom left on the 200 and the 120, none on the 80 or the 56; pressed, the block squashed; the standard ring round a focused item.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): each item stands at a fractional slot — its index less the scroll — and its width and start are interpolated between the keylines, so a scroll by finger, mouse drag or wheel moves the items through them, an item growing as it nears the start and shrinking to 56 as it leaves; a let-go row settles on the nearest item over `field.merge` (at once under reduced motion); the label fades out between 120 and 80 wide; keyboard focus brings an item to the start, a press leaves the row where it is; the row clips its items but not the ring of one at its edge.
- References: at rest, an item pressed, an item focused, hovered, in both themes (8), reached by a real touch, Tab and mouse. `FieldCarouselTest`: at rest, pressed and focused 0 px; hovered 78–93 px with the page's cursor. `FieldCarouselBehaviourTest`: the keylines and the leaving width; a finger's drag of 150 dp brings the next item to the start and the row settles there; a click acts and leaves the row; Tab brings the next item to the start; a wheel moves the row back and it settles.
- Mutants: a keyline of 72, a gap of 12, the label 16 in, the label kept to 40 wide, a press bringing the item to the start, the ring clipped, no settling after a drag, a leaving item kept 200 wide or at the start — each fails. Not cancelling a settle under way when another starts survives: the later one ends last either way; the cancel stays against a jitter between two targets.
- `./gradlew check` and `make check` green on the Mac.

