---
id: B-47
title: "The six demo screens rebuilt from the components, and the sample kit"
status: open
priority: P1
size: M
stage: stage-3-screens
blocked_by: [B-17, B-25, B-35, B-39, B-44]
---

# B-47 — The six demo screens rebuilt from the components, and the sample kit

Round 2 draws three screens on a phone (settings, list with details, form with validation) and the same three on a 1280 × 800 desktop.

- **The decision and its reason.** The sample kit shows every component grouped as the component pages group them, a header that switches theme, accent, reduced motion and breathing, and the six screens built only from the public API, in English (research D13); the design's Russian only in the fixtures compared with the references. Motion is visible without clicking: a looping progress, a demo wave. Its words read the content colour wherever a surface can turn accent.
- Rejected: screens drawn with private helpers.

- AC: each screen within the floor of its reference in both themes; the sample runs on desktop and wasm; a smoke test walks every section with the clock held; a test holds that no sample section shows Cyrillic.
- Anchors: `reference/design-system/canvas/R2-S1-Settings.dc.html`, `reference/design-system/canvas/R2-S2-List.dc.html`, `reference/design-system/canvas/R2-S3-Form.dc.html`, `reference/design-system/canvas/R2-D1-Settings.dc.html`
