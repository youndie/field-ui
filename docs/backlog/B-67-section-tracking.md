---
id: B-67
title: "Section labels and the text field's label at type.section's 0.08 em"
status: done
priority: P1
size: S
stage: stage-5-owner
blocked_by: [B-55]
---

# B-67 — Section labels and the text field's label at type.section's 0.08 em

- **The decision and its reason.** The owner (B-58 #8, #27): the 0.06 em on the component pages was a mistake of the sheets; the text field's label and the section header take `type.section` as it is, 0.08 em. The owner fixed the pages on 2026-11-21 ([B-55](B-55-re-vendor-the-design.md)).
- Rejected: keeping the pages' 0.06 (B-44, B-47).

- AC: no component sets a tracking of its own on a `type.section` label; a scan finds no 0.06 left on one
- AC: the text field and the divider within the parity floor against the references re-rendered from the 2026-11-21 pages
- Anchors: `docs/backlog/B-58-owner-review-round.md`

## Done (2026-11-21)

- The text field's and the combo field's labels, the section header (and with it the drawer's title) and the date and time pickers' titles are `FieldTokens.Type.Section` itself; no component keeps a role of its own at 0.06.
- `SectionLabelTest` reads every 12 sp bold label of the five off its text layout: 0.08 em each. Mutant: the text field's label back at 0.06 fails it by name.
- Parity against the 2026-11-21 pages (text field, combo field, divider, drawer, date and time pickers) at the pins they had against the old pages, the tracking no longer among the causes.
