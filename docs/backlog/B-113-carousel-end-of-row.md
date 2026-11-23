---
id: B-113
title: "The carousel's end of the row: the last item alone at the start, the track empty after it"
status: dropped
priority: P3
size: M
stage: stage-5-owner
---

# B-113 — The carousel's end of the row: the last item alone at the start, the track empty after it

Found by finger on the Pixel 6a in [B-57](B-57-device-pass.md) (`logs/b-57/2026-11-23-pixel6a-carousel-flung.png`): flung, the sample's carousel of six runs to the last item and settles it at the start at 200 dp, and the 160 dp of track after it stay empty. B-27 lets every item reach the start (each stands at its index less the scroll, the scroll up to `count − 1`), which no keyline at the row's end bounds.

- **The decision and its reason.** For the owner's look over the running kit: either the scroll stops where the last item reaches the last full keyline, so the row ends full (the end mirrors the start: the large item near the end, the small ones before it), or it stays as built, every item can be brought to the start. Decided here only if the owner leaves it to the loop: the first, since a row with an empty end reads as broken.
- Rejected: a fixed overscroll stop that leaves part of the track empty in a shorter way.

- AC: flung to its end, the row's track is filled to its edge; a press, a drag and keyboard focus still bring items through the keylines; the start unchanged (its goldens).
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldCarousel.kt`

## Result (2026-11-23)

Dropped by the owner's look over the running kit ([B-58](B-58-owner-review-round.md)): the carousel stays as built, every item can be brought to the start, and a row flung to its end may leave its track empty after the last item.
