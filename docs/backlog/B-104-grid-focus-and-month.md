---
id: B-104
title: "One Tab stop for the date grid and the carousel; the day grid cross-fades on a month change; the carousel's glide without overshoot"
status: open
priority: P2
size: S
stage: stage-5-owner
blocked_by: [B-97]
---

# B-104 — One Tab stop for the date grid and the carousel; the day grid cross-fades on a month change; the carousel's glide without overshoot

The designer's **33**: one Tab stop for the date picker's grid and for the carousel, the arrows inside (roving focus). **24**: on a month change the day grid cross-fades over `overlay.fade`; the header and the weekdays stand. **7**: the carousel's glide lands without overshoot (check it, fix if not).

- AC: each with kept tests and killed mutants; Tab reaches OK in the date picker in a fixed number of presses whatever the month.
