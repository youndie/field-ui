---
id: B-117
title: "A list row that swipes open on its actions, Delete among them"
status: open
priority: P1
size: M
stage: stage-5-owner
---

# B-117 — A list row that swipes open on its actions, Delete among them

The owner (2026-11-23): «Примера expandable item в списке подобно Скайп для удаления нету». `FieldList(onDelete)` has one swipe: drag a row past 110 dp and it tears off and is deleted. There is no row that a swipe opens and leaves open on its actions, to be deleted by a tap on Delete, as a messenger's chat list does.

- **The decision** (research D14; queued for the owner's look). `FieldList` takes the actions a row opens on: dragged towards the start past half the actions' width, or flung, the row stays open with the actions standing in the space it left, each a control of the kit; a tap on one runs it and closes the row; Delete removes the row as the list's removal draws it. One row open at a time: opening another, a tap on the open row or a scroll closes it. The keyboard and a screen reader reach the actions as the row's custom actions. The sample's list screen shows it.
- Rejected: an expanding row that grows down to show its actions — it moves the rows under it, and a list of chats is read by its rows' places.

- AC: behaviour tests (open past half, close short of it, a fling, one open at a time, a tap on Delete removes the row, a tap on the row closes it, the reader's actions); a golden of an open row in both themes; a mutant per test; the sample's list shows it.
- Anchors: `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldList.kt`, `field-core/src/commonMain/kotlin/io/github/youndie/field/components/FieldPanel.kt`
