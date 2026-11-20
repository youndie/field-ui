---
id: B-17
title: "Button group, segmented control and tabs: one component with a travelling bar"
status: done
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-11, B-12, B-14]
---

# B-17 — Button group, segmented control and tabs: one component with a travelling bar

The design draws it on `R4-Actions` in the section «Группа кнопок / Сегментированный переключатель», with the states: rest, pressed with neighbours lit, hover, focus, the selection moving, disabled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"button-group"`, `"tabs"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the 7 dp bar travels along the 2 dp line over `field.morph` (`R5-Medium`, `seg`); tabs are «тот же компонент».
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- The sheets trace the selected bar and its line as one contour with a fillet of about 1 dp (research §1.13); the kit overlaps them as the engine does, and the fillet is a known difference in this component's parity.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldSegmented(items, selected, onSelect, modifier, enabled)`, `FieldTabs` (the same component) and `FieldButtonGroup(items, onClick, modifier, enabled, itemWidth)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldSegmented.kt`. The prototype's geometry: item width `(PW − 2) / n`, the line at 44, the 7 dp bar `sw + 2` wide over 280 ms (instant under reduced motion) as the only light source, dividers 1 × 18 at 12 drawn at their half pixel over the pressed cells, the pressed cell a flat accent fill (new kind `c`, untouched by medium and light). Items are tabs (`Role.Tab`, `selected`). The ring around an item (no shape, radius 0) as the page draws it: 8 dp in, 14 narrower, 46 tall.
- Numbers chosen here: a pressed item's label stays muted (the page); the page's «Переход выбора» draws the bar stretched mid-way, the engine moves it at its width — the kit follows the engine (D4).
- `FieldLabel` (research D19) centres labels at Chrome's fractional x; the button now lays out its inside itself. The button's parity went to 0 px in every enabled cell (2 px on the filled label).
- References: the segmented control and the group, four states, two themes (16). `FieldSegmentedTest`: the segmented control 0 px but 3 px of a pressed cell; the group 39–47 px (one glyph), disabled 848–1629 (X6). `FieldSegmentedBehaviourTest` (3): the bar travels over 280 ms and stands at once under reduced motion; the bar is the light source, the line is not; items are tabs and a click selects.
- Mutants: the dividers off their half pixel, a dark bar, a radius-2 ring, a pressed label in the text colour, the bar on the line's top — each fails.
- The group's buttons are tonal, as the page draws them; the item's text «Покой» etc. are page captions.
- `./gradlew check` and `make check` green on the Mac.
