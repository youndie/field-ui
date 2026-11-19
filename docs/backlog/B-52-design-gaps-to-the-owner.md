---
id: B-52
title: "Gaps the design marks itself: the date cell, carousel widths, the pull threshold"
status: done
priority: P2
size: XS
stage: stage-4-product
---

# B-52 — Gaps the design marks itself: the date cell, carousel widths, the pull threshold

`components.json` marks three things undecided (research §1.8): the date picker's 42 × 38 day cell under `touch.min`, the carousel's unverified widths, and pull-to-refresh with no threshold.

- **The question.** The day cell is a defect of the design against its own token: fix it in the design (a larger cell, a taller month), or accept it as an exception like mutant-ui's D19? The widths and the threshold are chosen here on a phone, unless the owner wants them from the designer.

- AC: each of the three has its answer in research and in its component's item.
- Anchors: `reference/design-system/components.json` (`date-picker`, `carousel`, `pull-to-refresh`)

**Answered 2026-11-19:** the day cell keeps 42 × 38 as the one exception to `touch.min` (research D15); the carousel's widths and the pull threshold are chosen here on a phone and recorded in [B-27](B-27-carousel.md) and [B-24](B-24-pull-to-refresh.md) (D14).
