---
id: B-65
title: "The top app bar's title starts at 56 after a navigation button"
status: open
priority: P1
size: S
stage: stage-5-owner
---

# B-65 — The top app bar's title starts at 56 after a navigation button

- **The decision and its reason.** The owner (B-58 #5): after a navigation button the title starts at 56 dp, as the text does in the bar with the search; components.json `top-app-bar` says the same since 2026-11-21.
- Rejected: 64 dp, read off the Navigation page in B-33.

- AC: the title's start is 56 dp from the bar's start with a navigation button, 16 without; a test holds both
- AC: the top app bar's goldens re-recorded and looked at; the parity numbers in the commit body
- Anchors: `docs/backlog/B-58-owner-review-round.md`
