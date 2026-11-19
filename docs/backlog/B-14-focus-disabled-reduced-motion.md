---
id: B-14
title: "Focus ring, disabled, hover and reduced motion as one modifier contract"
status: open
priority: P1
size: S
stage: stage-1-materials
blocked_by: [B-10]
---

# B-14 — Focus ring, disabled, hover and reduced motion as one modifier contract

The focus ring sits 3 dp outside the contour, 2 dp wide, static, and does not read the medium (`focus.offset`, `focus.width`); disabled lowers contrast and never emits light (principles page).

- **The decision and its reason.** One modifier contract every component uses: keyboard focus draws the ring (light theme in accent, dark in text colour), disabled swaps to the `x` kind and stops emission, hover (desktop) is designed here and its numbers recorded (research D14), reduced motion follows D6.
- Rejected: per-component focus drawing; plakat-ui's QA pass found five controls with none.

- AC: Tab reaches every interactive component and shows the ring at 3 dp; a disabled source does not light its neighbours; reduced motion is honoured by every part of [B-09](B-09-field-host-and-medium.md)–[B-12](B-12-morph-split-merge.md).
- Anchors: `reference/design-system/canvas/R2-Principles.dc.html`, `reference/design-system/tokens.json` (`field`, `reducedMotion`)
