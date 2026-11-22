---
id: B-107
title: "Hover eases over `press.fade`; the FAB menu's button stands still; app bars put what does not fit in an overflow menu"
status: open
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-97]
---

# B-107 — Hover eases over `press.fade`; the FAB menu's button stands still; app bars put what does not fit in an overflow menu

The designer's **27**: hover on a shapeless control comes and goes over `press.fade`, as its press block. **39**: the FAB menu's button does not move when it opens; the actions open towards the free space. **40** (a): the top app bar, the bottom app bar and the toolbar put the actions that do not fit into an overflow menu («ещё», the kit's `FieldMenu`).

- AC: each with kept tests and killed mutants; at 260 dp no title or action shrinks to nothing.
