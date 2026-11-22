---
id: B-102
title: "The snackbar: a new message displaces the old; swipe, Escape and a timer dismiss it"
status: open
priority: P1
size: M
stage: stage-5-owner
blocked_by: [B-98]
---

# B-102 — The snackbar: a new message displaces the old; swipe, Escape and a timer dismiss it

The designer's **22**: a new message displaces the current one — the old leaves its own way, then the new enters with its swell; a message arriving during an exit waits for its end. **43**: the snackbar is dismissed by a swipe, by Escape and by a timer. The designer left the timer's default to the kit: name it (D14, with its reason) and queue it for the owner.

- AC: the queue and each dismissal with kept tests and killed mutants; the timer's default and how an app changes it in the KDoc; the sample's demo uses it.
