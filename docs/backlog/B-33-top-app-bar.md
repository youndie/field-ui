---
id: B-33
title: "Top app bar, regular and large"
status: done
priority: P1
size: S
stage: stage-2-components
blocked_by: [B-10, B-13]
---

# B-33 — Top app bar, regular and large

The design draws it on `R4-Navigation` in the section «Верхняя панель», with the states: rest, scrolled. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"top-app-bar"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: the bottom line turns accent when content scrolls under it.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Navigation.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldTopAppBar(title, modifier, navigationIcon, actions, scrolled, large)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldTopAppBar.kt`; its buttons are the app's `FieldIconButton`s.
- Read from the page and the row: 56 tall (112 large), on the ground with no fill, a 2 dp line along the bottom with radius 1, the buttons 48 dp in the 54 above the line, the navigation button 4 dp in from the left and the actions flush with the right edge, the title in `type.title` 16 dp in and centred, the large title in `type.headline` with its line 62 dp from the top.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the line turns accent by fading the accent in over `field.morph` (at once under reduced motion); the accent line emits no light; after a navigation button the title stands 64 dp in (the page draws no regular bar with one); a long title is cut with an ellipsis on one line. The page's «С поиском» variant belongs to the search bar ([B-45](B-45-search.md)).
- References: rest, scrolled and large in both themes (6). `FieldTopAppBarTest`: 6–12 px, all in `more_vert`'s three dots (B-13 holds the icon alone at 6 px), held ±3. `FieldTopAppBarBehaviourTest`: the accent line fades in over 280 ms, mid-way at 156 ms, and is whole at once under reduced motion; the title is the one heading and a long one keeps the bar 56 tall; the navigation button is clicked; the large bar is 112.
- Mutants: the navigation button 8 dp in, the large title at 60, buttons in the full 56, a large bar of 120, a fade without `field.morph`, the fade kept under reduced motion, no heading, a title free to wrap, the line under the accent — each fails. Dropping `maxLines = 1` alone is equivalent: an ellipsis in a 54 dp row already keeps one line.
- `./gradlew check` and `make check` green on the Mac.
- *Changed by [B-35](B-35-navigation-bar-and-rail.md):* the bar stands on the engine's plate of the surface (research X7); its parity is the icon's dots alone, 6 px.
