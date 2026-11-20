---
id: B-25
title: "Card and list panel: one panel when adjacent, the neck when torn apart"
status: done
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-11, B-12]
---

# B-25 — Card and list panel: one panel when adjacent, the neck when torn apart

The design draws it on `R4-Containment` in the section «Карточка», with the states: rest, hover, selected lighting its neighbours, adjacent as one panel, tearing with the neck, separated by `card.gap`, dragged, focus, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"card"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: split and merge with the neck (`R5-Swipe`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- The sheets trace the merge states as single contours with necks (research §1.13: the Principles page's «Отрыв» and «Перетяжка», the component page's tearing card and joined pair); those paths are this component's geometry goldens beside the swipe prototype's numbers.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Containment.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldCard(modifier, onClick, selected, enabled, interactionSource, content)` and `FieldCard(title, modifier, subtitle, …)`, and `FieldCardPanel(count, modifier, rowHeight, selected, separated, enabled, draggable, onClick, row)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldCard.kt`. The panel is laid out by the engine's `swipeList` (B-12): rows joined without an edge and with a divider, the gap of a dragged row reaching `card.gap` over 36 dp, its light full after 24 dp with a reach of 1.4, the neck under the finger breaking at 75 % of the gap, a let-go row growing back over `field.merge`, a tap, a wake every 14 dp and a release sent as the prototype sends them.
- Read from the page and the row: the card at least 88 tall, 16 inside, the title 18 / 24 · 500 at the top, the subtitle 14 / 20 muted 8 under it (R4-Containment 176–200, 208–228), radius 2.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): a row can be set apart by the app (`separated`), which parts it by the whole `card.gap` over `field.split` and joins it back over `field.merge`, its neck where the panel was last touched or in the middle — the page's «Отрыв» and «Отделена» without a drag; a selected row lights with a resting reach (1.0), a dragged one with 1.4 («свет сильнее»); a card on its own does not drag (a dragged card is a panel of one, as the «Перетаскивание» reference is drawn); a row's content sits 16 dp in, centred vertically; clickable rows are at least `touch.min` tall; the panel's rows have one height (the engine's `RH`), so content taller than a row is the caller's to fit.
- Two fields the engine's `SwipeRow` did not have: `apart` (a row's share of the gap without a drag) and `selected`; the swipe prototype's goldens are unchanged.
- References: nine states of R4-Containment in both themes (18). `FieldCardTest`: rest, focus, separated 0 px; the hovered card 78–92 px (the page's cursor; D18), selected and dragged 2 px (one glyph's anti-aliasing on the accent fill), the joined panel 1192 px (the page's 3 dp edge band under the divider, X3), tearing 745–750 px (the page's traced union and the finger's dashed circle, §1.13), disabled 770–1532 px (X6), each held ±3.
- `FieldCardBehaviourTest`: a drag by touch and by mouse tears the row (gap, light, reach, rows below moved) and it grows back mid-way at 100 ms and whole after `field.merge`; one tap, a wake every 14 dp, one release; under reduced motion it is back at once and nothing is sent; `separated` parts and joins over `field.split` / `field.merge`; joined rows lose their inner edges; rows with `onClick` are buttons the pointer and Enter click; a card is a button, selected lights it, disabled is the disabled block and not enabled; a long title grows the card; clickable rows of 32 are 48.
- Mutants: the card's padding or title gap, a card that does not light when selected, no touch target for short rows, a selected row unlit, `separated` ignored, a split that does not take `field.split`, a return that does not take `field.merge`, wakes every 40 dp, no release, joined rows keeping their edges, the dragged reach, no minimum height, an invisible neck — each fails.
- `./gradlew check` and `make check` green on the Mac.
