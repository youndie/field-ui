---
id: B-100
title: "Popups: the tooltip fades, menus stand 8 dp from the window's edge, the opener stays open while its list shows"
status: open
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-100 — Popups: the tooltip fades, menus stand 8 dp from the window's edge, the opener stays open while its list shows

The designer's **19** the tooltip fades over `overlay.fade` both ways; **38** a menu (and the combo field's and split button's lists) stands at least `overlay.inset` (8 dp) from the window's edge; **28** the combo field's accent line and the split button's arrow block stay open while the list shows and fade with it.

- AC: each with a kept test and a killed mutant; no golden moves at rest.
