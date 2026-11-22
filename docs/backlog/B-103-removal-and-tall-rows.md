---
id: B-103
title: "An item the app removes fades and its place closes; a row grows to three lines; the plate only under a swipe with an action"
status: open
priority: P2
size: M
stage: stage-5-owner
blocked_by: [B-97]
---

# B-103 — An item the app removes fades and its place closes; a row grows to three lines; the plate only under a swipe with an action

The designer's **23**: a list row or an input chip the app removes fades over `overlay.fade` and its place closes over `field.merge`. **42** (and `components.json` `list-item`): a row grows with its content up to three lines of text, then an ellipsis. **46**: the action plate shows only under a swipe with an action; under a drag to reorder (the card panel's) the ground stays bare.

- AC: each with kept tests and killed mutants; the input chip's removal needs a container that knows its items — decide the API (D14) and record it; goldens unchanged except where the plate goes, each looked at.
