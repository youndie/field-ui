---
id: B-34
title: "Bottom app bar and the floating toolbar"
status: done
priority: P3
size: S
stage: stage-2-components
blocked_by: [B-15, B-19]
---

# B-34 — Bottom app bar and the floating toolbar

The design draws it on `R4-Navigation` in the section «Нижняя панель приложения / Плавающая панель инструментов», with the states: horizontal and vertical toolbar. Its sizes, radius, inner spacing, type role and touch target are the `components.json` rows `"bottom-app-bar"`, `"toolbar"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: —.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Navigation.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldBottomAppBar(actions, modifier, fabIcon, fabContentDescription, onFabClick)` and `FieldToolbar(modifier, vertical, content)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldBottomAppBar.kt`; the FAB's body is now the internal `FabImpl`, which takes a diameter (`FieldFab.kt`); `FieldIconButton` reads the internal `LocalFieldBar` (`FieldButton.kt`).
- As the page draws them (components.json `bottom-app-bar`, `toolbar`; R4-Navigation): the bar the screen's width and 72 tall, the surface under a 2 dp line along its top, the actions — 48 dp targets — from 8 dp in, centred, and a FAB of 48 16 dp from the end; the toolbar a capsule of the block, 56 across, radius 28, 12 dp at either end, a row or a column. On a bar's or a toolbar's surface an icon button's hover is the pages' `--press` at 8 % over its 44 dp shape, not the surface, and the keyboard's ring stands on the shape's edge; elsewhere it is as B-15 drew it.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the FAB given to the bar as an icon, a description and a click; the actions are the app's `FieldIconButton`s.
- References: the bar at rest, an action pressed, focused, hovered; the toolbar at rest, pressed, focused, hovered, vertical; in both themes (18), reached by a real touch, Tab and mouse. `FieldBottomAppBarTest`: the bar 56–78 px (the icons' strokes, the line's ends), hovered 164–180 (the page's cursor); the toolbar 73–149 px (the capsule's contour, a polyline of radius 28 on the page), hovered 199–239. Pressed, the block's fill is 8 levels lighter than this page's, under the parity's 16: the kit's pressed block is the Actions page's (B-15), and this page draws it darker. `FieldBottomAppBarBehaviourTest`: the bar 390 × 72, its actions 8 in, 48 apart and centred, the FAB 48 across 16 from the end, both acting; the toolbar 56 tall and 12 + 3 × 48 + 12 long, its first action 12 in; the vertical one 56 wide.
- Mutants: a bar of 64, a FAB of 56, the actions 16 in, the FAB 8 from the end, a toolbar of 48, ends of 8, no top line, no surface, no bar flag, a hover of 6 %, no hover tint, the ring 2 dp in, a FAB corner of 12 — each fails; a FAB corner of 28 on its 48 draws the same circle, the contour's radius stopping at half the side.
- `./gradlew check` and `make check` green on the Mac.
