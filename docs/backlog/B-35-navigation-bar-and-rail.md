---
id: B-35
title: "Navigation bar and navigation rail"
status: done
priority: P1
size: M
stage: stage-2-components
blocked_by: [B-17]
---

# B-35 — Navigation bar and navigation rail

The design draws it on `R4-Navigation` in the section «Панель навигации / Боковая навигация», with the states: selected item, pressed, focus. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"navigation-bar"`, `"navigation-rail"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the bar travels over `field.morph` (`R5-Medium`, `nav`).
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- The sheets trace the bar and the bar's line as one contour with a fillet of about 1 dp (research §1.13); the kit overlaps them as the engine does, and the fillet is a known difference in this component's parity.
- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Navigation.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldNavItem(label, icon)`, `FieldNavigationBar(items, selected, onSelect, modifier)` and `FieldNavigationRail(items, selected, onSelect, modifier)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldNavigation.kt`.
- As the medium prototype's `scene` builds the bar: a plate of the surface (`add('g', …)`), a 2 dp accent line along its top, a 7 dp accent bar 8 dp in from its item's sides that travels over `field.morph` (instantly under reduced motion) and emits. The plate is drawn by no static sheet: a new disagreement, research §1.4 X7, decided for the engine (D4) and applied to the top app bar ([B-33](B-33-top-app-bar.md)) as well; it stands under parity's threshold.
- Read from the page and the rows: the bar 64 tall, items sharing its width, the icon 14 dp down, the label 2 dp under it in 11 / 16 · 500 capitals with 0.06 em, `color.text` when selected and `color.muted` otherwise; a pressed item's cell filled flat with the accent fill under the line; the keyboard's ring 5 dp in at the sides and bottom and 7 from the top, corner 2. The rail 96 wide, items of 72 four apart from 4 dp down, the line along its right edge, the bar 7 × 56 against it centred on the item, the label 4 dp under the icon; hovered, the page's 6 % `--press` over the item less the line and 2 dp top and bottom; the ring 6 dp in.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the rail's pressed item fills the same area as its hover; the bar's items are tinted under a mouse as the rail's are; a rail is at least as tall as its items.
- References: the bar at rest, pressed, focused and the rail at rest, hovered, focused, in both themes (12), each state reached by a real touch, mouse or Tab. `FieldNavigationTest`: the bar 29–39 px and the rail 13–21 px — the page's fillet where the selection bar meets its line (X3) and the icons' anti-aliasing; hovered 96–134 px with the page's cursor. `FieldNavigationBehaviourTest`: the bar travels over 280 ms and jumps under reduced motion, the rail's down its items; the selection bar is the source and the line is not, on the plate; items are tabs, a click and Enter select, 64 and 72 tall.
- The hover tint (6 %) stands under parity's threshold, so its edge is held pixel by pixel against the page, ±2 per channel.
- Mutants: the selection bar 6 dp in, the icon 12 dp down, the label gaps, the rail's items without their 4 dp, both rings, the tint's band and the tint itself, a rail bar of 48, no pressed cell, every label in the text colour, no selected semantics, labels not in capitals, no plate — each fails.
- `./gradlew check` and `make check` green on the Mac.

