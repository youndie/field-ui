---
id: B-53
title: "A QA pass over the finished kit, then a real window and every gesture by mouse"
status: open
priority: P1
size: M
stage: stage-4-hardening
blocked_by: [B-47]
---

# B-53 — A QA pass over the finished kit, then a real window and every gesture by mouse

Per-component proof holds what the design draws, not what a consumer does to it (`cmp-ui-library` §13).

- **The decision and its reason.** An adversarial pass on the desktop test runtime over constraints, long content, computed values, font scale 2, keyboard focus, hidden input, overlays and focus return, the mouse; findings numbered and triaged into items by band; the sweeps kept as tests. Then a throwaway driver posting AWT events into the real window over the sample.
- Rejected: going to the owner with only per-component proof.

- AC: a report with numbered findings, items per band, the sweep tests in `check`.
- Anchors: `docs/research/research-architecture.md`
