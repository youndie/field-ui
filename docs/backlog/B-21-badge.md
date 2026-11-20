---
id: B-21
title: "Badge: number and dot"
status: done
priority: P2
size: XS
stage: stage-2-components
blocked_by: [B-10]
---

# B-21 — Badge: number and dot

The design draws it on `R4-Communication` in the section «Бейдж», with the states: number, dot. Its sizes, radius, inner spacing, type role and touch target are the `components.json` row `"badge"`; they are cited from there, not copied.

- **The decision and its reason.** Built on the field primitives ([B-10](B-10-contour.md)) with its geometry, colours and type from the generated tokens, every number either from the row or named in this item with where it was read. Motion: static, accent fill.
- Rejected: Material's composable restyled; the design keeps Material's inventory, not its rendering (D1).
- Built and proved as `cmp-ui-component` says: every drawn state against its crop of the page in both themes within the floor, motion against the engine's numbers where a prototype animates it, constraints and long content, keyboard and mouse.

- AC: each state above matches its reference in both themes; the touch target is at least `touch.min` unless research names the exception; every interaction works with touch, mouse and keyboard.
- Anchors: `reference/design-system/canvas/R4-Communication.dc.html`, `reference/design-system/components.json`

## Result (2026-11-20)

- Public `FieldBadge(text, modifier, compact)` and `FieldBadgedBox(badge, modifier, content)` in `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldBadge.kt`.
- Read from the page and the row: static, the accent's fill, no light; a number a capsule 20 tall and at least 20 wide, the text in 12 / 16 · 700 in the ground's colour 6 dp in, centred; no text, a dot of 10; on an icon a compact capsule 16 tall in 11 / 16 · 700, its right edge 10 dp past the icon's and its top 6 dp above it, taking no room in the layout.
- Chosen here (research D14), queued for the owner in [B-58](B-58-owner-review-round.md): the capsule is as wide as its measured text (the row's «ширина от 20, отступ 6»), where the page gives about 8 dp a figure — «12» is 26 wide here, 28 on the page; a badge with a text says it as its content description.
- References: the number, the dot and the badge on the bell in both themes (6). `FieldBadgeTest`: the number 168 px (the width above), the dot 6 px (its rim), on the bell 73–74 px (the «3» at 11 dp and the compact rim). `FieldBadgeBehaviourTest`: «3» is 20 × 20, four figures grow it, a dot is 10, the compact one 16 tall, a badged icon stays 24 under a badge wider than itself, nothing lights.
- Mutants: a height of 22, a dot of 8, a padding of 4, a compact height of 18 or font of 12, the badge 8 dp past or 4 dp above, the badge taking room, no description — each fails.
- `./gradlew check` and `make check` green on the Mac.

