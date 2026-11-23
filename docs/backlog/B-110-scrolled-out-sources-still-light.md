---
id: B-110
title: "A light source scrolled out of its viewport still lights the page"
status: open
priority: P1
size: M
stage: stage-5-owner
---

# B-110 — A light source scrolled out of its viewport still lights the page

Found in [B-57](B-57-device-pass.md) on the iOS simulator and confirmed in the browser (`logs/b-57/2026-11-23-ios-sim-scrolled.png`, `logs/b-57/2026-11-23-browser-scrolled.png`): on the sample's Selection page scrolled by a finger, the switch of the Bluetooth row and the selected radio, gone up under the sample's header, still glow there — a square of light beside «Breathing», a round one over the section tabs. The scrolling column clips the controls; the host's light, drawn for the whole window, does not know they are clipped.

- **The decision and its reason.** A source emits only through the part of it its ancestors' clips leave on screen: the host learns a source's visible bounds with its position (`boundsInWindow`, which already applies the clips of the layouts above it) and a source with none emits nothing; one partly clipped emits from what is left. The same holds for the medium's waves from a pressed source. Decided here (D14): the design draws no scrolling page.
- Rejected: clipping the light layer to the scrolling column — the host has one light per screen (D5), drawn once under every layer, and does not know which column a source sits in; and a light cut at the column's edge would show the cut.

- AC: on the Selection page scrolled until the lit rows are under the header, no light reaches the header (a test that scrolls a lit source out of a clipped column and reads the light's frame where it was); a source half out emits from its visible half; the goldens of unscrolled pages unchanged.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/host/FieldHostState.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/shape/FieldShape.kt`
