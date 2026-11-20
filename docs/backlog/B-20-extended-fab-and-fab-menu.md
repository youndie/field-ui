---
id: B-20
title: "Extended FAB and the FAB menu"
status: done
priority: P2
size: S
stage: stage-2-components
blocked_by: [B-19]
---

# B-20 — Extended FAB and the FAB menu

The design draws it on `R4-Actions` in the section «Расширенный FAB / Меню FAB», with the states: rest, hover, focus, pressed, disabled, collapsing on scroll; menu closed, open, an action pressed. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"extended-fab"`, `"fab-menu"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the capsule collapses into the circle on scroll.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Actions.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldExtendedFab(text, icon, onClick, modifier, expanded, enabled, interactionSource)`, `FieldFabMenu(expanded, onExpandedChange, items, modifier, icon, contentDescription)` and `FieldFabMenuItem(label, icon, onClick)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldFabMenu.kt`.
- Read from the page and the rows: the extended FAB a capsule of the accent 56 tall, radius 28, the icon 16 dp in and the label in `type.label` 8 dp after, both in the ground's colour, a light source as the FAB is, squashed by a press, the standard ring (corner 32); half collapsed it is the linear mean of its width and 56 with the icon still 16 dp in, collapsed the circle. The menu's FAB closed is the FAB; open, the selected block with `close` in the text colour; the actions capsules of 48, radius 24, 56 apart, right-aligned with the FAB, the line round the surface, icon 16 dp in and label 12 dp after in the text colour, at least 168 wide.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the capsule is as wide as its label (the row's «ширина по подписи»), where the page gives «Создать» a box of 92 dp for 54 of text — so the kit's capsule is 118, the page's 156; `expanded` collapses it over `field.morph` (at once under reduced motion) with the label fading out over the first half; every action is as wide as the widest; the actions fade in and out over `field.morph`; an action closes the menu, as does Escape; no scrim.
- References: the extended FAB at rest, hovered, focused, pressed, disabled, half and fully collapsed, and the menu closed, open and with an action pressed, in both themes (20), each state reached by a real mouse, touch or Tab. `FieldFabMenuTest`: the extended FAB 1147–2605 px (the label box above), collapsed and the closed menu 103–108 px (the circle's rim, traced on the page as a polyline), the open menu 189–380 px (the capsules' ends and the icons). `FieldFabMenuBehaviourTest`: the capsule collapses to 56 over 280 ms and at once under reduced motion; it is clicked, emits and is 56 tall; the menu opens, its FAB the selected block, its actions as wide as the widest, an action acts and closes it, Escape closes it.
- Mutants: the capsule's padding 12 or gap 12, the actions 60 apart, their gap 8, a minimum of 160, the label never fading, the collapse kept under reduced motion, an action not closing the menu, Enter instead of Escape, the open FAB unlit, the actions as wide as the screen — each fails.
- `./gradlew check` and `make check` green on the Mac.

