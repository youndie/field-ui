---
id: B-55
title: "A later export of the design: a branch, a diff, every changed reference looked at"
status: open
priority: P2
size: S
stage: stage-6-later
---

# B-55 — A later export of the design: a branch, a diff, every changed reference looked at

Eight token groups are provisional (research §1.1), so the designer may export again. Only when the owner hands over a new export.

- **The decision and its reason.** A new export arrives on a branch of its own: fetch the canvas through the Artifact tool, diff tokens, components, icons and the engine script by script, regenerate tokens, goldens and references, look at every changed reference, and record the version in `reference/README.md`.
- Rejected: unpacking over `reference/` on `main`.

- AC: the branch's commit body lists every changed value; the gates are green on the new snapshot.
- Anchors: `reference/README.md`, `reference/design-system/tokens.json`
