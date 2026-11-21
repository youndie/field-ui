---
id: B-65
title: "The top app bar's title starts at 56 after a navigation button"
status: done
priority: P1
size: S
stage: stage-5-owner
---

# B-65 — The top app bar's title starts at 56 after a navigation button

- **The decision and its reason.** The owner (B-58 #5): after a navigation button the title starts at 56 dp, as the text does in the bar with the search; components.json `top-app-bar` says the same since 2026-11-21.
- Rejected: 64 dp, read off the Navigation page in B-33.

- AC: the title's start is 56 dp from the bar's start with a navigation button, 16 without; a test holds both
- AC: the top app bar's parity unchanged (no page draws this arrangement)
- Anchors: `docs/backlog/B-58-owner-review-round.md`

## Done (2026-11-21)

- `TITLE_AFTER_NAV` is 56: the title stands 4 dp past the navigation button's 48 dp target, which stands 4 dp in.
- `FieldTopAppBarBehaviourTest` reads the title's start: 56 with a navigation button, 16 without. Mutant: 64 again fails it by name.
- No parity moves: no page draws a regular bar with a navigation button (the large bar's title has a row of its own).
