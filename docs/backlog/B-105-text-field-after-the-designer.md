---
id: B-105
title: "The text field: the helper's room reserved, the line's light, the caret in the accent; the suggestions' height over `field.merge`"
status: open
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-105 — The text field: the helper's room reserved, the line's light, the caret in the accent; the suggestions' height over `field.merge`

The designer's **25**: the helper's room is always reserved and its text fades in over `overlay.fade`; nothing moves. **48**: a focused field's line lights (a source), a hovered one faintly. **43**: the caret is 2 dp in the accent where the platform lets its width be set, otherwise the system width in the accent. **29**: the search's open suggestion panel changes height over `field.merge`.

- AC: each with kept tests and killed mutants; goldens re-recorded only where the reserved helper room or the line's light moves them, each looked at and listed.
