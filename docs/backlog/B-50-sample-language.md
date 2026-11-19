---
id: B-50
title: "The language of the sample and of the theme's default strings"
status: done
priority: P2
size: XS
stage: stage-4-product
---

# B-50 — The language of the sample and of the theme's default strings

The design draws Russian («Устройства», «Наушники», «Забыть устройство?»). oldge-ui shows the design's Russian and lets an app pass its own strings; plakat-ui switched its sample to English by the owner's word and kept the design's words only in fixtures.

- **The question.** Does the sample show the design's Russian, or English with the Russian kept in fixtures? And `FieldStrings`' defaults? Decided before the sample's screens, since it touches every one.

- AC: research records the answer; the sample and the defaults follow it, held by a test.
- Anchors: `reference/design-system/canvas/R2-S2-List.dc.html`

**Answered 2026-11-19:** English. The sample, the demo screens and `FieldStrings`' defaults are English; the design's Russian stays in the fixtures compared with the references, which pass it explicitly; a test holds that no sample section shows Cyrillic (research D13).
