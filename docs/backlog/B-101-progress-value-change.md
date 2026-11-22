---
id: B-101
title: "A progress runs to its new value over `value.change`; value and indeterminate cross-fade"
status: open
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-101 — A progress runs to its new value over `value.change`; value and indeterminate cross-fade

The designer's **21**: the fill reaches a new value over `motion.value.change` (200 ms, smoothstep); a switch between a value and indeterminate cross-fades over `overlay.fade`. Under reduced motion at once.

- AC: linear and circular, both directions and the cross-fade, frame by frame (kept tests, killed mutants); goldens unchanged at rest.
